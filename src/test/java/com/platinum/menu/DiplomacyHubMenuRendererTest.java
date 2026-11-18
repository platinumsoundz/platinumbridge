package com.platinum.menu;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DiplomacyHubMenuRendererTest {

    @Test
    void snapshotRepresentsPaginatedLeadershipGroups() {
        var snapshot = new DiplomacyHubMenuRenderer.Snapshot(1, 40,
                List.of(new DiplomacyHubMenuRenderer.GroupEntry("Builders", "GUILD"),
                        new DiplomacyHubMenuRenderer.GroupEntry("North", "FACTION"),
                        new DiplomacyHubMenuRenderer.GroupEntry("Harbour", "TOWN"),
                        new DiplomacyHubMenuRenderer.GroupEntry("Alliance", "NATION")));

        assertEquals(1, snapshot.page());
        assertEquals(40, snapshot.totalGroups());
        assertEquals(4, snapshot.groups().size());
        assertEquals("NATION", snapshot.groups().get(3).type());
    }

    @Test
    void snapshotDefensivelyCopiesGroupsAndRejectsInvalidPages() {
        var groups = new java.util.ArrayList<DiplomacyHubMenuRenderer.GroupEntry>();
        groups.add(new DiplomacyHubMenuRenderer.GroupEntry("Builders", "GUILD"));
        var snapshot = new DiplomacyHubMenuRenderer.Snapshot(0, 1, groups);
        groups.clear();

        assertEquals(1, snapshot.groups().size());
        assertThrows(UnsupportedOperationException.class, () -> snapshot.groups().clear());
        assertThrows(IllegalArgumentException.class,
                () -> new DiplomacyHubMenuRenderer.Snapshot(-1, 1, List.of()));
        assertThrows(IllegalArgumentException.class,
                () -> new DiplomacyHubMenuRenderer.Snapshot(1, 10, List.of()));
    }

    @Test
    void groupLabelsMustBePresent() {
        assertThrows(IllegalArgumentException.class,
                () -> new DiplomacyHubMenuRenderer.GroupEntry("", "GUILD"));
        assertThrows(IllegalArgumentException.class,
                () -> new DiplomacyHubMenuRenderer.GroupEntry("Builders", " "));
    }
}
