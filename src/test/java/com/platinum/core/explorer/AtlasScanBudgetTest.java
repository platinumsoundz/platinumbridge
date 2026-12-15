package com.platinum.core.explorer;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AtlasScanBudgetTest {
    @Test
    void defaultsAreBoundedAndNeverForceLoadChunks() {
        AtlasScanBudget budget = AtlasScanBudget.conservativeDefaults();
        assertEquals(32, budget.maximumChunksPerRun());
        assertEquals(2, budget.maximumChunksPerTick());
        assertEquals(0, budget.maximumForceLoads());
    }

    @Test
    void stopsAtAnyConfiguredLimit() {
        AtlasScanBudget budget = new AtlasScanBudget(8, 2, 100, 0);
        assertTrue(budget.mayProcess(0, 0, 0));
        assertFalse(budget.mayProcess(8, 0, 0));
        assertFalse(budget.mayProcess(0, 2, 0));
        assertFalse(budget.mayProcess(0, 0, 100));
    }

    @Test
    void rejectsUnsafeOrInconsistentBudgets() {
        assertThrows(IllegalArgumentException.class, () -> new AtlasScanBudget(0, 1, 10, 0));
        assertThrows(IllegalArgumentException.class, () -> new AtlasScanBudget(2, 3, 10, 0));
        assertThrows(IllegalArgumentException.class, () -> new AtlasScanBudget(2, 1, 10, 1));
    }
}
