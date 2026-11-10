package com.platinum.core.combat;

/** Immutable, axis-aligned world-space combat-protection volume. */
public record CombatSafeZone(String world, double minX, double minY, double minZ,
                             double maxX, double maxY, double maxZ) {
    public CombatSafeZone {
        if (world == null || world.isBlank()) throw new IllegalArgumentException("Safe-zone world is required.");
        if (!Double.isFinite(minX) || !Double.isFinite(minY) || !Double.isFinite(minZ)
                || !Double.isFinite(maxX) || !Double.isFinite(maxY) || !Double.isFinite(maxZ)
                || minX > maxX || minY > maxY || minZ > maxZ) {
            throw new IllegalArgumentException("Safe-zone bounds must be finite and ordered.");
        }
    }

    public boolean contains(String worldName, double x, double y, double z) {
        return world.equals(worldName) && x >= minX && x <= maxX
                && y >= minY && y <= maxY && z >= minZ && z <= maxZ;
    }
}
