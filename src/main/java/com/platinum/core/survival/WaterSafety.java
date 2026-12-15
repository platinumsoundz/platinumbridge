package com.platinum.core.survival;

import org.bukkit.block.Biome;

/** Conservative source-water risk classification; it never treats an unknown biome as contaminated. */
public final class WaterSafety {
    public record Assessment(boolean sourceFound, boolean safe, String biome) { }

    private WaterSafety() { }

    public static boolean isPotentiallyContaminated(Biome biome) {
        if (biome == null) return true;
        String biomeKey = biome.getKey().getKey().toUpperCase(java.util.Locale.ROOT);
        return switch (biomeKey) {
            case "SWAMP", "MANGROVE_SWAMP", "JUNGLE", "BAMBOO_JUNGLE", "SPARSE_JUNGLE" -> true;
            default -> false;
        };
    }

    public static Assessment assess(Biome biome) {
        if (biome == null) return new Assessment(false, false, "unknown");
        return new Assessment(true, !isPotentiallyContaminated(biome), biome.getKey().getKey().toUpperCase(java.util.Locale.ROOT));
    }
}
