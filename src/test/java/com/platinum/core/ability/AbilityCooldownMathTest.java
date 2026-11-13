package com.platinum.core.ability;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AbilityCooldownMathTest {
    @Test
    void convertsCooldownToDeadlineWithoutOverflow() {
        assertEquals(3_000_000_000L, AbilityCooldownMath.deadlineAfter(1_000_000_000L, 2_000L));
        assertEquals(Long.MAX_VALUE,
                AbilityCooldownMath.deadlineAfter(Long.MAX_VALUE - 5L, 1L));
    }

    @Test
    void remainingTimeIsNonNegativeAndOverflowSafe() {
        assertEquals(2_000L, AbilityCooldownMath.remainingMillis(1_000_000L, 2_001_000_000L));
        assertEquals(0L, AbilityCooldownMath.remainingMillis(5L, 5L));
        assertEquals(0L, AbilityCooldownMath.remainingMillis(6L, 5L));
        assertEquals(Long.MAX_VALUE / 1_000_000L,
                AbilityCooldownMath.remainingMillis(Long.MIN_VALUE, Long.MAX_VALUE));
    }

    @Test
    void rejectsNegativeAndUnrepresentableCooldowns() {
        assertThrows(IllegalArgumentException.class,
                () -> AbilityCooldownMath.deadlineAfter(0L, -1L));
        assertThrows(IllegalArgumentException.class,
                () -> AbilityCooldownMath.deadlineAfter(0L, AbilityCooldownMath.MAX_COOLDOWN_MILLIS + 1L));
        assertThrows(IllegalArgumentException.class,
                () -> new AbilityDefinition("ability.test", AbilityCooldownMath.MAX_COOLDOWN_MILLIS + 1L,
                        null, player -> true, player -> { }));
    }
}
