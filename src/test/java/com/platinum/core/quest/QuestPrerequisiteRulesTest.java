package com.platinum.core.quest;

import org.junit.jupiter.api.Test;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;

class QuestPrerequisiteRulesTest {
    @Test void explorationArchaeologyTreasureAndDungeonFormAnOrderedChain() {
        Set<String> completed = new java.util.HashSet<>();
        assertTrue(QuestPrerequisiteRules.isAvailable("explore_biome", completed::contains));
        assertFalse(QuestPrerequisiteRules.isAvailable("archaeology", completed::contains));
        completed.add("explore_biome");
        assertTrue(QuestPrerequisiteRules.isAvailable("archaeology", completed::contains));
        assertFalse(QuestPrerequisiteRules.isAvailable("treasure_hunter", completed::contains));
        completed.add("archaeology");
        assertTrue(QuestPrerequisiteRules.isAvailable("treasure_hunter", completed::contains));
        assertFalse(QuestPrerequisiteRules.isAvailable("complete_dungeon", completed::contains));
        completed.add("treasure_hunter");
        assertTrue(QuestPrerequisiteRules.isAvailable("complete_dungeon", completed::contains));
    }

    @Test void prerequisiteIdsHavePlayerFacingQuestTitles() {
        assertEquals("Far and Wide", QuestPrerequisiteRules.displayName("explore_biome"));
        assertEquals("Careful Excavation", QuestPrerequisiteRules.displayName("archaeology"));
        assertEquals("Buried Secrets", QuestPrerequisiteRules.displayName("treasure_hunter"));
        assertEquals("Dungeon Delver", QuestPrerequisiteRules.displayName("complete_dungeon"));
        assertEquals("unlisted quest", QuestPrerequisiteRules.displayName("unlisted_quest"));
        assertEquals("Unknown quest", QuestPrerequisiteRules.displayName(" "));
    }

    @Test void unknownQuestsHaveNoPrerequisitesAndNullInputsFailClosed() {
        assertTrue(QuestPrerequisiteRules.prerequisites("unlisted").isEmpty());
        assertFalse(QuestPrerequisiteRules.isAvailable(null, Set.of()::contains));
        assertFalse(QuestPrerequisiteRules.isAvailable("explore_biome", null));
    }
}
