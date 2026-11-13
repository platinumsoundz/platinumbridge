package com.platinum.core.population;

import org.bukkit.configuration.ConfigurationSection;

import java.util.Objects;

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
                || spawnSearchRadius < 0 || spawnSearchRadius > 16
                || respawnDelaySeconds < 0L || respawnDelaySeconds > 604_800L
                || gatheringCooldownTicks < 1 || gatheringCooldownTicks > 12_000
                || !Double.isFinite(movementSpeed) || movementSpeed < 0.01D || movementSpeed > 0.35D) {
            throw new IllegalArgumentException("Population runtime limits are outside their safe bounds.");
        }
    }

    public static PopulationRuntimeLimits from(ConfigurationSection section) {
        Objects.requireNonNull(section, "section");
        PopulationRuntimeLimits defaults = DEFAULT;
        return new PopulationRuntimeLimits(
                boundedInt(section.getInt("maximum-npcs-per-world", defaults.maximumNpcsPerWorld()),
                        1, 5_000, defaults.maximumNpcsPerWorld()),
                boundedInt(section.getInt("maximum-npcs-per-chunk", defaults.maximumNpcsPerChunk()),
                        1, 16, defaults.maximumNpcsPerChunk()),
                boundedInt(section.getInt("maximum-updates-per-tick", defaults.maximumUpdatesPerTick()),
                        1, 1_000, defaults.maximumUpdatesPerTick()),
                boundedInt(section.getInt("spawn-search-radius", defaults.spawnSearchRadius()),
                        0, 16, defaults.spawnSearchRadius()),
                boundedLong(section.getLong("respawn-delay-seconds", defaults.respawnDelaySeconds()),
                        0L, 604_800L, defaults.respawnDelaySeconds()),
                boundedInt(section.getInt("gathering-cooldown-ticks", defaults.gatheringCooldownTicks()),
                        1, 12_000, defaults.gatheringCooldownTicks()),
                boundedDouble(section.getDouble("movement-speed", defaults.movementSpeed()),
                        0.01D, 0.35D, defaults.movementSpeed()));
    }

    private static int boundedInt(int value, int min, int max, int fallback) {
        return value < min || value > max ? fallback : value;
    }
    private static long boundedLong(long value, long min, long max, long fallback) {
        return value < min || value > max ? fallback : value;
    }
    private static double boundedDouble(double value, double min, double max, double fallback) {
        return !Double.isFinite(value) || value < min || value > max ? fallback : value;
    }
}
