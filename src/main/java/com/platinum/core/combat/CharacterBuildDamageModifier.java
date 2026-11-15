package com.platinum.core.combat;

import com.platinum.Platinum;
import com.platinum.core.module.ModuleState;
import com.platinum.core.profile.CharacterStatProvider;
import com.platinum.core.profile.PlayerProfile;
import com.platinum.core.profile.PlayerProfileService;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;

/**
 * Bounded PvE-only bridge from character builds into the shared damage pipeline.
 * PvP and named vanilla boss encounters retain their existing damage rules.
 */
public final class CharacterBuildDamageModifier implements CombatModifier {
    private static final double MAX_OUTGOING_MULTIPLIER = 1.15D;
    private static final double MAX_DEFENCE_REDUCTION = 0.10D;

    private final Platinum plugin;

    public CharacterBuildDamageModifier(Platinum plugin) {
        this.plugin = java.util.Objects.requireNonNull(plugin, "plugin");
    }

    @Override public String id() { return "character_build_pve"; }
    @Override public int priority() { return 250; }

    @Override
    public double modify(CombatContext context, double currentDamage) {
        if (!featureEnabled()) return currentDamage;

        Entity attacker = context.attacker();
        if (attacker instanceof Player player && !(context.target() instanceof Player)
                && !isBoss(context.target().getType())) {
            CharacterStatProvider.Snapshot stats = stats(player);
            if (stats != null) {
                double multiplier = bounded(stats.valueOrBase("damage"), 1.0D, MAX_OUTGOING_MULTIPLIER);
                return CombatDamageRules.normalize(currentDamage * multiplier, currentDamage);
            }
        }

        if (context.target() instanceof Player player && !(attacker instanceof Player)
                && attacker != null && !isBoss(attacker.getType())) {
            CharacterStatProvider.Snapshot stats = stats(player);
            if (stats != null) {
                double reduction = bounded(stats.valueOrBase("defence"), 0.0D, MAX_DEFENCE_REDUCTION);
                return CombatDamageRules.normalize(currentDamage * (1.0D - reduction), currentDamage);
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

    private static boolean isBoss(EntityType type) {
        return type == EntityType.ENDER_DRAGON || type == EntityType.WITHER
                || type == EntityType.WARDEN || type == EntityType.ELDER_GUARDIAN;
    }

    private static double bounded(double value, double minimum, double maximum) {
        if (!Double.isFinite(value)) return minimum;
        return Math.max(minimum, Math.min(maximum, value));
    }
}
