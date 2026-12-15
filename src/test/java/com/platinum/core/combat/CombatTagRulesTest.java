package com.platinum.core.combat;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CombatTagRulesTest {
    @Test void calculatesExpiryWithoutOverflow() {
        assertEquals(15_000L, CombatTagRules.expiry(5_000L, 10_000L));
        assertEquals(Long.MAX_VALUE, CombatTagRules.expiry(Long.MAX_VALUE - 5, 10_000));
    }

    @Test void clampsRestoredExpiryToConfiguredDuration() {
        assertEquals(15_000L, CombatTagRules.restoredExpiry(Long.MAX_VALUE, 5_000L, 10_000L));
        assertEquals(0L, CombatTagRules.restoredExpiry(4_999L, 5_000L, 10_000L));
    }

    @Test void clampsInvalidDuration() {
        assertEquals(6_000L, CombatTagRules.expiry(5_000L, 0L));
        assertEquals(605_000L, CombatTagRules.expiry(5_000L, Long.MAX_VALUE));
    }
}
