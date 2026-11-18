package com.platinum.menu;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TownNationMenuRendererTest {

    @Test
    void townOnlySnapshotKeepsNationControlsUnavailable() {
        var snapshot = new TownNationMenuRenderer.Snapshot(
                "Town: Builders • mayor", "Nation: not joined", true,
                true, "Town Treasury: 125.00", true, true,
                "Town Tax: 2.0%", "Town Upkeep: 10.00", false,
                false, null, false, false, null, null, null, false,
                true, false, false, "Leave Town", "Leadership passes to an officer or another member.",
                true, "Town Election Active", "Voting closes at 12345", true,
                true, "Create a Nation", false, false, null, null, false, 49);

        assertEquals(true, snapshot.townJoined());
        assertEquals(false, snapshot.nationJoined());
        assertEquals(true, snapshot.townCanWithdraw());
        assertEquals(false, snapshot.nationCanWithdraw());
        assertEquals(true, snapshot.showTownVote());
        assertEquals(false, snapshot.showNationVote());
    }

    @Test
    void nationOnlySnapshotCanShowNationLeadershipControls() {
        var snapshot = new TownNationMenuRenderer.Snapshot(
                "Town: not joined", "Nation: United • 3 towns", true,
                false, null, false, false, null, null, false,
                true, "Nation Treasury: 500.00", true, true,
                "Nation Tax: 5.0%", "Nation Upkeep: 25.00", "Nation Election Active", true,
                false, true, true, "Create a Town", "Start a new settlement.",
                false, "Start Town Election", "One vote per town member.", false,
                false, null, false, false, null, null, false, 49);

        assertEquals(true, snapshot.nationJoined());
        assertEquals(true, snapshot.nationCanWithdraw());
        assertEquals(true, snapshot.nationCanManagePolicy());
        assertEquals(true, snapshot.nationUpkeepDelinquent());
        assertEquals(true, snapshot.canSiege());
    }

    @Test
    void snapshotRejectsMissingRequiredDisplayValuesAndInvalidBackSlot() {
        assertThrows(IllegalArgumentException.class, () ->
                new TownNationMenuRenderer.Snapshot(
                        "", "Nation: not joined", false,
                        false, null, false, false, null, null, false,
                        false, null, false, false, null, null, null, false,
                        false, false, false, "Create a Town", "Start a new settlement.",
                        false, "Start Town Election", "One vote per town member.", false,
                        false, null, false, false, null, null, null, false, 49));
        assertThrows(IllegalArgumentException.class, () ->
                new TownNationMenuRenderer.Snapshot(
                        "Town: not joined", "Nation: not joined", false,
                        false, null, false, false, null, null, false,
                        false, null, false, false, null, null, null, false,
                        false, false, false, "Create a Town", "Start a new settlement.",
                        false, "Start Town Election", "One vote per town member.", false,
                        false, null, false, false, null, null, null, false, 27));
    }
}
