package com.platinum.core.quest;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class QuestObjectiveRulesTest {
    @Test void objectiveIdsAreNormalizedAndAllowlisted() {
        assertTrue(QuestObjectiveRules.isSupported("  MINE_ORE "));
        assertTrue(QuestObjectiveRules.isSupported("complete_dungeon"));
        assertTrue(QuestObjectiveRules.isSupported("boss_hunter"));
        assertTrue(QuestObjectiveRules.isSupported("deliver_item"));
        assertTrue(QuestObjectiveRules.isSupported("interact_npc"));
        assertTrue(QuestObjectiveRules.isSupported("survive_night"));
        assertTrue(QuestObjectiveRules.isSupported("archaeology"));
        assertTrue(QuestObjectiveRules.isSupported("discover_structure"));
        assertTrue(QuestObjectiveRules.isSupported("discover_landmark"));
        assertTrue(QuestObjectiveRules.isSupported("archery_hit"));
        assertTrue(QuestObjectiveRules.isSupported("target_hit"));
        assertTrue(QuestObjectiveRules.isSupported("complete_parkour"));
        assertTrue(QuestObjectiveRules.isSupported("complete_puzzle"));
        assertTrue(QuestObjectiveRules.isSupported("complete_race"));
        assertFalse(QuestObjectiveRules.isSupported("give_admin"));
        assertFalse(QuestObjectiveRules.isSupported(null));
    }

    @Test void structureDiscoveryMapsToTheBuriedTreasureQuest() {
        assertEquals("treasure_hunter", QuestObjectiveRules.questIdForObjective("discover_structure"));
        assertEquals("treasure_hunter", QuestObjectiveRules.questIdForObjective(" DISCOVER_STRUCTURE "));
        assertEquals("monster_hunter", QuestObjectiveRules.questIdForObjective("monster_hunter"));
    }

    @Test void progressIsBoundedAndCannotOverflow() {
        assertEquals(10L, QuestObjectiveRules.nextProgress(Long.MAX_VALUE, 10L, 5L));
        assertEquals(7L, QuestObjectiveRules.nextProgress(5L, 7L, Long.MAX_VALUE > 10_000L ? 10_000L : 1L));
        assertEquals(0L, QuestObjectiveRules.nextProgress(-4L, 10L, 0L));
    }

    @Test void invalidTargetsAndIncrementsFailClosed() {
        assertThrows(IllegalArgumentException.class, () -> QuestObjectiveRules.nextProgress(0, 0, 1));
        assertThrows(IllegalArgumentException.class, () -> QuestObjectiveRules.nextProgress(0, 10, 10_001));
    }
}
