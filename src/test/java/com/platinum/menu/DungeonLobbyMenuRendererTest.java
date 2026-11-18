package com.platinum.menu;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DungeonLobbyMenuRendererTest {

    @Test
    void lobbySlotsRemainStableAndDefensivelyCopied() {
        int[] publicSlots = DungeonLobbyMenuRenderer.publicLobbySlots();
        int[] invitedSlots = DungeonLobbyMenuRenderer.invitedLobbySlots();

        assertArrayEquals(new int[]{19, 20, 21, 22, 23, 24, 25}, publicSlots);
        assertArrayEquals(new int[]{28, 29, 30, 31, 32, 33, 34}, invitedSlots);
        publicSlots[0] = 0;
        invitedSlots[0] = 0;
        assertEquals(19, DungeonLobbyMenuRenderer.publicLobbySlots()[0]);
        assertEquals(28, DungeonLobbyMenuRenderer.invitedLobbySlots()[0]);
    }

    @Test
    void lobbySnapshotCopiesPublicAndInvitedLists() {
        var publicLobbies = new ArrayList<>(List.of(
                new DungeonLobbyMenuRenderer.LobbyEntry("LeaderA", 3)));
        var invitedLobbies = new ArrayList<>(List.of(
                new DungeonLobbyMenuRenderer.LobbyEntry("LeaderB", 2)));
        var snapshot = new DungeonLobbyMenuRenderer.LobbySnapshot(
                "crypt", new DungeonLobbyMenuRenderer.OwnLobby(4, true),
                publicLobbies, invitedLobbies);
        publicLobbies.clear();
        invitedLobbies.clear();

        assertEquals(1, snapshot.publicLobbies().size());
        assertEquals(1, snapshot.invitedLobbies().size());
        assertEquals(true, snapshot.ownLobby().privateLobby());
        assertThrows(UnsupportedOperationException.class, () -> snapshot.publicLobbies().clear());
    }

    @Test
    void lobbySnapshotsRejectInvalidCountsAndCapacity() {
        assertThrows(IllegalArgumentException.class, () ->
                new DungeonLobbyMenuRenderer.OwnLobby(0, false));
        assertThrows(IllegalArgumentException.class, () ->
                new DungeonLobbyMenuRenderer.LobbyEntry("Leader", 6));
        assertThrows(IllegalArgumentException.class, () ->
                new DungeonLobbyMenuRenderer.LobbySnapshot("crypt", null,
                        java.util.Collections.nCopies(8,
                                new DungeonLobbyMenuRenderer.LobbyEntry("Leader", 2)), List.of()));
    }

    @Test
    void inviteSnapshotCopiesNamesAndEnforcesCapacity() {
        var players = new ArrayList<>(List.of("PlayerOne", "PlayerTwo"));
        var snapshot = new DungeonLobbyMenuRenderer.InviteSnapshot(players);
        players.clear();

        assertEquals(List.of("PlayerOne", "PlayerTwo"), snapshot.players());
        assertThrows(UnsupportedOperationException.class, () -> snapshot.players().clear());
        assertThrows(IllegalArgumentException.class, () ->
                new DungeonLobbyMenuRenderer.InviteSnapshot(
                        java.util.Collections.nCopies(29, "Player")));
    }
}
