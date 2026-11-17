package com.platinum.core.quest;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DialogueChoiceRulesTest {
    @Test
    void parsesOnlyChoicesThatExist() {
        assertEquals(0, DialogueChoiceRules.parse("1", 3).orElseThrow());
        assertEquals(2, DialogueChoiceRules.parse(" 3 ", 3).orElseThrow());
        assertTrue(DialogueChoiceRules.parse("4", 3).isEmpty());
    }

    @Test
    void rejectsChatTextOutOfRangeAndUnsupportedChoiceCounts() {
        assertTrue(DialogueChoiceRules.parse("hello everyone", 3).isEmpty());
        assertTrue(DialogueChoiceRules.parse("0", 3).isEmpty());
        assertTrue(DialogueChoiceRules.parse("7", 6).isEmpty());
        assertTrue(DialogueChoiceRules.parse(null, 3).isEmpty());
        assertTrue(DialogueChoiceRules.parse("1", 0).isEmpty());
        assertTrue(DialogueChoiceRules.parse("1", 7).isEmpty());
    }
}
