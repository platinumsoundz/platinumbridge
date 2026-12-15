package com.platinum.core.combat;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BossPhaseRulesTest {
    @Test
    void phaseThresholdsAreMonotonic() {
        assertEquals(1, BossPhaseRules.phaseForHealth(80, 100));
        assertEquals(2, BossPhaseRules.phaseForHealth(75, 100));
        assertEquals(3, BossPhaseRules.phaseForHealth(50, 100));
        assertEquals(4, BossPhaseRules.phaseForHealth(25, 100));
        assertEquals(4, BossPhaseRules.phaseForHealth(0, 100));
    }

    @Test
    void invalidHealthValuesUseSafeOpeningPhase() {
        assertEquals(1, BossPhaseRules.phaseForHealth(Double.NaN, 100));
        assertEquals(1, BossPhaseRules.phaseForHealth(10, 0));
    }

    @Test
    void contributionRewardsCannotExceedEncounterBudget() {
        long total = 0;
        for (int i = 0; i < 10; i++) {
            total += BossPhaseRules.contributionExperience(10, 100);
        }
        assertEquals(50L, total);
        assertEquals(0L, BossPhaseRules.contributionExperience(0, 100));
    }
}
