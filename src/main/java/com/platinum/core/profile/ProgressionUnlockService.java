package com.platinum.core.profile;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Applies level-based unlock rules to Platinum-owned abilities.
 *
 * Rules are opt-in through core.progression.ability-unlocks. Existing manual
 * unlocks are never removed when a player's level or configuration changes.
 */
public final class ProgressionUnlockService {

    private final JavaPlugin plugin;

    public ProgressionUnlockService(JavaPlugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
    }

    public Map<String, Integer> configuredUnlocks() {
        ConfigurationSection section =
                plugin.getConfig().getConfigurationSection("core.progression.ability-unlocks");
        Map<String, Integer> result = new LinkedHashMap<>();
        if (section == null) {
            return Map.of();
        }
        for (String rawId : section.getKeys(false)) {
            String id = normalizeId(rawId);
            int requiredLevel = section.getInt(rawId, -1);
            if (requiredLevel < 1) {
                plugin.getLogger().warning("[Progression] Ignoring ability unlock '" + rawId
                        + "': required level must be positive.");
                continue;
            }
            result.put(id, requiredLevel);
        }
        return Map.copyOf(result);
    }

    /**
     * Unlocks every configured ability whose level requirement has been met.
     * Returns the IDs newly unlocked. This method never revokes manual grants.
     */
    public java.util.List<String> reconcile(PlayerProfile profile) {
        Objects.requireNonNull(profile, "profile");
        java.util.List<String> unlocked = new java.util.ArrayList<>();
        for (Map.Entry<String, Integer> rule : configuredUnlocks().entrySet()) {
            if (profile.level() >= rule.getValue() && !profile.hasAbility(rule.getKey())
                    && !profile.isAbilityLocked(rule.getKey())) {
                profile.unlockAbility(rule.getKey());
                unlocked.add(rule.getKey());
            }
        }
        return java.util.List.copyOf(unlocked);
    }

    public boolean isLevelGated(String abilityId) {
        return configuredUnlocks().containsKey(normalizeId(abilityId));
    }

    public boolean isUnlocked(Player player, String abilityId) {
        Objects.requireNonNull(player, "player");
        String id = normalizeId(abilityId);
        if (!isLevelGated(id)) {
            return true;
        }
        if (!(plugin instanceof com.platinum.Platinum platinum)
                || platinum.getPlayerProfileModule() == null) {
            return false;
        }
        try {
            return platinum.getPlayerProfileModule().profiles()
                    .get(player.getUniqueId())
                    .map(profile -> profile.hasAbility(id))
                    .orElse(false);
        } catch (RuntimeException unavailable) {
            return false;
        }
    }

    public int reconcileAndSave(PlayerProfileService profiles, PlayerProfile profile) throws IOException {
        java.util.List<String> newlyUnlocked = reconcile(profile);
        if (!newlyUnlocked.isEmpty()) {
            profiles.save(profile.playerId());
        }
        return newlyUnlocked.size();
    }

    private static String normalizeId(String rawId) {
        String id = Objects.requireNonNull(rawId, "abilityId").trim().toLowerCase(Locale.ROOT);
        if (!id.matches("[a-z0-9][a-z0-9._-]{0,63}")) {
            throw new IllegalArgumentException("Invalid ability ID in progression configuration: " + rawId);
        }
        return id;
    }
}
