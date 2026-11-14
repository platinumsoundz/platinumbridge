package com.platinum.core.population;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PopulationTickBudgetTest {
    @Test
    void limitsOperationsPerTickAndRefillsOnlyOnNewTick() {
        PopulationTickBudget budget = new PopulationTickBudget(2);

        assertTrue(budget.tryAcquire(100L));
        assertTrue(budget.tryAcquire(100L));
        assertFalse(budget.tryAcquire(100L));
        assertEquals(0, budget.remaining(100L));
        assertTrue(budget.tryAcquire(101L));
        assertEquals(1, budget.remaining(101L));
    }

    @Test
    void refusesInvalidBudgetsAndBackwardsTicks() {
        assertThrows(IllegalArgumentException.class, () -> new PopulationTickBudget(0));
        PopulationTickBudget budget = new PopulationTickBudget(2);
        budget.beginTick(10L);
        assertThrows(IllegalArgumentException.class, () -> budget.beginTick(9L));
    }

    @Test
    void diagnosticsReadDoesNotRefillOrAdvanceBudget() {
        PopulationTickBudget budget = new PopulationTickBudget(3);
        assertTrue(budget.tryAcquire(10L));
        assertEquals(2, budget.remaining(10L));
        assertEquals(3, budget.remaining(11L));
        assertEquals(2, budget.remaining(10L));
    }


    @Test
    void adaptiveBudgetCanReduceAndRestoreAllowanceWithoutRefillingUsedOperations() {
        PopulationTickBudget budget = new PopulationTickBudget(20);
        assertTrue(budget.tryAcquire(50L));
        budget.setMaximumOperations(10);
        assertEquals(10, budget.maximumOperations());
        assertEquals(10, budget.remaining(51L));
        assertEquals(10, budget.remaining(50L));
        budget.setMaximumOperations(20);
        assertEquals(20, budget.maximumOperations());
        assertEquals(20, budget.remaining(51L));
    }

    @Test
    void adaptiveBudgetRejectsUnsafeValues() {
        PopulationTickBudget budget = new PopulationTickBudget(20);
        assertThrows(IllegalArgumentException.class, () -> budget.setMaximumOperations(0));
        assertThrows(IllegalArgumentException.class, () -> budget.setMaximumOperations(1_001));
    }
}
