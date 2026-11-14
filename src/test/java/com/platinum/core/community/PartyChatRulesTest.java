package com.platinum.core.community;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PartyChatRulesTest {
    @Test
    void stripsControlCharactersAndTrimsInput() {
        assertEquals("hello world", PartyChatRules.clean("  hello\nworld\t "));
    }

    @Test
    void enforcesNonEmptyThreeHundredCharacterLimit() {
        assertTrue(PartyChatRules.valid(PartyChatRules.clean("hello")));
        assertFalse(PartyChatRules.valid(PartyChatRules.clean("  ")));
        assertFalse(PartyChatRules.valid(PartyChatRules.clean("x".repeat(301))));
    }
}
