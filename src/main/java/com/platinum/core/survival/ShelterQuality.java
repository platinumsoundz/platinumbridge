package com.platinum.core.survival;

/** Pure shelter scoring shared by exposure checks and future shelter feedback. */
public final class ShelterQuality {
    public record Assessment(double quality, double roofCoverage,
                             double enclosureCoverage, boolean protectedFromRain) { }

    private ShelterQuality() { }

    public static Assessment assess(int solidRoofBlocks, int totalRoofBlocks,
                                    int solidWallBlocks, int totalWallBlocks,
                                    boolean roofDirectlyAbovePlayer) {
        if (totalRoofBlocks < 1 || totalRoofBlocks > 256
                || totalWallBlocks < 1 || totalWallBlocks > 256
                || solidRoofBlocks < 0 || solidRoofBlocks > totalRoofBlocks
                || solidWallBlocks < 0 || solidWallBlocks > totalWallBlocks) {
            throw new IllegalArgumentException("Shelter block counts are outside valid bounds.");
        }
        double roof = (double) solidRoofBlocks / totalRoofBlocks;
        double enclosure = (double) solidWallBlocks / totalWallBlocks;
        double quality = Math.max(0.0D, Math.min(100.0D, (roof * 70.0D) + (enclosure * 30.0D)));
        return new Assessment(quality, roof, enclosure, roofDirectlyAbovePlayer);
    }
}
