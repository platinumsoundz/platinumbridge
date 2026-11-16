package com.platinum.core.mob;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;import com.platinum.Platinum;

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
    private static final Set<EntityType> AERIAL_HUNTERS = Set.of(
            EntityType.PHANTOM, EntityType.VEX
    );
    private static final Set<EntityType> AQUATIC_HUNTERS = Set.of(
            EntityType.DROWNED, EntityType.GUARDIAN, EntityType.ELDER_GUARDIAN
    );
    private static final Set<EntityType> CRAWLERS = Set.of(
            EntityType.SILVERFISH, EntityType.ENDERMITE
    );

    private JavaPlugin plugin;
    private ModuleContext moduleContext;
    private NamespacedKey groundCooldownKey;
    private NamespacedKey skirmisherCooldownKey;
    private NamespacedKey climbingCooldownKey;
    private NamespacedKey aerialCooldownKey;
    private NamespacedKey aquaticCooldownKey;
    private NamespacedKey crawlerCooldownKey;

    @Override public String id() { return "mob-behaviours"; }
    @Override public String displayName() { return "Budgeted Mob Behaviour AI"; }
    @Override public java.util.List<String> dependencies() { return java.util.List.of("ui"); }

    @Override
    public java.util.List<com.platinum.core.module.FeatureRegistry.Definition> features() {
        return java.util.List.of(
                new com.platinum.core.module.FeatureRegistry.Definition("mobs.movement", "core.mobs.movement.enabled", java.util.List.of("mobs.core"), false),
                new com.platinum.core.module.FeatureRegistry.Definition("mobs.movement.aerial-hunter", "core.mobs.movement.aerial-hunter", java.util.List.of("mobs.movement"), false),
                new com.platinum.core.module.FeatureRegistry.Definition("mobs.movement.aquatic-hunter", "core.mobs.movement.aquatic-hunter", java.util.List.of("mobs.movement"), false),
                new com.platinum.core.module.FeatureRegistry.Definition("mobs.movement.crawler", "core.mobs.movement.crawler", java.util.List.of("mobs.movement"), false),
                new com.platinum.core.module.FeatureRegistry.Definition("mobs.movement.ground-hunter", "core.mobs.movement.ground-hunter", java.util.List.of("mobs.movement"), false),
                new com.platinum.core.module.FeatureRegistry.Definition("mobs.movement.agile-skirmisher", "core.mobs.movement.agile-skirmisher", java.util.List.of("mobs.movement"), false),
                new com.platinum.core.module.FeatureRegistry.Definition("mobs.movement.climbing", "core.mobs.movement.climbing", java.util.List.of("mobs.movement"), false)
        );
    }

    @Override
    public void enable(ModuleContext context) {
        if (context.storageScope().isTest()) {
            context.markBlocked("Mob behaviour tasks remain disabled in Test Mode until entity state, world effects and scheduled AI callbacks are isolated.");
            return;
        }
        moduleContext = context;
        plugin = context.plugin();
        groundCooldownKey = com.platinum.core.persistence.PersistentDataKeys.key("ground_hunter_next_burst");
        skirmisherCooldownKey = com.platinum.core.persistence.PersistentDataKeys.key("agile_skirmisher_next_dodge");
        climbingCooldownKey = com.platinum.core.persistence.PersistentDataKeys.key("climber_next_pull");
        aerialCooldownKey = com.platinum.core.persistence.PersistentDataKeys.key("aerial_hunter_next_dive");
        aquaticCooldownKey = com.platinum.core.persistence.PersistentDataKeys.key("aquatic_hunter_next_burst");
        crawlerCooldownKey = com.platinum.core.persistence.PersistentDataKeys.key("crawler_next_scamper");
        if (java.util.List.of("mobs.movement.aerial-hunter", "mobs.movement.aquatic-hunter",
                "mobs.movement.crawler", "mobs.movement.ground-hunter",
                "mobs.movement.agile-skirmisher", "mobs.movement.climbing")
                .stream().anyMatch(context::isFeatureEnabled)) {
            context.runTaskTimer(this::tickBehaviours, 10L, 10L);
        }
    }

    private void tickBehaviours() {
        var config = plugin.getConfig();
        if (!featureEnabled("mobs.core")
                || !featureEnabled("mobs.movement")) return;

        int perPlayerCap = clamp(config.getInt(
                "core.mobs.limits.max-special-mobs-near-player", 4), 1, 12);
        int globalBudget = clamp(config.getInt(
                "core.mobs.limits.max-ground-hunter-updates-per-pulse", 16), 1, 40);
        int scanBudget = clamp(config.getInt(
                "core.mobs.limits.max-ground-hunter-scans-per-pulse", 128), globalBudget, 512);
        double radius = clamp(Math.max(
                Math.max(config.getDouble("core.mobs.movement.ground-hunter-radius", 24.0D),
                        config.getDouble("core.mobs.movement.aerial-hunter-max-range", 28.0D)),
                config.getDouble("core.mobs.movement.aquatic-hunter-max-range", 20.0D)), 8.0D, 40.0D);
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

                if (featureEnabled("mobs.movement.aerial-hunter")
                        && AERIAL_HUNTERS.contains(mob.getType())
                        && applyAerialHunter(mob, player, now, config)) {
                    updates++;
                } else if (featureEnabled("mobs.movement.aquatic-hunter")
                        && AQUATIC_HUNTERS.contains(mob.getType())
                        && applyAquaticHunter(mob, player, now, config)) {
                    updates++;
                } else if (featureEnabled("mobs.movement.crawler")
                        && CRAWLERS.contains(mob.getType())
                        && applyCrawler(mob, player, now, config)) {
                    updates++;
                } else if (featureEnabled("mobs.movement.ground-hunter")
                        && GROUND_HUNTERS.contains(mob.getType())
                        && applyGroundHunter(mob, player, now, config)) {
                    updates++;
                } else if (featureEnabled("mobs.movement.agile-skirmisher")
                        && SKIRMISHERS.contains(mob.getType())
                        && applySkirmisher(mob, player, now, config)) {
                    updates++;
                } else if (featureEnabled("mobs.movement.climbing")
                        && CLIMBERS.contains(mob.getType())
                        && applyClimber(mob, player, now, config)) {
                    updates++;
                }
                if (updates >= globalBudget) break;
            }
            if (updates >= globalBudget || scans >= scanBudget) break;
        }
    }

    private boolean applyAerialHunter(Monster mob, Player player, long now,
                                      org.bukkit.configuration.file.FileConfiguration config) {
        double distance = mob.getLocation().distance(player.getLocation());
        double minimum = clamp(config.getDouble(
                "core.mobs.movement.aerial-hunter-min-range", 5.0D), 3.0D, 12.0D);
        double maximum = clamp(config.getDouble(
                "core.mobs.movement.aerial-hunter-max-range", 28.0D), minimum + 1.0D, 40.0D);
        if (distance < minimum || distance > maximum || mob.isInWater()
                || !ready(mob, aerialCooldownKey, now,
                config.getLong("core.mobs.movement.aerial-hunter-cooldown-ms", 7_000L))) return false;

        Vector pursuit = toward3D(mob, player).multiply(clamp(config.getDouble(
                "core.mobs.movement.aerial-hunter-force", 0.28D), 0.10D, 0.55D));
        pursuit.add(mob.getVelocity().clone().multiply(0.25D));
        capVector(pursuit, 0.65D);
        mob.setVelocity(pursuit);
        setNext(mob, aerialCooldownKey, now,
                config.getLong("core.mobs.movement.aerial-hunter-cooldown-ms", 7_000L));
        announceNearby(mob, legacy(NamedTextColor.AQUA, "") + "✈ " + mob.getType().name().replace('_', ' ') + " dives!");
        return true;
    }

    private boolean applyAquaticHunter(Monster mob, Player player, long now,
                                       org.bukkit.configuration.file.FileConfiguration config) {
        double distance = mob.getLocation().distance(player.getLocation());
        double minimum = clamp(config.getDouble(
                "core.mobs.movement.aquatic-hunter-min-range", 3.0D), 2.0D, 10.0D);
        double maximum = clamp(config.getDouble(
                "core.mobs.movement.aquatic-hunter-max-range", 20.0D), minimum + 1.0D, 32.0D);
        if (!mob.isInWater() || !player.isInWater()
                || distance < minimum || distance > maximum
                || !ready(mob, aquaticCooldownKey, now,
                config.getLong("core.mobs.movement.aquatic-hunter-cooldown-ms", 6_000L))) return false;

        Vector pursuit = toward3D(mob, player).multiply(clamp(config.getDouble(
                "core.mobs.movement.aquatic-hunter-force", 0.30D), 0.10D, 0.55D));
        pursuit.add(mob.getVelocity().clone().multiply(0.30D));
        capVector(pursuit, 0.62D);
        mob.setVelocity(pursuit);
        setNext(mob, aquaticCooldownKey, now,
                config.getLong("core.mobs.movement.aquatic-hunter-cooldown-ms", 6_000L));
        announceNearby(mob, legacy(NamedTextColor.BLUE, "") + "≈ " + mob.getType().name().replace('_', ' ') + " surges!");
        return true;
    }

    /**
     * Uses Paper's server-side block collision geometry instead of the deprecated
     * entity ground flag. A small downward probe recognises slabs and stairs.
     */
    private boolean isGrounded(Monster mob) {
        if (mob == null || mob.isInsideVehicle() || mob.isInWater()
                || mob.isClimbing() || mob.isGliding()) return false;
        return mob.getWorld().hasCollisionsIn(
                mob.getBoundingBox().shift(0.0D, -0.03D, 0.0D));
    }

    private boolean applyCrawler(Monster mob, Player player, long now,
                                 org.bukkit.configuration.file.FileConfiguration config) {
        double distance = mob.getLocation().distance(player.getLocation());
        double minimum = clamp(config.getDouble(
                "core.mobs.movement.crawler-min-range", 2.5D), 1.5D, 8.0D);
        double maximum = clamp(config.getDouble(
                "core.mobs.movement.crawler-max-range", 13.0D), minimum + 1.0D, 24.0D);
        if (distance < minimum || distance > maximum || !isGrounded(mob)
                || mob.isInWater() || !ready(mob, crawlerCooldownKey, now,
                config.getLong("core.mobs.movement.crawler-cooldown-ms", 5_500L))) return false;

        Vector burst = toward(mob, player).multiply(clamp(config.getDouble(
                "core.mobs.movement.crawler-force", 0.42D), 0.15D, 0.70D));
        burst.add(mob.getVelocity().clone().setY(0.0D).multiply(0.20D));
        capHorizontal(burst, 0.58D);
        burst.setY(Math.max(0.08D, mob.getVelocity().getY()));
        mob.setVelocity(burst);
        setNext(mob, crawlerCooldownKey, now,
                config.getLong("core.mobs.movement.crawler-cooldown-ms", 5_500L));
        announceNearby(mob, legacy(NamedTextColor.DARK_GREEN, "") + "⌁ " + mob.getType().name().replace('_', ' ') + " scampers!");
        return true;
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
        announceNearby(mob, legacy(NamedTextColor.RED, "") + "⚔ " + mob.getType().name().replace('_', ' ') + " lunges!");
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
                || !isGrounded(mob) || !ready(mob, skirmisherCooldownKey, now,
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
        announceNearby(mob, legacy(NamedTextColor.YELLOW, "") + "↔ " + mob.getType().name().replace('_', ' ') + " dodges!");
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
        announceNearby(mob, legacy(NamedTextColor.GREEN, "") + "↑ Spider climbing boost!");
        return true;
    }

    private void announceNearby(Monster mob, String message) {
        if (!plugin.getConfig().getBoolean("core.hud.enabled", true)
                || !plugin.getConfig().getBoolean("core.hud.combat-feedback.mob-abilities", true)) return;
        try {
            var ui = ((Platinum) plugin).getUiModule().service();
            for (Player viewer : mob.getWorld().getPlayers()) {
                if (viewer.getLocation().distanceSquared(mob.getLocation()) <= 18.0D * 18.0D) {
                    ui.actionBarOwned(viewer, "mob-ability-feedback", message, 35, 24L);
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
        Vector direction = player.getLocation().toVector()
                .subtract(mob.getLocation().toVector()).setY(0.0D);
        return direction.lengthSquared() < 1.0E-6D ? new Vector() : direction.normalize();
    }

    private Vector toward3D(Monster mob, Player player) {
        Vector direction = player.getLocation().toVector().subtract(mob.getLocation().toVector());
        return direction.lengthSquared() < 1.0E-6D ? new Vector() : direction.normalize();
    }

    private void capVector(Vector vector, double maximum) {
        double length = vector.length();
        if (length > maximum && length > 0.0D) vector.multiply(maximum / length);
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
    private static String legacy(NamedTextColor color, String value) {
        String text = value.isEmpty() ? " " : value;
        String serialized = LegacyComponentSerializer.legacySection().serialize(Component.text(text, color));
        return value.isEmpty() ? serialized.substring(0, serialized.length() - 1) : serialized;
    }

    private boolean featureEnabled(String featureId) {
        return moduleContext != null && moduleContext.isFeatureEnabled(featureId);
    }

}