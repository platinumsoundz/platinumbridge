package com.platinum.core.dungeon;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DungeonRevivalRulesTest {
    @Test void revivalRequiresCheckpointAndIsSingleUse() {
        assertFalse(DungeonRevivalRules.mayRevive("", false));
        assertFalse(DungeonRevivalRules.mayRevive(null, false));
        assertFalse(DungeonRevivalRules.mayRevive("wave-1", true));
        assertTrue(DungeonRevivalRules.mayRevive("wave-1", false));
    }
}
