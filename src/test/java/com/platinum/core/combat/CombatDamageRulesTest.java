package com.platinum.core.combat;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CombatDamageRulesTest {
    @Test void capsLargeDamage() {
        assertEquals(CombatDamageRules.MAXIMUM_DAMAGE, CombatDamageRules.normalize(9_000_000, 2));
    }

    @Test void rejectsNonFiniteAndNegativeResultsUsingPreviousValue() {
        assertEquals(12.0D, CombatDamageRules.normalize(Double.NaN, 12.0D));
        assertEquals(12.0D, CombatDamageRules.normalize(Double.POSITIVE_INFINITY, 12.0D));
        assertEquals(12.0D, CombatDamageRules.normalize(-1.0D, 12.0D));
    }

    @Test void rejectsInvalidFallbackSafely() {
        assertEquals(0.0D, CombatDamageRules.normalize(Double.NaN, Double.NaN));
        assertEquals(0.0D, CombatDamageRules.normalize(-1.0D, -2.0D));
    }
}
