package com.platinum.core.spawn;

import org.bukkit.Material;

/** Material-level hazards that make a configured player arrival point unsafe. */
public final class SpawnVillageSafetyRules {
    private SpawnVillageSafetyRules() { }

    public static boolean isHazardous(Material material) {
        if (material == null) return true;
        return switch (material) {
            case FIRE, SOUL_FIRE, MAGMA_BLOCK, CAMPFIRE, SOUL_CAMPFIRE,
                    CACTUS, SWEET_BERRY_BUSH, WITHER_ROSE, POINTED_DRIPSTONE, POWDER_SNOW -> true;
            default -> false;
        };
    }
}
