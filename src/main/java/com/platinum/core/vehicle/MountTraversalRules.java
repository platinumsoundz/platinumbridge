package com.platinum.core.vehicle;

import java.util.UUID;

/** Pure safety rules for owner-bound mounts and traversal. */
public final class MountTraversalRules {
    private MountTraversalRules() { }

    public static final double DEFAULT_SPEED_MULTIPLIER = 1.0D;
    public static final double MAX_SPEED_MULTIPLIER = 1.5D;

    public static boolean mayRide(UUID owner, UUID rider, boolean mountEnabled) {
        return mountEnabled && owner != null && owner.equals(rider);
    }

    public static boolean maySummon(boolean enabled, boolean alreadyMounted,
                                    boolean destinationChunkLoaded, boolean destinationSafe) {
        return enabled && !alreadyMounted && destinationChunkLoaded && destinationSafe;
    }

    public static double clampSpeedMultiplier(double configuredMultiplier) {
        if (!Double.isFinite(configuredMultiplier)) return DEFAULT_SPEED_MULTIPLIER;
        return Math.max(0.5D, Math.min(MAX_SPEED_MULTIPLIER, configuredMultiplier));
    }

    public static boolean mayDismount(boolean destinationChunkLoaded, boolean destinationSafe) {
        return destinationChunkLoaded && destinationSafe;
    }
}
