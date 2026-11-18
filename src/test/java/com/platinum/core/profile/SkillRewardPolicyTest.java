package com.platinum.core.profile;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SkillRewardPolicyTest {
    @Test
    void ordinaryHostileKillRewardExcludesBossEncounterTargets() {
        assertTrue(SkillRewardPolicy.shouldAwardOrdinaryHostileKill(true, false));
        assertFalse(SkillRewardPolicy.shouldAwardOrdinaryHostileKill(true, true));
        assertFalse(SkillRewardPolicy.shouldAwardOrdinaryHostileKill(false, false));
    }

    @Test
    void fightingKillRewardsHaveAnIndependentConfiguredEligibilityGate() {
        assertTrue(SkillRewardPolicy.shouldAwardFightingKill(true, 3L, true, 0L, 10_000L, 3_000L));
        assertFalse(SkillRewardPolicy.shouldAwardFightingKill(true, 0L, true, 0L, 10_000L, 3_000L));
        assertFalse(SkillRewardPolicy.shouldAwardFightingKill(true, 3L, false, 0L, 10_000L, 3_000L));
        assertFalse(SkillRewardPolicy.shouldAwardFightingKill(false, 3L, true, 0L, 10_000L, 3_000L));
        assertFalse(SkillRewardPolicy.shouldAwardFightingKill(true, 3L, true, 9_000L, 10_000L, 3_000L));
    }

    @Test
    void defendedDamageRequiresAPlayerOrHostileCombatSource() {
        assertTrue(SkillRewardPolicy.shouldAwardDefendedDamage(true, true));
        assertFalse(SkillRewardPolicy.shouldAwardDefendedDamage(false, true));
        assertFalse(SkillRewardPolicy.shouldAwardDefendedDamage(true, false));
        assertFalse(SkillRewardPolicy.shouldAwardDefendedDamage(false, false));
    }

    @Test
    void matureCropsRemainEligibleWhenPlacedResourceProvenanceIsPresent() {
        assertTrue(SkillRewardPolicy.shouldAwardResourceBreak(false, false));
        assertFalse(SkillRewardPolicy.shouldAwardResourceBreak(true, false));
        assertTrue(SkillRewardPolicy.shouldAwardResourceBreak(true, true));
        assertTrue(SkillRewardPolicy.shouldAwardResourceBreak(false, true));
    }

    @Test
    void farmingCropClassifierRequiresSupportedTypeAndFullMaturity() {
        assertTrue(SkillRewardPolicy.isMatureFarmingCrop("WHEAT", 7, 7));
        assertTrue(SkillRewardPolicy.isMatureFarmingCrop("CARROTS", 7, 7));
        assertTrue(SkillRewardPolicy.isMatureFarmingCrop("POTATOES", 7, 7));
        assertTrue(SkillRewardPolicy.isMatureFarmingCrop("BEETROOTS", 3, 3));
        assertTrue(SkillRewardPolicy.isMatureFarmingCrop("NETHER_WART", 3, 3));
        assertTrue(SkillRewardPolicy.isMatureFarmingCrop("COCOA", 2, 2));
        assertTrue(SkillRewardPolicy.isMatureFarmingCrop("SWEET_BERRY_BUSH", 3, 3));
        assertFalse(SkillRewardPolicy.isMatureFarmingCrop("WHEAT", 6, 7));
        assertFalse(SkillRewardPolicy.isMatureFarmingCrop("SUGAR_CANE", 3, 3));
        assertFalse(SkillRewardPolicy.isMatureFarmingCrop(null, 3, 3));
        assertFalse(SkillRewardPolicy.isMatureFarmingCrop("WHEAT", -1, 3));
    }

    @Test
    void alchemyPotionEligibilityRejectsEmptyBasesAndUnrelatedItems() {
        assertTrue(SkillRewardPolicy.isEligibleAlchemyPotion("POTION", "SPEED", false));
        assertTrue(SkillRewardPolicy.isEligibleAlchemyPotion("SPLASH_POTION", "HEALING", false));
        assertTrue(SkillRewardPolicy.isEligibleAlchemyPotion("LINGERING_POTION", "POISON", false));
        assertTrue(SkillRewardPolicy.isEligibleAlchemyPotion("POTION", "WATER", true));
        assertFalse(SkillRewardPolicy.isEligibleAlchemyPotion("POTION", "WATER", false));
        assertFalse(SkillRewardPolicy.isEligibleAlchemyPotion("POTION", "AWKWARD", false));
        assertFalse(SkillRewardPolicy.isEligibleAlchemyPotion("POTION", null, false));
        assertFalse(SkillRewardPolicy.isEligibleAlchemyPotion("HONEY_BOTTLE", "HEALING", false));
        assertFalse(SkillRewardPolicy.isEligibleAlchemyPotion(null, "HEALING", true));
    }

    @Test
    void alchemyActionsRequireAnEligiblePositiveRewardAndElapsedCooldown() {
        assertTrue(SkillRewardPolicy.shouldAwardAlchemyAction(true, 5L, 0L, 10_000L, 30_000L));
        assertFalse(SkillRewardPolicy.shouldAwardAlchemyAction(false, 5L, 0L, 10_000L, 30_000L));
        assertFalse(SkillRewardPolicy.shouldAwardAlchemyAction(true, 0L, 0L, 10_000L, 30_000L));
        assertFalse(SkillRewardPolicy.shouldAwardAlchemyAction(true, 5L, 8_000L, 10_000L, 5_000L));
        assertTrue(SkillRewardPolicy.shouldAwardAlchemyAction(true, 5L, 5_000L, 10_000L, 5_000L));
        assertFalse(SkillRewardPolicy.shouldAwardAlchemyAction(true, 5L, 11_000L, 10_000L, 1_000L));
    }

    @Test
    void brewingPlayerAttributionExpiresAndRejectsClockRollback() {
        assertTrue(SkillRewardPolicy.isAttributionFresh(10_000L, 20_000L, 60_000L));
        assertTrue(SkillRewardPolicy.isAttributionFresh(10_000L, 70_000L, 60_000L));
        assertFalse(SkillRewardPolicy.isAttributionFresh(10_000L, 70_001L, 60_000L));
        assertFalse(SkillRewardPolicy.isAttributionFresh(20_000L, 10_000L, 60_000L));
        assertFalse(SkillRewardPolicy.isAttributionFresh(0L, 20_000L, 60_000L));
        assertFalse(SkillRewardPolicy.isAttributionFresh(10_000L, 20_000L, -1L));
    }

    @Test
    void persistedCooldownHandlesExactBoundaryAndClockRollback() {
        assertTrue(SkillRewardPolicy.cooldownElapsed(0L, 10_000L, 5_000L));
        assertFalse(SkillRewardPolicy.cooldownElapsed(10_000L, 14_999L, 5_000L));
        assertTrue(SkillRewardPolicy.cooldownElapsed(10_000L, 15_000L, 5_000L));
        assertFalse(SkillRewardPolicy.cooldownElapsed(10_000L, 9_000L, 1_000L));
        assertTrue(SkillRewardPolicy.cooldownElapsed(10_000L, 10_000L, 0L));
    }
}
