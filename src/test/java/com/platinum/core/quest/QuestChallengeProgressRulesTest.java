package com.platinum.core.quest;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class QuestChallengeProgressRulesTest {
    @Test
    void advancesEveryMatchingChallengeExceptTheAtomicallyCommittedOne() {
        assertTrue(QuestChallengeProgressRules.shouldAdvance(
                "custom_event", "event_participant", "event_participant", "weekly_event"));
        assertTrue(QuestChallengeProgressRules.shouldAdvance(
                "custom_landmark", "discover_landmark", "discover_landmark", "weekly_landmarks"));
        assertFalse(QuestChallengeProgressRules.shouldAdvance(
                "weekly_event", "event_participant", "event_participant", "weekly_event"));
    }

    @Test
    void rejectsDifferentObjectivesAndInvalidIds() {
        assertFalse(QuestChallengeProgressRules.shouldAdvance(
                "custom_event", "event_participant", "discover_landmark", "weekly_event"));
        assertFalse(QuestChallengeProgressRules.shouldAdvance(
                null, "event_participant", "event_participant", "weekly_event"));
        assertFalse(QuestChallengeProgressRules.shouldAdvance(
                " ", "event_participant", "event_participant", "weekly_event"));
    }
}
