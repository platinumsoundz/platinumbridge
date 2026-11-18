package com.platinum.menu;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CommunityGroupsMenuRendererTest {

    @Test
    void groupSnapshotPreservesIndependentMembershipStates() {
        var guildOnly = new CommunityGroupsMenuRenderer.GroupsSnapshot(
                true, "Guild: Founders • Level 3", "Faction: not joined",
                false, false, "Create a Faction", "Create a new faction.",
                "A player can belong to one faction.");
        var factionOnly = new CommunityGroupsMenuRenderer.GroupsSnapshot(
                false, "Guild: not joined", "Faction: Rangers • member",
                true, true, "Faction: Rangers", "Leader: Captain",
                "Members: 4 • Rank: member");

        assertEquals(true, guildOnly.guildJoined());
        assertEquals(false, guildOnly.hasFaction());
        assertEquals(false, factionOnly.guildJoined());
        assertEquals(true, factionOnly.hasFaction());
        assertEquals(true, factionOnly.factionOwner());
        assertEquals("Faction: Rangers", factionOnly.factionTitle());
    }

    @Test
    void groupSnapshotRequiresAllDisplayLines() {
        assertThrows(IllegalArgumentException.class, () ->
                new CommunityGroupsMenuRenderer.GroupsSnapshot(
                        false, "Guild: not joined", "Faction: not joined",
                        false, false, "", "Create a new faction.", "A player can belong to one faction."));
    }

    @Test
    void partyTravelSnapshotRepresentsLeaderAndPendingConsentSeparately() {
        var leader = new CommunityGroupsMenuRenderer.PartyTravelSnapshot(
                true, "Party leader: PlayerOne", 0, null);
        var memberWithInvite = new CommunityGroupsMenuRenderer.PartyTravelSnapshot(
                false, "Party leader: PlayerOne", 2, "PlayerTwo");

        assertEquals(true, leader.partyLeader());
        assertEquals(0, leader.pendingCount());
        assertEquals(false, memberWithInvite.partyLeader());
        assertEquals(2, memberWithInvite.pendingCount());
        assertEquals("PlayerTwo", memberWithInvite.firstRequesterLine());
    }

    @Test
    void partyTravelSnapshotRejectsInconsistentInvitationDisplay() {
        assertThrows(IllegalArgumentException.class, () ->
                new CommunityGroupsMenuRenderer.PartyTravelSnapshot(
                        false, "You are not currently in a party.", 0, "PlayerTwo"));
        assertThrows(IllegalArgumentException.class, () ->
                new CommunityGroupsMenuRenderer.PartyTravelSnapshot(
                        false, "You are not currently in a party.", 1, null));
        assertThrows(IllegalArgumentException.class, () ->
                new CommunityGroupsMenuRenderer.PartyTravelSnapshot(
                        false, "You are not currently in a party.", -1, null));
    }
}
