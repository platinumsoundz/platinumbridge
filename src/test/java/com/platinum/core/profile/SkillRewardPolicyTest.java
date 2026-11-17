package com.platinum.core.profile;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SkillRewardPolicyTest {
    @Test
    void persistedCooldownHandlesExactBoundaryAndClockRollback() {
        assertTrue(SkillRewardPolicy.cooldownElapsed(0L, 10_000L, 5_000L));
        assertFalse(SkillRewardPolicy.cooldownElapsed(10_000L, 14_999L, 5_000L));
        assertTrue(SkillRewardPolicy.cooldownElapsed(10_000L, 15_000L, 5_000L));
        assertFalse(SkillRewardPolicy.cooldownElapsed(10_000L, 9_000L, 1_000L));
        assertTrue(SkillRewardPolicy.cooldownElapsed(10_000L, 10_000L, 0L));
    }
}
