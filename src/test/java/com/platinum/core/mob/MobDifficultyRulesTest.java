package com.platinum.core.mob;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MobDifficultyRulesTest {
    @Test
    void composesRankLevelAndPresetMultipliersDeterministically() {
        MobDifficultyRules.Multipliers result = MobDifficultyRules.compose(
                "elite", 11, "challenging", 1.7D, 1.3D, 0.01D, 1.25D);
        assertEquals(1.7D * 1.10D * 1.10D, result.health(), 0.000001D);
        assertEquals(1.3D * 1.10D * 1.10D, result.damage(), 0.000001D);
    }

    @Test
    void levelAndFinalMultipliersAreCapped() {
        MobDifficultyRules.Multipliers result = MobDifficultyRules.compose(
                "boss", 100, "brutal", 4.0D, 3.0D, 0.05D, 1.1D);
        assertEquals(5.28D, result.health(), 0.000001D);
        assertEquals(3.96D, result.damage(), 0.000001D);
    }

    @Test
    void unknownRankAndPresetFallBackToNeutral() {
        MobDifficultyRules.Multipliers result = MobDifficultyRules.compose(
                "unrecognised", 1, "unknown", 1.0D, 1.0D, 0.01D, 1.25D);
        assertEquals(1.0D, result.health(), 0.000001D);
        assertEquals(1.0D, result.damage(), 0.000001D);
        assertEquals(1.0D, MobDifficultyRules.presetMultiplier(null), 0.000001D);
    }

    @Test
    void invalidNumbersUseSafeDefaultsAndNeverReturnUnboundedValues() {
        MobDifficultyRules.Multipliers result = MobDifficultyRules.compose(
                "elite", Integer.MAX_VALUE, "brutal", Double.NaN, Double.POSITIVE_INFINITY,
                Double.NaN, Double.NaN);
        assertEquals(1.2D, result.health(), 0.000001D);
        assertEquals(1.2D, result.damage(), 0.000001D);
        assertTrue(Double.isFinite(result.health()));
        assertTrue(Double.isFinite(result.damage()));
    }

    @Test
    void levelOneStandardDoesNotChangeConfiguredRankMultipliers() {
        MobDifficultyRules.Multipliers result = MobDifficultyRules.compose(
                "veteran", 1, "standard", 1.35D, 1.15D, 0.01D, 1.25D);
        assertEquals(1.35D, result.health(), 0.000001D);
        assertEquals(1.15D, result.damage(), 0.000001D);
    }
}
