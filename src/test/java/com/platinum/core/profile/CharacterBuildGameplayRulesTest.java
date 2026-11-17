package com.platinum.core.profile;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CharacterBuildGameplayRulesTest {
    @Test
    void miningSpeedIsNeutralForInvalidOrLowerValuesAndCappedAtTwentyFivePercent() {
        assertEquals(1.0D, CharacterBuildGameplayRules.miningSpeedMultiplier(Double.NaN));
        assertEquals(1.0D, CharacterBuildGameplayRules.miningSpeedMultiplier(0.5D));
        assertEquals(1.10D, CharacterBuildGameplayRules.miningSpeedMultiplier(1.10D));
        assertEquals(1.25D, CharacterBuildGameplayRules.miningSpeedMultiplier(8.0D));
    }

    @Test
    void gatheringYieldUsesWholeItemsAndFractionalChance() {
        assertEquals(10, CharacterBuildGameplayRules.increasedDropAmount(10, 1.20D, 0.99D, 64));
        assertEquals(11, CharacterBuildGameplayRules.increasedDropAmount(10, 1.20D, 0.10D, 64));
        assertEquals(12, CharacterBuildGameplayRules.increasedDropAmount(10, 1.20D, 0.00D, 64));
        assertEquals(10, CharacterBuildGameplayRules.increasedDropAmount(10, 1.0D, 0.00D, 64));
    }

    @Test
    void gatheringYieldNeverExceedsConfiguredOrStackBounds() {
        assertEquals(12, CharacterBuildGameplayRules.increasedDropAmount(10, 99.0D, 0.0D, 12));
        assertEquals(64, CharacterBuildGameplayRules.increasedDropAmount(64, 1.25D, 0.0D, 64));
        assertEquals(0, CharacterBuildGameplayRules.increasedDropAmount(0, 1.25D, 0.0D, 64));
        assertEquals(5, CharacterBuildGameplayRules.increasedDropAmount(5, Double.POSITIVE_INFINITY, 0.0D, 64));
    }
}
