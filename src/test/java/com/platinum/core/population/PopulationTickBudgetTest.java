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

}
