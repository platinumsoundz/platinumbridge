package com.platinum.core.shop;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AutoSellChestPlacementRulesTest {

    @Test
    void autoSellChestCannotJoinAnOrdinaryChest() {
        assertTrue(AutoSellChestPlacementRules.rejectsAdjacentChest(true, true, false));
    }

    @Test
    void ordinaryChestCannotJoinAnAutoSellChest() {
        assertTrue(AutoSellChestPlacementRules.rejectsAdjacentChest(false, true, true));
    }

    @Test
    void ordinaryChestsCanStillJoinOrdinaryChests() {
        assertFalse(AutoSellChestPlacementRules.rejectsAdjacentChest(false, true, false));
    }

    @Test
    void isolatedAutoSellChestIsAllowed() {
        assertFalse(AutoSellChestPlacementRules.rejectsAdjacentChest(true, false, false));
    }
}
