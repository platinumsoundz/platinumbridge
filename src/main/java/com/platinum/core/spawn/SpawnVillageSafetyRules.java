package com.platinum.core.spawn;

import org.bukkit.Material;

/** Material-level hazards that make a configured player arrival point unsafe. */
public final class SpawnVillageSafetyRules {
    private SpawnVillageSafetyRules() { }

    /**
     * Checks the coordinate envelope needed for a two-block-high arrival space
     * with one solid floor block. The world-border and block-material checks are
     * performed by the caller after confirming the target chunk is already loaded.
     */
    public static boolean isValidArrivalPosition(double x, double y, double z,
                                                 int minWorldHeight, int maxWorldHeight) {
        if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z)
                || minWorldHeight >= maxWorldHeight) return false;
        int feetY = (int) Math.floor(y);
        // Spawn-village arrivals must remain above the zero-height safety boundary.
        return feetY > 0 && feetY - 1 >= minWorldHeight && feetY + 1 < maxWorldHeight;
    }

    public static boolean isHazardous(Material material) {
        if (material == null) return true;
        return switch (material) {
            case FIRE, SOUL_FIRE, MAGMA_BLOCK, CAMPFIRE, SOUL_CAMPFIRE,
                    CACTUS, SWEET_BERRY_BUSH, WITHER_ROSE, POINTED_DRIPSTONE, POWDER_SNOW -> true;
            default -> false;
        };
    }
}
