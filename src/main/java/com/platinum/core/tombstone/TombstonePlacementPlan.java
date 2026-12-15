package com.platinum.core.tombstone;

import java.util.Objects;
import java.util.UUID;

/** Immutable, preflighted coordinates for a chest and its adjacent information sign. */
public final class TombstonePlacementPlan {
    private final UUID worldId;
    private final String worldKey;
    private final int chestX, chestY, chestZ;
    private final int signX, signY, signZ;

    public TombstonePlacementPlan(UUID worldId, String worldKey,
                                  int chestX, int chestY, int chestZ,
                                  int signX, int signY, int signZ) {
        this.worldId = Objects.requireNonNull(worldId, "worldId");
        if (worldKey == null || worldKey.isBlank() || worldKey.length() > 128) {
            throw new IllegalArgumentException("Invalid world key.");
        }
        if (chestX == signX && chestY == signY && chestZ == signZ) {
            throw new IllegalArgumentException("Chest and sign positions must differ.");
        }
        this.worldKey = worldKey;
        this.chestX = chestX; this.chestY = chestY; this.chestZ = chestZ;
        this.signX = signX; this.signY = signY; this.signZ = signZ;
    }

    public UUID worldId() { return worldId; }
    public String worldKey() { return worldKey; }
    public int chestX() { return chestX; }
    public int chestY() { return chestY; }
    public int chestZ() { return chestZ; }
    public int signX() { return signX; }
    public int signY() { return signY; }
    public int signZ() { return signZ; }
}
