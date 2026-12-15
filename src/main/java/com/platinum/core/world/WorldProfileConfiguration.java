package com.platinum.core.world;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Parses the optional world-profile and feature-provider configuration.
 * This class validates configuration but does not change runtime ownership.
 */
public record WorldProfileConfiguration(WorldProfileRegistry worldProfiles,
                                        FeatureOwnershipRegistry featureOwnership) {

    public WorldProfileConfiguration {
        Objects.requireNonNull(worldProfiles, "worldProfiles");
        Objects.requireNonNull(featureOwnership, "featureOwnership");
    }

    public static WorldProfileConfiguration load(FileConfiguration config) {
        Objects.requireNonNull(config, "config");
        ConfigurationSection core = config.getConfigurationSection("core");
        ConfigurationSection profileSection = core == null
                ? null : core.getConfigurationSection("world-profiles");
        if (profileSection == null) {
            // Existing installations keep their own config.yml when the plugin updates.
            // Missing new keys therefore receive safe defaults instead of breaking startup.
            return safeDefaults();
        }

        ConfigurationSection definitions = profileSection.getConfigurationSection("profiles");
        if (definitions == null || definitions.getKeys(false).isEmpty()) {
            // Older server installations may retain a partial section from an earlier
            // configuration version. Empty definitions are not a reason to disable the
            // entire plugin: keep worlds legacy-owned until profiles are configured.
            return safeDefaults(core);
        }

        List<WorldProfile> profiles = new ArrayList<>();
        for (String id : definitions.getKeys(false)) {
            ConfigurationSection definition = definitions.getConfigurationSection(id);
            if (definition == null) {
                throw new IllegalArgumentException("World profile '" + id + "' must be a section.");
            }
            String rawKind = definition.getString("kind", "");
            WorldProfile.Kind kind;
            try {
                kind = WorldProfile.Kind.valueOf(rawKind.trim().toUpperCase(Locale.ROOT));
            } catch (RuntimeException invalidKind) {
                throw new IllegalArgumentException("World profile '" + id
                        + "' has an invalid kind: " + rawKind, invalidKind);
            }
            profiles.add(new WorldProfile(id, kind));
        }

        Map<String, String> assignments = new LinkedHashMap<>();
        ConfigurationSection worlds = profileSection.getConfigurationSection("assignments");
        if (worlds != null) {
            for (String worldName : worlds.getKeys(false)) {
                assignments.put(worldName, worlds.getString(worldName, ""));
            }
        }

        String fallback = profileSection.getString("fallback", "legacy");
        WorldProfileRegistry worldRegistry = new WorldProfileRegistry(profiles, assignments, fallback);
        FeatureOwnershipRegistry ownershipRegistry = new FeatureOwnershipRegistry(
                parseOwnership(core.getConfigurationSection("feature-ownership")));
        return new WorldProfileConfiguration(worldRegistry, ownershipRegistry);
    }

    public static WorldProfileConfiguration safeDefaults() {
        return safeDefaults(null);
    }

    private static WorldProfileConfiguration safeDefaults(ConfigurationSection core) {
        WorldProfileRegistry profiles = new WorldProfileRegistry(
                List.of(
                        new WorldProfile("legacy", WorldProfile.Kind.LEGACY),
                        new WorldProfile("platinum", WorldProfile.Kind.PLATINUM)),
                Map.of(),
                "legacy");
        List<FeatureOwnership> ownership = core == null
                ? List.of()
                : parseOwnership(core.getConfigurationSection("feature-ownership"));
        return new WorldProfileConfiguration(profiles, new FeatureOwnershipRegistry(ownership));
    }

    private static List<FeatureOwnership> parseOwnership(ConfigurationSection root) {
        if (root == null) return List.of();
        List<FeatureOwnership> rules = new ArrayList<>();
        for (String featureId : root.getKeys(false)) {
            ConfigurationSection feature = root.getConfigurationSection(featureId);
            if (feature == null) {
                throw new IllegalArgumentException("Feature ownership '" + featureId + "' must be a section.");
            }
            if (feature.contains("server")) {
                rules.add(FeatureOwnership.server(featureId,
                        parseProvider(feature.getString("server"), featureId, "server")));
            }
            addScopedRules(rules, featureId, feature.getConfigurationSection("profiles"), FeatureScope.PROFILE);
            addScopedRules(rules, featureId, feature.getConfigurationSection("worlds"), FeatureScope.WORLD);
            addScopedRules(rules, featureId, feature.getConfigurationSection("players"), FeatureScope.PLAYER);
            addScopedRules(rules, featureId, feature.getConfigurationSection("events"), FeatureScope.EVENT);
        }
        return List.copyOf(rules);
    }

    private static void addScopedRules(List<FeatureOwnership> rules, String featureId,
                                       ConfigurationSection section, FeatureScope scope) {
        if (section == null) return;
        for (String scopeId : section.getKeys(false)) {
            FeatureProvider provider = parseProvider(section.getString(scopeId), featureId,
                    scope.name().toLowerCase(Locale.ROOT) + ":" + scopeId);
            rules.add(new FeatureOwnership(featureId, scope, scopeId, provider));
        }
    }

    private static FeatureProvider parseProvider(String raw, String featureId, String location) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("Missing provider for feature '" + featureId
                    + "' at " + location + ".");
        }
        try {
            return FeatureProvider.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException invalidProvider) {
            throw new IllegalArgumentException("Invalid provider '" + raw + "' for feature '"
                    + featureId + "' at " + location + ".", invalidProvider);
        }
    }
}
