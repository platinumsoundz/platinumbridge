package com.platinum.core.survival;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SupplyDropRulesTest {
    @Test
    void capsSupplyDropEntityCount() {
        assertEquals(0, SurvivalModule.boundedSupplyDropItemCount(-5));
        assertEquals(1, SurvivalModule.boundedSupplyDropItemCount(1));
        assertEquals(3, SurvivalModule.boundedSupplyDropItemCount(99));
    }

    @Test
    void expiryBoundaryIsInclusive() {
        assertFalse(SurvivalModule.isSupplyDropExpired(1_001L, 1_000L));
        assertTrue(SurvivalModule.isSupplyDropExpired(1_000L, 1_000L));
        assertTrue(SurvivalModule.isSupplyDropExpired(999L, 1_000L));
    }

    @Test
    void retriesUnavailableSpawnLocationsUntilAtLeastOneItemWasCreated() {
        assertFalse(SurvivalModule.shouldMarkSupplyDropAttempt(0));
        assertTrue(SurvivalModule.shouldMarkSupplyDropAttempt(1));
        assertTrue(SurvivalModule.shouldMarkSupplyDropAttempt(3));
    }


}
