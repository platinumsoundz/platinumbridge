package com.platinum.core.population;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PopulationRespawnTickResultTest {
    @Test
    void recordsNonNegativeRespawnOutcomes() {
        PopulationRespawnTickResult result =
                new PopulationRespawnTickResult(5, 1, 2, 1, 1, true);

        assertEquals(5, result.inspected());
        assertEquals(1, result.spawned());
        assertEquals(2, result.reconciled());
        assertTrue(result.budgetStopped());
    }

    @Test
    void rejectsNegativeCounters() {
        assertThrows(IllegalArgumentException.class, () ->
                new PopulationRespawnTickResult(1, -1, 0, 0, 0, false));
    }
}
