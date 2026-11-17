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
    void healthBonusIsBoundedAndNeverForcesHealing() {
        assertEquals(0.0D, CharacterBuildGameplayRules.maximumHealthBonus(20.0D));
        assertEquals(5.0D, CharacterBuildGameplayRules.maximumHealthBonus(25.0D));
        assertEquals(20.0D, CharacterBuildGameplayRules.maximumHealthBonus(100.0D));
        assertEquals(0.0D, CharacterBuildGameplayRules.maximumHealthBonus(Double.NaN));
        assertEquals(14.0D, CharacterBuildGameplayRules.currentHealthAfterMaximumChange(18.0D, 14.0D));
        assertEquals(18.0D, CharacterBuildGameplayRules.currentHealthAfterMaximumChange(18.0D, 24.0D));
    }

    @Test
    void gatheringYieldRejectsPlacedResourcesSilkTouchAndLockedOre() {
        assertTrue(CharacterBuildGameplayRules.shouldApplyGatheringYield(true, false, false, false));
        assertTrue(CharacterBuildGameplayRules.shouldApplyGatheringYield(true, false, true, true));
        assertFalse(CharacterBuildGameplayRules.shouldApplyGatheringYield(false, false, false, true));
        assertFalse(CharacterBuildGameplayRules.shouldApplyGatheringYield(true, true, true, true));
        assertFalse(CharacterBuildGameplayRules.shouldApplyGatheringYield(true, false, true, false));
    }

    @Test
    void deepSurveyOnlyAddsBoundedYieldToNaturalOre() {
        assertEquals(1.0D, CharacterBuildGameplayRules.gatheringYieldMultiplier(1.0D, true, false));
        assertEquals(1.05D, CharacterBuildGameplayRules.gatheringYieldMultiplier(1.0D, true, true));
        assertEquals(1.10D, CharacterBuildGameplayRules.gatheringYieldMultiplier(1.10D, false, true));
        assertEquals(1.25D, CharacterBuildGameplayRules.gatheringYieldMultiplier(1.24D, true, true));
    }

    @Test
    void gatheringYieldUsesWholeItemsAndFractionalChance() {
        assertEquals(11, CharacterBuildGameplayRules.increasedDropAmount(10, 1.15D, 0.99D, 64));
        assertEquals(12, CharacterBuildGameplayRules.increasedDropAmount(10, 1.15D, 0.10D, 64));
        assertEquals(12, CharacterBuildGameplayRules.increasedDropAmount(10, 1.15D, 0.00D, 64));
        assertEquals(10, CharacterBuildGameplayRules.increasedDropAmount(10, 1.0D, 0.00D, 64));
    }

    @Test
    void gatheringYieldNeverExceedsConfiguredOrStackBounds() {
        assertEquals(12, CharacterBuildGameplayRules.increasedDropAmount(10, 99.0D, 0.0D, 12));
        assertEquals(64, CharacterBuildGameplayRules.increasedDropAmount(64, 1.25D, 0.0D, 64));
        assertEquals(0, CharacterBuildGameplayRules.increasedDropAmount(0, 1.25D, 0.0D, 64));
        assertEquals(5, CharacterBuildGameplayRules.increasedDropAmount(5, Double.POSITIVE_INFINITY, 0.0D, 64));
        assertEquals(5, CharacterBuildGameplayRules.increasedDropAmount(5, 1.25D, Double.NaN, 64));
        assertEquals(0, CharacterBuildGameplayRules.increasedDropAmount(5, 1.25D, 0.0D, 0));
    }
}
