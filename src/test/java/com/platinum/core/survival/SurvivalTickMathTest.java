package com.platinum.core.survival;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SurvivalTickMathTest {
    @Test
    void scalesPerMinuteRatesForDifferentTickIntervals() {
        assertEquals(0.8D, SurvivalTickMath.scalePerMinute(4.8D, 10.0D), 0.000001D);
        assertEquals(4.8D, SurvivalTickMath.scalePerMinute(4.8D, 60.0D), 0.000001D);
        assertEquals(9.6D, SurvivalTickMath.scalePerMinute(4.8D, 120.0D), 0.000001D);
    }

    @Test
    void temperatureMovesTowardTargetWithoutOvershooting() {
        assertEquals(37.25D, SurvivalTickMath.moveTowards(37.0D, 39.0D, 0.25D), 0.000001D);
        assertEquals(34.0D, SurvivalTickMath.moveTowards(35.0D, 34.0D, 2.0D), 0.000001D);
        assertEquals(37.0D, SurvivalTickMath.moveTowards(37.0D, 37.0D, 1.0D), 0.000001D);
    }

    @Test
    void recoveryIsElapsedTimeBasedAndNeverNegative() {
        assertEquals(9.5D, SurvivalTickMath.recover(10.0D, 3.0D, 10.0D), 0.000001D);
        assertEquals(0.0D, SurvivalTickMath.recover(0.1D, 3.0D, 60.0D), 0.000001D);
    }

    @Test
    void staminaDrainAndRecoveryUseElapsedSecondsAndRemainBounded() {
        assertEquals(95.0D, SurvivalTickMath.staminaAfter(100.0D, true, 1.0D, 2.0D, 5.0D));
        assertEquals(60.0D, SurvivalTickMath.staminaAfter(50.0D, false, 1.0D, 2.0D, 5.0D));
        assertEquals(0.0D, SurvivalTickMath.staminaAfter(2.0D, true, 5.0D, 2.0D, 1.0D));
        assertEquals(100.0D, SurvivalTickMath.staminaAfter(99.0D, false, 1.0D, 5.0D, 5.0D));
    }

    @Test
    void timerCrossingDetectsIntervalsWithoutExactModulo() {
        assertFalse(SurvivalTickMath.crossedInterval(4.0D, 4.9D, 5.0D));
        assertTrue(SurvivalTickMath.crossedInterval(4.9D, 5.1D, 5.0D));
        assertTrue(SurvivalTickMath.crossedInterval(0.0D, 12.0D, 5.0D));
    }

    @Test
    void chanceIsClampedAndNonFiniteValuesAreSafe() {
        assertEquals(0.0D, SurvivalTickMath.chance(-1.0D));
        assertEquals(1.0D, SurvivalTickMath.chance(2.0D));
        assertEquals(0.25D, SurvivalTickMath.chance(0.25D));
        assertEquals(0.0D, SurvivalTickMath.chance(Double.NaN));
    }

    @Test
    void rejectsInvalidRatesAndTimerOrder() {
        assertThrows(IllegalArgumentException.class,
                () -> SurvivalTickMath.scalePerMinute(-1.0D, 10.0D));
        assertThrows(IllegalArgumentException.class,
                () -> SurvivalTickMath.moveTowards(1.0D, 2.0D, Double.NaN));
        assertThrows(IllegalArgumentException.class,
                () -> SurvivalTickMath.crossedInterval(3.0D, 2.0D, 1.0D));
    }
    @Test
    void staminaTickHonoursExpandedCharacterCapacity() {
        assertEquals(160.0D, SurvivalTickMath.staminaAfter(
                150.0D, false, 1.0D, 2.0D, 5.0D, 200.0D));
        assertEquals(0.0D, SurvivalTickMath.staminaAfter(
                3.0D, true, 5.0D, 2.0D, 1.0D, 200.0D));
        assertEquals(200.0D, SurvivalTickMath.staminaAfter(
                199.0D, false, 1.0D, 5.0D, 5.0D, 200.0D));
    }

}
