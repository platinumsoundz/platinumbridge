package com.platinum.core.population;

import org.bukkit.configuration.ConfigurationSection;

import java.util.Objects;
import java.util.function.Consumer;

/** Validated global limits for NPC population, AI work, movement and gathering. */
public record PopulationRuntimeLimits(
        int maximumNpcsPerWorld,
        int maximumNpcsPerChunk,
        int maximumUpdatesPerTick,
        int spawnSearchRadius,
        long respawnDelaySeconds,
        int gatheringCooldownTicks,
        double movementSpeed
) {
    public static final PopulationRuntimeLimits DEFAULT = new PopulationRuntimeLimits(
            250, 4, 20, 8, 60L, 100, 0.15D);

    public PopulationRuntimeLimits {
        if (maximumNpcsPerWorld < 1 || maximumNpcsPerWorld > 5_000
                || maximumNpcsPerChunk < 1 || maximumNpcsPerChunk > 16
                || maximumUpdatesPerTick < 1 || maximumUpdatesPerTick > 1_000
                || spawnSearchRadius < 0 || spawnSearchRadius > 8
                || respawnDelaySeconds < 0L || respawnDelaySeconds > 604_800L
                || gatheringCooldownTicks < 1 || gatheringCooldownTicks > 12_000
                || !Double.isFinite(movementSpeed) || movementSpeed < 0.01D || movementSpeed > 0.35D) {
            throw new IllegalArgumentException("Population runtime limits are outside their safe bounds.");
        }
    }

    public static PopulationRuntimeLimits from(ConfigurationSection section) {
        return from(section, ignored -> { });
    }

    /** Loads safe defaults for invalid values and reports each rejected configured value. */
    public static PopulationRuntimeLimits from(ConfigurationSection section, Consumer<String> warning) {
        Objects.requireNonNull(section, "section");
        Objects.requireNonNull(warning, "warning");
        PopulationRuntimeLimits defaults = DEFAULT;
        return new PopulationRuntimeLimits(
                boundedInt(section, "maximum-npcs-per-world",
                        defaults.maximumNpcsPerWorld(), 1, 5_000, warning),
                boundedInt(section, "maximum-npcs-per-chunk",
                        defaults.maximumNpcsPerChunk(), 1, 16, warning),
                boundedInt(section, "maximum-updates-per-tick",
                        defaults.maximumUpdatesPerTick(), 1, 1_000, warning),
                boundedInt(section, "spawn-search-radius",
                        defaults.spawnSearchRadius(), 0, 8, warning),
                boundedLong(section, "respawn-delay-seconds",
                        defaults.respawnDelaySeconds(), 0L, 604_800L, warning),
                boundedInt(section, "gathering-cooldown-ticks",
                        defaults.gatheringCooldownTicks(), 1, 12_000, warning),
                boundedDouble(section, "movement-speed",
                        defaults.movementSpeed(), 0.01D, 0.35D, warning));
    }

    private static int boundedInt(ConfigurationSection section, String key, int fallback,
                                  int min, int max, Consumer<String> warning) {
        if (!section.contains(key)) return fallback;
        int value = section.getInt(key, fallback);
        if (value < min || value > max) {
            warning.accept("Invalid core.population." + key + "; using safe default " + fallback + ".");
            return fallback;
        }
        return value;
    }

    private static long boundedLong(ConfigurationSection section, String key, long fallback,
                                    long min, long max, Consumer<String> warning) {
        if (!section.contains(key)) return fallback;
        long value = section.getLong(key, fallback);
        if (value < min || value > max) {
            warning.accept("Invalid core.population." + key + "; using safe default " + fallback + ".");
            return fallback;
        }
        return value;
    }

    private static double boundedDouble(ConfigurationSection section, String key, double fallback,
                                        double min, double max, Consumer<String> warning) {
        if (!section.contains(key)) return fallback;
        double value = section.getDouble(key, fallback);
        if (!Double.isFinite(value) || value < min || value > max) {
            warning.accept("Invalid core.population." + key + "; using safe default " + fallback + ".");
            return fallback;
        }
        return value;
    }
}
