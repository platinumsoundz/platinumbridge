package com.platinum.core.survival;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class StaminaActionCostsTest {
    @Test
    void subtractsConfiguredActionCost() {
        assertEquals(92.5D, StaminaActionCosts.afterCost(100.0D, 7.5D));
    }

    @Test
    void actionCostCannotMakeStaminaNegative() {
        assertEquals(0.0D, StaminaActionCosts.afterCost(3.0D, 8.0D));
    }

    @Test
    void clampsStoredStaminaAndTreatsNegativeCostAsNoDrain() {
        assertEquals(100.0D, StaminaActionCosts.afterCost(140.0D, -5.0D));
        assertEquals(0.0D, StaminaActionCosts.afterCost(-10.0D, 0.0D));
    }

    @Test
    void eligibilityUsesTheBoundedStaminaRange() {
        assertTrue(StaminaActionCosts.hasEnough(100.0D, 100.0D));
        assertFalse(StaminaActionCosts.hasEnough(150.0D, 101.0D));
        assertFalse(StaminaActionCosts.hasEnough(-10.0D, 1.0D));
        assertFalse(StaminaActionCosts.hasEnough(Double.NaN, 1.0D));
        assertFalse(StaminaActionCosts.hasEnough(100.0D, Double.POSITIVE_INFINITY));
        assertFalse(StaminaActionCosts.hasEnough(100.0D, -1.0D));
    }

    @Test
    void rejectsNonFiniteValues() {
        assertThrows(IllegalArgumentException.class,
                () -> StaminaActionCosts.afterCost(Double.NaN, 1.0D));
        assertThrows(IllegalArgumentException.class,
                () -> StaminaActionCosts.afterCost(10.0D, Double.POSITIVE_INFINITY));
    }
    @Test
    void supportsBuildExpandedCapacityWithoutChangingLegacyDefaults() {
        assertEquals(145.0D, StaminaActionCosts.afterCost(150.0D, 5.0D, 200.0D));
        assertTrue(StaminaActionCosts.hasEnough(150.0D, 120.0D, 200.0D));
        assertFalse(StaminaActionCosts.hasEnough(150.0D, 160.0D, 200.0D));
    }

}
