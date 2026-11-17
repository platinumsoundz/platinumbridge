package com.platinum.menu;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MenuNavigationLayoutTest {
    @Test
    void backControlUsesTheCentreOfTheBottomRow() {
        assertEquals(4, MenuNavigationLayout.bottomCenterSlot(9));
        assertEquals(13, MenuNavigationLayout.bottomCenterSlot(18));
        assertEquals(22, MenuNavigationLayout.bottomCenterSlot(27));
        assertEquals(31, MenuNavigationLayout.bottomCenterSlot(36));
        assertEquals(40, MenuNavigationLayout.bottomCenterSlot(45));
        assertEquals(49, MenuNavigationLayout.bottomCenterSlot(54));
    }

    @Test
    void invalidInventorySizesAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> MenuNavigationLayout.bottomCenterSlot(0));
        assertThrows(IllegalArgumentException.class, () -> MenuNavigationLayout.bottomCenterSlot(10));
        assertThrows(IllegalArgumentException.class, () -> MenuNavigationLayout.bottomCenterSlot(63));
    }
}
