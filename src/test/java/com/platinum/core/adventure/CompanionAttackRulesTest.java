package com.platinum.core.adventure;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CompanionAttackRulesTest {
    @Test
    void allowsOnlyVisibleUnprotectedHostilesWithinRange() {
        assertTrue(CompanionAttackRules.mayCommandTarget(true, true, true, false, 12.0D));
        assertFalse(CompanionAttackRules.mayCommandTarget(false, true, true, false, 4.0D));
        assertFalse(CompanionAttackRules.mayCommandTarget(true, false, true, false, 4.0D));
        assertFalse(CompanionAttackRules.mayCommandTarget(true, true, false, false, 4.0D));
        assertFalse(CompanionAttackRules.mayCommandTarget(true, true, true, true, 4.0D));
    }

    @Test
    void rejectsOutOfRangeAndNonFiniteDistances() {
        assertFalse(CompanionAttackRules.mayCommandTarget(true, true, true, false, 16.01D));
        assertFalse(CompanionAttackRules.mayCommandTarget(true, true, true, false, Double.NaN));
        assertFalse(CompanionAttackRules.mayCommandTarget(true, true, true, false, Double.POSITIVE_INFINITY));
        assertFalse(CompanionAttackRules.mayCommandTarget(true, true, true, false, -1.0D));
    }
}
