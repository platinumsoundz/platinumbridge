package com.platinum.core.property;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class SiegePresenceRulesTest {
    private static final UUID WORLD = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID OTHER_WORLD = UUID.fromString("00000000-0000-0000-0000-000000000002");

    @Test void movementInsideTheSameChunkKeepsTheSiegeActive() {
        assertFalse(SiegePresenceRules.hasLeftChunk(WORLD, 2, -3, WORLD, 47, -33));
    }

    @Test void crossingEitherChunkBoundaryInterruptsTheSiege() {
        assertTrue(SiegePresenceRules.hasLeftChunk(WORLD, 2, -3, WORLD, 48, -33));
        assertTrue(SiegePresenceRules.hasLeftChunk(WORLD, 2, -3, WORLD, 47, -32));
    }

    @Test void changingWorldOrMissingWorldInterruptsTheSiege() {
        assertTrue(SiegePresenceRules.hasLeftChunk(WORLD, 2, -3, OTHER_WORLD, 47, -33));
        assertTrue(SiegePresenceRules.hasLeftChunk(null, 2, -3, WORLD, 47, -33));
        assertTrue(SiegePresenceRules.hasLeftChunk(WORLD, 2, -3, null, 47, -33));
    }
}
