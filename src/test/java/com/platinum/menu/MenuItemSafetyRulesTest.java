package com.platinum.menu;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MenuItemSafetyRulesTest {

    @Test
    void allowsHandSwapWhenNeitherHandContainsTheAccessItem() {
        assertFalse(MenuItemSafetyRules.blocksHandSwap(false, false));
    }

    @Test
    void blocksMovingAccessItemFromMainHandToOffhand() {
        assertTrue(MenuItemSafetyRules.blocksHandSwap(true, false));
    }

    @Test
    void blocksMovingAccessItemFromOffhandToMainHand() {
        assertTrue(MenuItemSafetyRules.blocksHandSwap(false, true));
    }

    @Test
    void blocksSwapWhenBothHandsContainAccessItems() {
        assertTrue(MenuItemSafetyRules.blocksHandSwap(true, true));
    }
}
