package com.platinum.core.survival;

/** Pure shelter scoring shared by exposure checks and player feedback. */
public final class ShelterQuality {
    public record Assessment(double quality, double roofCoverage,
                             double enclosureCoverage, boolean protectedFromRain,
                             double warmth, boolean waterAvailable) { }

    private ShelterQuality() { }

    private static void validateCounts(int solidRoofBlocks, int totalRoofBlocks,
                                       int solidWallBlocks, int totalWallBlocks,
                                       int insulatingBlocks, int heatSources) {
        if (totalRoofBlocks < 1 || totalRoofBlocks > 256
                || totalWallBlocks < 1 || totalWallBlocks > 256
                || solidRoofBlocks < 0 || solidRoofBlocks > totalRoofBlocks
                || solidWallBlocks < 0 || solidWallBlocks > totalWallBlocks
                || insulatingBlocks < 0 || insulatingBlocks > 256
                || heatSources < 0 || heatSources > 16) {
            throw new IllegalArgumentException("Shelter block counts are outside valid bounds.");
        }
    }

    public static Assessment assess(int solidRoofBlocks, int totalRoofBlocks,
                                    int solidWallBlocks, int totalWallBlocks,
                                    boolean roofDirectlyAbovePlayer) {
        validateCounts(solidRoofBlocks, totalRoofBlocks, solidWallBlocks, totalWallBlocks, 0, 0);
        double roof = (double) solidRoofBlocks / totalRoofBlocks;
        double enclosure = (double) solidWallBlocks / totalWallBlocks;
        double quality = Math.max(0.0D, Math.min(100.0D, (roof * 70.0D) + (enclosure * 30.0D)));
        return new Assessment(quality, roof, enclosure, roofDirectlyAbovePlayer, 0.0D, false);
    }

    public static Assessment assess(int solidRoofBlocks, int totalRoofBlocks,
                                    int solidWallBlocks, int totalWallBlocks,
                                    boolean roofDirectlyAbovePlayer,
                                    int insulatingBlocks, int heatSources, boolean waterAvailable) {
        if (totalRoofBlocks < 1 || totalRoofBlocks > 256
                || totalWallBlocks < 1 || totalWallBlocks > 256
                || solidRoofBlocks < 0 || solidRoofBlocks > totalRoofBlocks
                || solidWallBlocks < 0 || solidWallBlocks > totalWallBlocks
                || insulatingBlocks < 0 || insulatingBlocks > 256
                || heatSources < 0 || heatSources > 16) {
            throw new IllegalArgumentException("Shelter block counts are outside valid bounds.");
        }
        double roof = (double) solidRoofBlocks / totalRoofBlocks;
        double enclosure = (double) solidWallBlocks / totalWallBlocks;
        double warmth = Math.min(1.0D, (insulatingBlocks / 8.0D) + (heatSources > 0 ? 0.5D : 0.0D));
        double quality = Math.max(0.0D, Math.min(100.0D,
                (roof * 60.0D) + (enclosure * 20.0D) + (warmth * 10.0D) + (waterAvailable ? 10.0D : 0.0D)));
        return new Assessment(quality, roof, enclosure, roofDirectlyAbovePlayer, warmth, waterAvailable);
    }
}
