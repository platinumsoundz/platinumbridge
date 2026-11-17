package com.platinum.core.dungeon;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DungeonReconnectRulesTest {
    @Test void graceIsValidUntilTheTwoMinuteBoundary() {
        assertFalse(DungeonReconnectRules.graceExpired(1_000L, 1_000L));
        assertFalse(DungeonReconnectRules.graceExpired(1_000L, 120_999L));
        assertTrue(DungeonReconnectRules.graceExpired(1_000L, 121_000L));
    }

    @Test void invalidOrBackwardTimestampsFailClosed() {
        assertTrue(DungeonReconnectRules.graceExpired(-1L, 10L));
        assertTrue(DungeonReconnectRules.graceExpired(10L, 9L));
    }
}
