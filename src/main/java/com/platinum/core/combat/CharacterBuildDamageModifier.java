package com.platinum.core.combat;

import com.platinum.Platinum;
import com.platinum.core.module.ModuleState;
import com.platinum.core.profile.CharacterStatProvider;
import com.platinum.core.profile.PlayerProfile;
import com.platinum.core.profile.PlayerProfileService;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.NamespacedKey;
import org.bukkit.persistence.PersistentDataType;

/**
 * Bounded PvE-only bridge from character builds into the shared damage pipeline.
 * PvP and named vanilla boss encounters retain their existing damage rules.
 */
public final class CharacterBuildDamageModifier implements CombatModifier {
    private final Platinum plugin;
    private final NamespacedKey rankKey;

    public CharacterBuildDamageModifier(Platinum plugin) {
        this.plugin = java.util.Objects.requireNonNull(plugin, "plugin");
        this.rankKey = new NamespacedKey(plugin, "mob_rank");
    }

    @Override public String id() { return "character_build_pve"; }
    @Override public int priority() { return 250; }

    @Override
    public double modify(CombatContext context, double currentDamage) {
        if (!featureEnabled()) return currentDamage;

        Entity attacker = context.attacker();
        if (attacker instanceof Player player && !(context.target() instanceof Player)
                && !isBoss(context.target())) {
            CharacterStatProvider.Snapshot stats = stats(player);
            if (stats != null) {
                return CharacterBuildCombatRules.outgoingDamage(
                        currentDamage, stats.valueOrBase("damage"));
            }
        }

        if (context.target() instanceof Player player && !(attacker instanceof Player)
                && attacker != null && !isBoss(attacker)) {
            CharacterStatProvider.Snapshot stats = stats(player);
            if (stats != null) {
                return CharacterBuildCombatRules.incomingMobDamage(
                        currentDamage, stats.valueOrBase("defence"));
            }
        }
        return currentDamage;
    }

    private CharacterStatProvider.Snapshot stats(Player player) {
        try {
            PlayerProfileService profiles = plugin.getPlayerProfileModule().profiles();
            PlayerProfile profile = profiles.get(player.getUniqueId()).orElse(null);
            if (profile == null) return null;
            return plugin.getCharacterBuildModule().statProvider().snapshot(profile, true);
        } catch (RuntimeException unavailable) {
            return null;
        }
    }

    private boolean featureEnabled() {
        var registry = plugin.getModuleRegistry();
        return registry != null && registry.stateOf("character-build") == ModuleState.ENABLED
                && registry.isFeatureEnabled("character-build.gameplay");
    }

    private boolean isBoss(Entity entity) {
        EntityType type = entity.getType();
        if (type == EntityType.ENDER_DRAGON || type == EntityType.WITHER
                || type == EntityType.WARDEN || type == EntityType.ELDER_GUARDIAN) return true;
        if (entity instanceof org.bukkit.entity.LivingEntity living) {
            String rank = living.getPersistentDataContainer().get(rankKey, PersistentDataType.STRING);
            return CharacterBuildCombatRules.isBossRank(rank);
        }
        return false;
    }

}
