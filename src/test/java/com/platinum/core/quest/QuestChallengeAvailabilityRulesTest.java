package com.platinum.core.quest;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class QuestChallengeAvailabilityRulesTest {
    @Test
    void optionalChallengesRequireTheirParentFeatureAndConfiguredContent() {
        assertFalse(QuestChallengeAvailabilityRules.isAvailable(
                "complete_dungeon", false, false, false, false, false, false));
        assertTrue(QuestChallengeAvailabilityRules.isAvailable(
                "complete_dungeon", true, false, false, false, false, false));
        assertFalse(QuestChallengeAvailabilityRules.isAvailable(
                "complete_parkour", true, true, false, false, false, false));
        assertTrue(QuestChallengeAvailabilityRules.isAvailable(
                "complete_parkour", true, true, true, false, false, false));
        assertFalse(QuestChallengeAvailabilityRules.isAvailable(
                "complete_puzzle", true, false, false, true, false, false));
        assertTrue(QuestChallengeAvailabilityRules.isAvailable(
                "complete_puzzle", true, false, false, true, true, false));
    }

    @Test
    void racingChallengeIsHiddenUntilCheckpointRacingIsEnabled() {
        assertFalse(QuestChallengeAvailabilityRules.isAvailable(
                "complete_race", false, false, false, false, false, false));
        assertTrue(QuestChallengeAvailabilityRules.isAvailable(
                " COMPLETE_RACE ", false, false, false, false, false, true));
    }

    @Test
    void ordinaryGameplayChallengesRemainAvailableAndInvalidObjectivesFailClosed() {
        assertTrue(QuestChallengeAvailabilityRules.isAvailable(
                "monster_hunter", false, false, false, false, false, false));
        assertFalse(QuestChallengeAvailabilityRules.isAvailable(
                "unimplemented_objective", false, false, false, false, false, false));
        assertFalse(QuestChallengeAvailabilityRules.isAvailable(
                null, true, true, true, true, true, true));
        assertFalse(QuestChallengeAvailabilityRules.isAvailable(
                " ", true, true, true, true, true, true));
    }
}
