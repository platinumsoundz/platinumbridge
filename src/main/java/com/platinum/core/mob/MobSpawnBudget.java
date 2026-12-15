package com.platinum.core.mob;

/** Pure, bounded spawn-pressure decisions. Only natural spawns are subject to this budget. */
public final class MobSpawnBudget {
    private MobSpawnBudget() { }

    public static boolean allowsNaturalSpawn(int nearbyHostiles, int maximumNearby) {
        int maximum = clamp(maximumNearby, 1, 256);
        return Math.max(0, nearbyHostiles) < maximum;
    }

    public static int allowedWaveSize(int requested, int currentlyActive, int maximumActive,
                                      int perWaveMaximum) {
        int request = clamp(requested, 0, 256);
        int active = Math.max(0, currentlyActive);
        int maximum = clamp(maximumActive, 0, 512);
        int waveCap = clamp(perWaveMaximum, 0, 64);
        return Math.max(0, Math.min(Math.min(request, waveCap), maximum - active));
    }

    public static int clamp(int value, int minimum, int maximum) {
        return Math.max(minimum, Math.min(maximum, value));
    }
}
