package com.platinum.menu;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CommunityHubMenuRendererTest {

    @Test
    void snapshotSeparatesPartyAndGuildMembershipAndPermissions() {
        var snapshot = new CommunityHubMenuRenderer.Snapshot(
                true, true, "Party leader: PlayerOne", 4, 2, true,
                "PlayerTwo", 1, 8, 1, true, false,
                "Guild: Builders • Level 5", "Rank: officer • Guild XP: 120/200",
                false, true, 3, true, false, true, true);

        assertEquals(true, snapshot.partyChatVisible());
        assertEquals(true, snapshot.partyOwner());
        assertEquals(true, snapshot.guildJoined());
        assertEquals(false, snapshot.guildOwner());
        assertEquals(true, snapshot.guildCanInvite());
        assertEquals("PlayerTwo", snapshot.teleportRequesterLine());
        assertEquals(3, snapshot.unreadMail());
    }

    @Test
    void snapshotAllowsIndependentNoGuildAndNoPartyState() {
        var snapshot = new CommunityHubMenuRenderer.Snapshot(
                false, false, "Not in a party", 0, 0, false,
                null, 0, 0, 0, false, false,
                "Not in a guild", "Pending invites: 0",
                false, false, 0, false, false, false, false);

        assertEquals(false, snapshot.partyChatVisible());
        assertEquals(false, snapshot.guildJoined());
        assertEquals(0, snapshot.pendingPartyInvites());
    }

    @Test
    void snapshotRejectsNegativeCountsAndInvalidTeleportState() {
        assertThrows(IllegalArgumentException.class, () ->
                new CommunityHubMenuRenderer.Snapshot(
                        false, false, "Not in a party", -1, 0, false,
                        null, 0, 0, 0, false, false,
                        "Not in a guild", "Pending invites: 0",
                        false, false, 0, false, false, false, false));
        assertThrows(IllegalArgumentException.class, () ->
                new CommunityHubMenuRenderer.Snapshot(
                        false, false, "Not in a party", 0, 0, false,
                        null, 1, 0, 0, false, false,
                        "Not in a guild", "Pending invites: 0",
                        false, false, 0, false, false, false, false));
    }

    @Test
    void guildControlsCannotBeEnabledWithoutMembership() {
        assertThrows(IllegalArgumentException.class, () ->
                new CommunityHubMenuRenderer.Snapshot(
                        false, false, "Not in a party", 0, 0, false,
                        null, 0, 0, 0, false, true,
                        "Not in a guild", "Pending invites: 0",
                        false, false, 0, false, false, false, false));
    }
}
