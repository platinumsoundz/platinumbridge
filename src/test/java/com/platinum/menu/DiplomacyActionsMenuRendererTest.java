package com.platinum.menu;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DiplomacyActionsMenuRendererTest {

    @Test
    void snapshotKeepsGroupIdentityForActionPresentation() {
        var snapshot = new DiplomacyActionsMenuRenderer.Snapshot("TOWN", "Harbour");
        assertEquals("TOWN", snapshot.groupType());
        assertEquals("Harbour", snapshot.groupName());
    }

    @Test
    void snapshotRequiresGroupTypeAndName() {
        assertThrows(IllegalArgumentException.class,
                () -> new DiplomacyActionsMenuRenderer.Snapshot("", "Harbour"));
        assertThrows(IllegalArgumentException.class,
                () -> new DiplomacyActionsMenuRenderer.Snapshot("TOWN", " "));
    }
}
