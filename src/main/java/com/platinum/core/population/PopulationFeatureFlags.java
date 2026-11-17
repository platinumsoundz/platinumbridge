package com.platinum.core.population;

import org.bukkit.configuration.ConfigurationSection;

import java.util.Objects;

/** Independent opt-in switches; the master gate always overrides child flags. */
public record PopulationFeatureFlags(
        boolean enabled,
        boolean spawning,
        boolean roaming,
        boolean combat,
        boolean respawning,
        boolean gathering,
        boolean interactions,
        boolean companions
) {
    public static PopulationFeatureFlags from(ConfigurationSection section) {
        Objects.requireNonNull(section, "section");
        boolean master = section.getBoolean("enabled", false);
        ConfigurationSection features = section.getConfigurationSection("features");
        if (!master || features == null) {
            return new PopulationFeatureFlags(master, false, false, false, false, false, false, false);
        }
        return new PopulationFeatureFlags(true,
                features.getBoolean("spawning", false),
                features.getBoolean("roaming", false),
                features.getBoolean("combat", false),
                features.getBoolean("respawning", false),
                features.getBoolean("gathering", false),
                features.getBoolean("interactions", false),
                features.getBoolean("companions", false));
    }

    public boolean isFeatureEnabled(String feature) {
        return switch (Objects.requireNonNull(feature, "feature")) {
            case "spawning" -> enabled && spawning;
            case "roaming" -> enabled && roaming;
            case "combat" -> enabled && combat;
            case "respawning" -> enabled && respawning;
            case "gathering" -> enabled && gathering;
            case "interactions" -> enabled && interactions;
            case "companions" -> enabled && companions;
            default -> false;
        };
    }
}
