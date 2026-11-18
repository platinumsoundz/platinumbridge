package com.platinum.menu;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DiplomacyRelationMenuRendererTest {

    @Test
    void snapshotPreservesRelationProposalAndHistory() {
        var snapshot = new DiplomacyRelationMenuRenderer.Snapshot(
                "Harbour", "TOWN", "Builders", "GUILD", "WAR", "INCOMING",
                1_000L, 2_000L, 3_000L);

        assertEquals("Harbour", snapshot.sourceName());
        assertEquals("Builders", snapshot.targetName());
        assertEquals("WAR", snapshot.relation());
        assertEquals("INCOMING", snapshot.proposalStatus());
        assertEquals(2_000L, snapshot.startedTimestamp());
        assertEquals(3_000L, snapshot.updatedTimestamp());
    }

    @Test
    void snapshotRequiresBothGroupIdentitiesAndStateLabels() {
        assertThrows(IllegalArgumentException.class, () -> new DiplomacyRelationMenuRenderer.Snapshot(
                "", "TOWN", "Builders", "GUILD", "NONE", "NONE", 0, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new DiplomacyRelationMenuRenderer.Snapshot(
                "Harbour", "TOWN", " ", "GUILD", "NONE", "NONE", 0, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new DiplomacyRelationMenuRenderer.Snapshot(
                "Harbour", "TOWN", "Builders", "GUILD", "NONE", "NONE", -1, 0, 0));
    }

    @Test
    void noProposalCannotCarryAProposalTimestamp() {
        assertThrows(IllegalArgumentException.class, () -> new DiplomacyRelationMenuRenderer.Snapshot(
                "Harbour", "TOWN", "Builders", "GUILD", "NONE", "NONE", 1, 0, 0));
    }
}
