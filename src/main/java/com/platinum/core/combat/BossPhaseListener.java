package com.platinum.core.combat;

import org.bukkit.Attribute;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

/** Persistent health-threshold phase transitions for supported vanilla bosses. */
public final class BossPhaseListener implements Listener {
    private final JavaPlugin plugin;
    private final NamespacedKey phaseKey;

    public BossPhaseListener(JavaPlugin plugin) {
        this.plugin = plugin;
        this.phaseKey = new NamespacedKey(plugin, "boss_phase");
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBossDamage(EntityDamageEvent event) {
        if (!plugin.getConfig().getBoolean("core.combat.boss-phases.enabled", true)
                || !(event.getEntity() instanceof LivingEntity boss)
                || !isSupportedBoss(boss.getType())) return;
        var maxHealth = boss.getAttribute(Attribute.MAX_HEALTH);
        if (maxHealth == null || maxHealth.getValue() <= 0.0D) return;
        double projected = Math.max(0.0D, boss.getHealth() - event.getFinalDamage());
        double percent = projected / maxHealth.getValue();
        int phase = percent <= 0.25D ? 4 : percent <= 0.50D ? 3 : percent <= 0.75D ? 2 : 1;
        Integer storedPhase = boss.getPersistentDataContainer().get(phaseKey, PersistentDataType.INTEGER);
        int previous = storedPhase == null ? 0 : storedPhase;
        if (phase <= previous) return;
        boss.getPersistentDataContainer().set(phaseKey, PersistentDataType.INTEGER, phase);
        if (phase <= 1) return;
        String name = boss.getCustomName() == null ? boss.getType().name().replace('_', ' ')
                : boss.getCustomName();
        for (Player player : boss.getWorld().getPlayers()) {
            if (player.getLocation().distanceSquared(boss.getLocation()) > 2_304.0D) continue;
            player.sendTitle("§4" + name, "§cEscalating encounter • Phase " + phase, 5, 35, 10);
            player.sendMessage("§c" + name + " enters encounter phase " + phase + ".");
        }
    }

    private static boolean isSupportedBoss(EntityType type) {
        return type == EntityType.ENDER_DRAGON || type == EntityType.WITHER
                || type == EntityType.WARDEN || type == EntityType.ELDER_GUARDIAN;
    }
}
