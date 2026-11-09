package com.platinum.core.mob;

import com.platinum.Platinum;
import org.bukkit.ChatColor;

import com.platinum.core.module.ModuleContext;
import com.platinum.core.module.PlatinumModule;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.Vector;

import java.util.Set;

/**
 * Central, budgeted mob movement behaviours. Each archetype has its own
 * configuration switch and persistent cooldown; vanilla AI remains in charge
 * between short movement impulses. No per-entity repeating tasks are created.
 */
public final class MobBehaviourModule implements PlatinumModule {
    private static final Set<EntityType> GROUND_HUNTERS = Set.of(
            EntityType.ZOMBIE, EntityType.HUSK, EntityType.DROWNED,
            EntityType.PIGLIN, EntityType.ZOMBIFIED_PIGLIN,
            EntityType.VINDICATOR, EntityType.PILLAGER
    );
    private static final Set<EntityType> SKIRMISHERS = Set.of(
            EntityType.SKELETON, EntityType.STRAY
    );
    private static final Set<EntityType> CLIMBERS = Set.of(
            EntityType.SPIDER, EntityType.CAVE_SPIDER
    );

    private JavaPlugin plugin;
    private NamespacedKey groundCooldownKey;
    private NamespacedKey skirmisherCooldownKey;
    private NamespacedKey climbingCooldownKey;

    @Override public String id() { return "mob-behaviours"; }
    @Override public String displayName() { return "Budgeted Mob Behaviour AI"; }

    @Override
    public void enable(ModuleContext context) {
        plugin = context.plugin();
        groundCooldownKey = new NamespacedKey(plugin, "ground_hunter_next_burst");
        skirmisherCooldownKey = new NamespacedKey(plugin, "agile_skirmisher_next_dodge");
        climbingCooldownKey = new NamespacedKey(plugin, "climber_next_pull");
        context.runTaskTimer(this::tickBehaviours, 10L, 10L);
    }

    private void tickBehaviours() {
        var config = plugin.getConfig();
        if (!config.getBoolean("core.mobs.enabled", false)
                || !config.getBoolean("core.mobs.movement.enabled", false)) return;

        int perPlayerCap = clamp(config.getInt(
                "core.mobs.limits.max-special-mobs-near-player", 4), 1, 12);
        int globalBudget = clamp(config.getInt(
                "core.mobs.limits.max-ground-hunter-updates-per-pulse", 16), 1, 40);
        int scanBudget = clamp(config.getInt(
                "core.mobs.limits.max-ground-hunter-scans-per-pulse", 128), globalBudget, 512);
        double radius = clamp(config.getDouble(
                "core.mobs.movement.ground-hunter-radius", 24.0D), 8.0D, 48.0D);
        long now = System.currentTimeMillis();
        int updates = 0;
        int scans = 0;

        outer:
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            if (!player.isOnline() || player.isDead()) continue;
            int handledNearPlayer = 0;
            for (var entity : player.getNearbyEntities(radius, radius, radius)) {
                if (++scans > scanBudget) break outer;
                if (!(entity instanceof Monster mob) || mob.isDead()
                        || mob.getTarget() != player || !mob.hasLineOfSight(player)) continue;
                if (++handledNearPlayer > perPlayerCap || updates >= globalBudget) break;

                if (config.getBoolean("core.mobs.movement.ground-hunter", false)
                        && GROUND_HUNTERS.contains(mob.getType())
                        && applyGroundHunter(mob, player, now, config)) {
                    updates++;
                } else if (config.getBoolean("core.mobs.movement.agile-skirmisher", false)
                        && SKIRMISHERS.contains(mob.getType())
                        && applySkirmisher(mob, player, now, config)) {
                    updates++;
                } else if (config.getBoolean("core.mobs.movement.climbing", false)
                        && CLIMBERS.contains(mob.getType())
                        && applyClimber(mob, player, now, config)) {
                    updates++;
                }
                if (updates >= globalBudget) break;
            }
            if (updates >= globalBudget || scans >= scanBudget) break;
        }
    }

    private boolean applyGroundHunter(Monster mob, Player player, long now,
                                      org.bukkit.configuration.file.FileConfiguration config) {
        double radius = clamp(config.getDouble(
                "core.mobs.movement.ground-hunter-radius", 24.0D), 8.0D, 48.0D);
        double distance = mob.getLocation().distance(player.getLocation());
        if (distance < 5.0D || distance > radius
                || !ready(mob, groundCooldownKey, now,
                config.getLong("core.mobs.movement.ground-hunter-cooldown-ms", 8_000L))) return false;

        Vector impulse = toward(mob, player).multiply(clamp(config.getDouble(
                "core.mobs.movement.ground-hunter-boost", 0.32D), 0.1D, 0.8D));
        impulse.add(mob.getVelocity().clone().setY(0.0D).multiply(0.35D));
        capHorizontal(impulse, 0.65D);
        impulse.setY(Math.max(0.08D, mob.getVelocity().getY()));
        mob.setVelocity(impulse);
        setNext(mob, groundCooldownKey, now,
                config.getLong("core.mobs.movement.ground-hunter-cooldown-ms", 8_000L));
        announceNearby(mob, ChatColor.RED + "⚔ " + mob.getType().name().replace('_', ' ') + " lunges!");
        return true;
    }

    private boolean applySkirmisher(Monster mob, Player player, long now,
                                    org.bukkit.configuration.file.FileConfiguration config) {
        double distance = mob.getLocation().distance(player.getLocation());
        double minimum = clamp(config.getDouble(
                "core.mobs.movement.skirmisher-min-range", 5.0D), 3.0D, 12.0D);
        double maximum = clamp(config.getDouble(
                "core.mobs.movement.skirmisher-max-range", 14.0D), minimum + 1.0D, 24.0D);
        if (distance < minimum || distance > maximum || mob.isInWater()
                || !mob.isOnGround() || !ready(mob, skirmisherCooldownKey, now,
                config.getLong("core.mobs.movement.skirmisher-cooldown-ms", 6_000L))) return false;

        Vector toward = toward(mob, player);
        Vector dodge = new Vector(-toward.getZ(), 0.0D, toward.getX());
        if ((mob.getUniqueId().getLeastSignificantBits() & 1L) != 0L) dodge.multiply(-1.0D);
        dodge.multiply(clamp(config.getDouble(
                "core.mobs.movement.skirmisher-dodge-force", 0.38D), 0.15D, 0.65D));
        dodge.add(mob.getVelocity().clone().setY(0.0D).multiply(0.2D));
        capHorizontal(dodge, 0.55D);
        dodge.setY(Math.max(0.08D, mob.getVelocity().getY()));
        mob.setVelocity(dodge);
        setNext(mob, skirmisherCooldownKey, now,
                config.getLong("core.mobs.movement.skirmisher-cooldown-ms", 6_000L));
        announceNearby(mob, ChatColor.YELLOW + "↔ " + mob.getType().name().replace('_', ' ') + " dodges!");
        return true;
    }

    private boolean applyClimber(Monster mob, Player player, long now,
                                 org.bukkit.configuration.file.FileConfiguration config) {
        if (!mob.isClimbing() || player.getLocation().getY() <= mob.getLocation().getY() + 1.0D
                || mob.getLocation().distance(player.getLocation()) > 12.0D
                || !ready(mob, climbingCooldownKey, now,
                config.getLong("core.mobs.movement.climbing-cooldown-ms", 5_000L))) return false;

        double lift = clamp(config.getDouble(
                "core.mobs.movement.climbing-pull-force", 0.36D), 0.15D, 0.55D);
        Vector velocity = mob.getVelocity().clone();
        velocity.setY(Math.max(velocity.getY(), lift));
        mob.setVelocity(velocity);
        setNext(mob, climbingCooldownKey, now,
                config.getLong("core.mobs.movement.climbing-cooldown-ms", 5_000L));
        announceNearby(mob, ChatColor.GREEN + "↑ Spider climbing boost!");
        return true;
    }

    private void announceNearby(Monster mob, String message) {
        if (!plugin.getConfig().getBoolean("core.hud.enabled", true)
                || !plugin.getConfig().getBoolean("core.hud.combat-feedback.mob-abilities", true)) return;
        try {
            var ui = ((Platinum) plugin).getUiModule().service();
            for (Player viewer : mob.getWorld().getPlayers()) {
                if (viewer.getLocation().distanceSquared(mob.getLocation()) <= 18.0D * 18.0D) {
                    ui.actionBar(viewer, message, 35, 24L);
                }
            }
        } catch (RuntimeException ignored) {
            // Feedback is optional; movement must never fail because a HUD is unavailable.
        }
    }

    private boolean ready(Monster mob, NamespacedKey key, long now, long configuredCooldown) {
        long cooldown = Math.max(2_000L, Math.min(30_000L, configuredCooldown));
        Long next = mob.getPersistentDataContainer().get(key, PersistentDataType.LONG);
        return next == null || next <= now;
    }

    private void setNext(Monster mob, NamespacedKey key, long now, long configuredCooldown) {
        long cooldown = Math.max(2_000L, Math.min(30_000L, configuredCooldown));
        mob.getPersistentDataContainer().set(
                key, PersistentDataType.LONG, now + cooldown);
    }

    private Vector toward(Monster mob, Player player) {
        return player.getLocation().toVector()
                .subtract(mob.getLocation().toVector()).setY(0.0D).normalize();
    }

    private void capHorizontal(Vector vector, double maximum) {
        double horizontal = Math.sqrt(vector.getX() * vector.getX() + vector.getZ() * vector.getZ());
        if (horizontal > maximum && horizontal > 0.0D) {
            double scale = maximum / horizontal;
            vector.setX(vector.getX() * scale);
            vector.setZ(vector.getZ() * scale);
        }
    }

    private int clamp(int value, int minimum, int maximum) {
        return Math.max(minimum, Math.min(maximum, value));
    }

    private double clamp(double value, double minimum, double maximum) {
        return Math.max(minimum, Math.min(maximum, value));
    }
}
