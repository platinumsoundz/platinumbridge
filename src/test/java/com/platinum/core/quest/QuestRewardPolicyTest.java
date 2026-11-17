package com.platinum.core.quest;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class QuestRewardPolicyTest {
    @Test
    void hostileObjectiveRequiresNaturalNonSpawnerMonsterAndPlayerKiller() {
        assertTrue(QuestRewardPolicy.shouldAdvanceMonsterObjective(true, true, false));
        assertFalse(QuestRewardPolicy.shouldAdvanceMonsterObjective(false, true, false));
        assertFalse(QuestRewardPolicy.shouldAdvanceMonsterObjective(true, false, false));
        assertFalse(QuestRewardPolicy.shouldAdvanceMonsterObjective(true, true, true));
    }

    @Test
    void gatheringAndMiningObjectivesRejectMarkedPlacedOrFormedBlocks() {
        assertTrue(QuestRewardPolicy.shouldAdvanceBlockObjective(false));
        assertFalse(QuestRewardPolicy.shouldAdvanceBlockObjective(true));
    }
}
