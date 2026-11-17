package com.platinum.core.profession;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ProfessionRewardPolicyTest {
    @Test
    void hostileProfessionRewardRequiresPlayerKillAndRejectsSpawnerMobs() {
        assertTrue(ProfessionRewardPolicy.shouldAwardHostileKill(true, true, false));
        assertFalse(ProfessionRewardPolicy.shouldAwardHostileKill(false, true, false));
        assertFalse(ProfessionRewardPolicy.shouldAwardHostileKill(true, false, false));
        assertFalse(ProfessionRewardPolicy.shouldAwardHostileKill(true, true, true));
    }

    @Test
    void alchemyPotionRewardsRequireAnActualPotionEffect() {
        assertTrue(ProfessionRewardPolicy.shouldAwardAlchemyPotion(true, true, true, false));
        assertTrue(ProfessionRewardPolicy.shouldAwardAlchemyPotion(true, true, false, true));
        assertFalse(ProfessionRewardPolicy.shouldAwardAlchemyPotion(true, true, false, false));
        assertFalse(ProfessionRewardPolicy.shouldAwardAlchemyPotion(true, false, true, false));
        assertFalse(ProfessionRewardPolicy.shouldAwardAlchemyPotion(false, true, true, false));
    }

    @Test
    void cooldownPolicySurvivesClockRollbackAndUsesExactBoundary() {
        assertTrue(ProfessionRewardPolicy.cooldownElapsed(0L, 10_000L, 5_000L));
        assertFalse(ProfessionRewardPolicy.cooldownElapsed(10_000L, 14_999L, 5_000L));
        assertTrue(ProfessionRewardPolicy.cooldownElapsed(10_000L, 15_000L, 5_000L));
        assertFalse(ProfessionRewardPolicy.cooldownElapsed(10_000L, 9_000L, 1_000L));
        assertTrue(ProfessionRewardPolicy.cooldownElapsed(10_000L, 10_000L, 0L));
    }

    @Test
    void placedOrOtherwiseMarkedResourcesStayExcludedExceptMatureCropHarvests() {
        assertTrue(ProfessionRewardPolicy.shouldAwardBlockBreak(false));
        assertFalse(ProfessionRewardPolicy.shouldAwardBlockBreak(true));
        assertTrue(ProfessionRewardPolicy.shouldAwardBlockBreak(true, true),
                "A mature planted crop is a legitimate farming harvest.");
        assertFalse(ProfessionRewardPolicy.shouldAwardBlockBreak(true, false),
                "An immature planted crop must not grant XP.");
        assertTrue(ProfessionRewardPolicy.shouldAwardBlockBreak(false, false),
                "Unmarked natural resources retain their existing eligibility.");
    }
}
