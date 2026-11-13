package com.platinum.core.population;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PopulationRuntimeLimitsTest {
    @Test
    void defaultLimitsAreWithinSafeBounds() {
        assertEquals(250, PopulationRuntimeLimits.DEFAULT.maximumNpcsPerWorld());
        assertEquals(4, PopulationRuntimeLimits.DEFAULT.maximumNpcsPerChunk());
        assertEquals(20, PopulationRuntimeLimits.DEFAULT.maximumUpdatesPerTick());
        assertEquals(60L, PopulationRuntimeLimits.DEFAULT.respawnDelaySeconds());
    }

    @Test
    void rejectsUnsafeDirectLimitConstruction() {
        assertThrows(IllegalArgumentException.class, () -> new PopulationRuntimeLimits(
                10_000, 4, 20, 8, 60L, 100, 0.15D));
        assertThrows(IllegalArgumentException.class, () -> new PopulationRuntimeLimits(
                250, 4, 20, 9, 60L, 100, 0.15D));
        assertThrows(IllegalArgumentException.class, () -> new PopulationRuntimeLimits(
                250, 4, 20, 8, 60L, 100, Double.NaN));
    }
}
