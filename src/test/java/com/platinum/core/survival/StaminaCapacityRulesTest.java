package com.platinum.core.survival;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class StaminaCapacityRulesTest {
    @Test
    void derivedCapacityIsBoundedToOneHundredThroughTwoHundred() {
        assertEquals(100.0D, StaminaCapacityRules.capacity(20.0D));
        assertEquals(150.0D, StaminaCapacityRules.capacity(150.0D));
        assertEquals(200.0D, StaminaCapacityRules.capacity(900.0D));
        assertEquals(100.0D, StaminaCapacityRules.capacity(Double.NaN));
    }

    @Test
    void capacityChangesPreserveCurrentStaminaPercentage() {
        assertEquals(150.0D, StaminaCapacityRules.reconcile(75.0D, 100.0D, 200.0D));
        assertEquals(50.0D, StaminaCapacityRules.reconcile(100.0D, 200.0D, 100.0D));
    }

    @Test
    void staminaDisplayRemainsAZeroToOneHundredPercentage() {
        assertEquals(50, StaminaCapacityRules.percent(100.0D, 200.0D));
        assertEquals(100, StaminaCapacityRules.percent(300.0D, 150.0D));
        assertEquals(0, StaminaCapacityRules.percent(Double.NaN, 150.0D));
    }
}
