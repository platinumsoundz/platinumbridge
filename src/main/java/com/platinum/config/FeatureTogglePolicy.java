package com.platinum.config;

import org.bukkit.configuration.ConfigurationSection;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

/**
 * Enforces parent/child relationships for optional gameplay feature switches.
 * Module loading remains independent; this policy only governs gameplay gates.
 */
public final class FeatureTogglePolicy {
    private static final Map<String, List<String>> CHILDREN = Map.of(
            "core.adventure.enabled", List.of(
                    "core.adventure.bestiary.enabled",
                    "core.adventure.pets.enabled",
                    "core.adventure.exploration.enabled",
                    "core.adventure.activities.enabled"),
            "core.adventure.pets.enabled", List.of("core.adventure.pets.stable.enabled"),
            "core.dungeons.enabled", List.of("core.dungeons.arena.enabled"),
            "core.vehicles.enabled", List.of(
                    "core.vehicles.garage.enabled",
                    "core.vehicles.racing.enabled")
    );

    private static final Map<String, String> PARENTS = Map.of(
            "core.adventure.bestiary.enabled", "core.adventure.enabled",
            "core.adventure.pets.enabled", "core.adventure.enabled",
            "core.adventure.pets.stable.enabled", "core.adventure.pets.enabled",
            "core.adventure.exploration.enabled", "core.adventure.enabled",
            "core.adventure.activities.enabled", "core.adventure.enabled",
            "core.dungeons.arena.enabled", "core.dungeons.enabled",
            "core.vehicles.garage.enabled", "core.vehicles.enabled",
            "core.vehicles.racing.enabled", "core.vehicles.enabled"
    );

    private FeatureTogglePolicy() { }

    public static List<String> childrenOf(String parentPath) {
        LinkedHashSet<String> descendants = new LinkedHashSet<>();
        collectChildren(parentPath, descendants);
        return List.copyOf(descendants);
    }

    private static void collectChildren(String parentPath, LinkedHashSet<String> descendants) {
        for (String child : CHILDREN.getOrDefault(parentPath, List.of())) {
            if (descendants.add(child)) collectChildren(child, descendants);
        }
    }

    public static String requiredParent(String featurePath) {
        return PARENTS.get(featurePath);
    }

    public static boolean isBlocked(ConfigurationSection configuration, String featurePath) {
        String parent = requiredParent(featurePath);
        while (parent != null) {
            if (!configuration.getBoolean(parent, false)) return true;
            parent = requiredParent(parent);
        }
        return false;
    }
}
