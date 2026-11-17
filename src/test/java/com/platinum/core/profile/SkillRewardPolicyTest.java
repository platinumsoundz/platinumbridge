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
    void persistedCooldownHandlesExactBoundaryAndClockRollback() {
        assertTrue(SkillRewardPolicy.cooldownElapsed(0L, 10_000L, 5_000L));
        assertFalse(SkillRewardPolicy.cooldownElapsed(10_000L, 14_999L, 5_000L));
        assertTrue(SkillRewardPolicy.cooldownElapsed(10_000L, 15_000L, 5_000L));
        assertFalse(SkillRewardPolicy.cooldownElapsed(10_000L, 9_000L, 1_000L));
        assertTrue(SkillRewardPolicy.cooldownElapsed(10_000L, 10_000L, 0L));
    }
}
