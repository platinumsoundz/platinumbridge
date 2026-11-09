package com.platinum.core.mob;

import com.platinum.core.module.ModuleContext;
import com.platinum.core.module.PlatinumModule;
import org.bukkit.NamespacedKey;
import org.bukkit.ChatColor;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Monster;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.persistence.PersistentDataType;

/**
 * Persistent mob identity foundation. This assigns safe baseline metadata only;
 * rank scaling and special AI remain independently disabled until implemented.
 */
public final class MobProfileModule implements PlatinumModule, Listener {
    private org.bukkit.plugin.java.JavaPlugin plugin;
    private NamespacedKey levelKey;
    private NamespacedKey rankKey;

    @Override public String id() { return "mob-profiles"; }
    @Override public String displayName() { return "Mob Profiles and Rank Foundation"; }

    @Override
    public void enable(ModuleContext context) {
        plugin = context.plugin();
        levelKey = new NamespacedKey(plugin, "mob_level");
        rankKey = new NamespacedKey(plugin, "mob_rank");
        context.registerListener(this);
    }

    @EventHandler(ignoreCancelled = true)
    public void onSpawn(CreatureSpawnEvent event) {
        if (!(event.getEntity() instanceof Monster monster)) return;
        if (!plugin.getConfig().getBoolean("core.mobs.enabled", false)) return;
        var data = monster.getPersistentDataContainer();
        if (!data.has(levelKey, PersistentDataType.INTEGER)) {
            int level = Math.max(1, plugin.getConfig().getInt("core.mobs.default-level", 1));
            int maximum = Math.max(level, plugin.getConfig().getInt("core.mobs.max-level", 30));
            data.set(levelKey, PersistentDataType.INTEGER, Math.min(level, maximum));
        }
        if (!data.has(rankKey, PersistentDataType.STRING)) {
            data.set(rankKey, PersistentDataType.STRING, "common");
        }
        if (plugin.getConfig().getBoolean("core.hud.enabled", true)
                && plugin.getConfig().getBoolean("core.hud.nameplates.mobs", true)
                && !monster.hasCustomName()) {
            String rank = data.get(rankKey, PersistentDataType.STRING);
            boolean commonVisible = plugin.getConfig().getBoolean("core.hud.nameplates.common-mobs-visible", false);
            if (!"common".equalsIgnoreCase(rank) || commonVisible) {
                Integer mobLevel = data.get(levelKey, PersistentDataType.INTEGER);
                monster.setCustomName(ChatColor.GRAY + monster.getType().name().replace('_', ' ')
                        + ChatColor.DARK_GRAY + " [Lv. " + (mobLevel == null ? 1 : mobLevel) + "]");
                monster.setCustomNameVisible(true);
            }
        }
    }

    public int level(LivingEntity entity) {
        if (entity == null || levelKey == null) return 1;
        Integer value = entity.getPersistentDataContainer().get(levelKey, PersistentDataType.INTEGER);
        return value == null ? 1 : Math.max(1, value);
    }

    public String rank(LivingEntity entity) {
        if (entity == null || rankKey == null) return "common";
        String value = entity.getPersistentDataContainer().get(rankKey, PersistentDataType.STRING);
        return value == null ? "common" : value;
    }
}
