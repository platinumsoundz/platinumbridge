package com.platinum.core.mob;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MobSpawnBudgetTest {
    @Test void allowsUntilNaturalPressureCap() {
        assertTrue(MobSpawnBudget.allowsNaturalSpawn(9, 10));
        assertFalse(MobSpawnBudget.allowsNaturalSpawn(10, 10));
        assertFalse(MobSpawnBudget.allowsNaturalSpawn(500, 10));
    }

    @Test void clampsWaveToRequestWaveAndGlobalBudgets() {
        assertEquals(4, MobSpawnBudget.allowedWaveSize(10, 6, 10, 4));
        assertEquals(2, MobSpawnBudget.allowedWaveSize(10, 8, 10, 4));
        assertEquals(0, MobSpawnBudget.allowedWaveSize(10, 10, 10, 4));
        assertEquals(0, MobSpawnBudget.allowedWaveSize(-1, 0, 10, 4));
    }
}
