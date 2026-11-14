package com.platinum.core.property;

import java.util.UUID;

/** Pure movement policy for uninterrupted chunk-bound siege objectives. */
public final class SiegePresenceRules {
    private SiegePresenceRules() { }

    public static boolean hasLeftChunk(UUID originWorld, int originChunkX, int originChunkZ,
                                       UUID currentWorld, int currentBlockX, int currentBlockZ) {
        if (originWorld == null || currentWorld == null) return true;
        return !originWorld.equals(currentWorld)
                || originChunkX != (currentBlockX >> 4)
                || originChunkZ != (currentBlockZ >> 4);
    }
}
