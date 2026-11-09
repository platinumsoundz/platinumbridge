package com.platinum.core.mob;

import com.platinum.core.module.ModuleContext;
import com.platinum.core.module.PlatinumModule;
import org.bukkit.NamespacedKey;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Budgeted first mob AI slice. Designated ground hunters can perform a short,
 * cooldown-limited pursuit burst. No per-mob repeating tasks are created.
 */
public final class MobBehaviourModule implements PlatinumModule {
    private static final Set<EntityType> GROUND_HUNTERS = Set.of(
            EntityType.ZOMBIE, EntityType.HUSK, EntityType.DROWNED,
            EntityType.PIGLIN, EntityType.ZOMBIFIED_PIGLIN,
            EntityType.VINDICATOR, EntityType.PILLAGER
    );
    private final Set<UUID> processedThisPulse = new HashSet<>();
    private JavaPlugin plugin;
    private NamespacedKey cooldownKey;

    @Override public String id() { return "mob-behaviours"; }
    @Override public String displayName() { return "Budgeted Mob Behaviour AI"; }

    @Override
    public void enable(ModuleContext context) {
        plugin = context.plugin();
        cooldownKey = new NamespacedKey(plugin, "ground_hunter_next_burst");
        context.runTaskTimer(this::tickGroundHunters, 10L, 10L);
    }

    private void tickGroundHunters() {
        var config = plugin.getConfig();
        if (!config.getBoolean("core.mobs.enabled", false)
                || !config.getBoolean("core.mobs.movement.enabled", false)
                || !config.getBoolean("core.mobs.movement.ground-hunter", false)) return;

        int perPlayerCap = Math.max(1, Math.min(12,
                config.getInt("core.mobs.limits.max-special-mobs-near-player", 4)));
        int globalBudget = Math.max(1, Math.min(40,
                config.getInt("core.mobs.limits.max-ground-hunter-updates-per-pulse", 16)));
        int scanBudget = Math.max(globalBudget, Math.min(512,
                config.getInt("core.mobs.limits.max-ground-hunter-scans-per-pulse", 128)));
        double radius = Math.max(8.0D, Math.min(48.0D,
                config.getDouble("core.mobs.movement.ground-hunter-radius", 24.0D)));
        long cooldown = Math.max(2_000L, config.getLong(
                "core.mobs.movement.ground-hunter-cooldown-ms", 8_000L));
        double boost = Math.max(0.1D, Math.min(0.8D, config.getDouble(
                "core.mobs.movement.ground-hunter-boost", 0.32D)));
        long now = System.currentTimeMillis();
        int updated = 0;
        int scanned = 0;
        processedThisPulse.clear();

        outer:
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            if (!player.isOnline() || player.isDead()) continue;
            int nearPlayer = 0;
            for (var entity : player.getNearbyEntities(radius, radius, radius)) {
                if (++scanned > scanBudget) break outer;
                if (!(entity instanceof Monster monster) || !GROUND_HUNTERS.contains(monster.getType())
                        || monster.getTarget() != player || !monster.hasLineOfSight(player)
                        || monster.isDead() || !processedThisPulse.add(monster.getUniqueId())) continue;
                if (++nearPlayer > perPlayerCap || updated >= globalBudget) break;
                var data = monster.getPersistentDataContainer();
                Long next = data.get(cooldownKey, PersistentDataType.LONG);
                if (next != null && next > now) continue;
                double distance = monster.getLocation().distance(player.getLocation());
                if (distance < 5.0D || distance > radius) continue;

                Vector direction = player.getLocation().toVector()
                        .subtract(monster.getLocation().toVector()).setY(0.0D);
                if (direction.lengthSquared() < 0.01D) continue;
                Vector current = monster.getVelocity().clone().setY(0.0D).multiply(0.35D);
                Vector impulse = direction.normalize().multiply(boost).add(current);
                if (impulse.length() > 0.65D) impulse.normalize().multiply(0.65D);
                impulse.setY(Math.max(0.08D, monster.getVelocity().getY()));
                monster.setVelocity(impulse);
                data.set(cooldownKey, PersistentDataType.LONG, now + cooldown);
                updated++;
                if (updated >= globalBudget) break;
            }
            if (updated >= globalBudget || scanned >= scanBudget) break;
        }
    }
}
