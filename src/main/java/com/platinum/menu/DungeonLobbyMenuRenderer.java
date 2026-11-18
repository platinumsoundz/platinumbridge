package com.platinum.menu;

import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.Objects;

/** Presentation-only layouts for dungeon matchmaking and private-player invitations. */
public final class DungeonLobbyMenuRenderer {

    private static final int[] PUBLIC_LOBBY_SLOTS = {19, 20, 21, 22, 23, 24, 25};
    private static final int[] INVITED_LOBBY_SLOTS = {28, 29, 30, 31, 32, 33, 34};

    private DungeonLobbyMenuRenderer() { }

    public static int[] publicLobbySlots() { return PUBLIC_LOBBY_SLOTS.clone(); }
    public static int[] invitedLobbySlots() { return INVITED_LOBBY_SLOTS.clone(); }

    public static void renderLobbies(Inventory inventory, LobbySnapshot snapshot,
                                     int backSlot, Context context) {
        Objects.requireNonNull(inventory, "inventory");
        Objects.requireNonNull(snapshot, "snapshot");
        Objects.requireNonNull(context, "context");
        validateBackSlot(inventory, backSlot);

        inventory.setItem(4, context.button(Material.COMPASS,
                context.legacy(NamedTextColor.GOLD, "") + "Dungeon Lobby",
                "Create a public lobby for nearby players to join.",
                "Create a private lobby and invite nearby players.",
                "Maximum 5 players • 15-minute lobby timeout.",
                "Runs use loaded safe ground only; no terrain is changed."));
        inventory.setItem(10, context.button(Material.LIME_DYE,
                context.legacy(NamedTextColor.GREEN, "") + "Create Public Lobby",
                "Anyone nearby can join before the leader starts."));
        inventory.setItem(12, context.button(Material.ENDER_EYE,
                context.legacy(NamedTextColor.LIGHT_PURPLE, "") + "Create Private Lobby",
                "Choose nearby players to invite."));
        if (snapshot.ownLobby() != null) {
            inventory.setItem(14, context.button(Material.IRON_SWORD,
                    context.legacy(NamedTextColor.GOLD, "") + "Start Your Lobby",
                    "Players: " + snapshot.ownLobby().participantCount() + "/5",
                    "Starts the dungeon waves."));
            inventory.setItem(16, context.button(Material.BARRIER,
                    context.legacy(NamedTextColor.RED, "") + "Cancel Your Lobby"));
            if (snapshot.ownLobby().privateLobby()) {
                inventory.setItem(18, context.button(Material.PLAYER_HEAD,
                        context.legacy(NamedTextColor.AQUA, "") + "Invite More Players",
                        "Choose nearby online players to invite."));
            }
        }
        for (int index = 0; index < snapshot.publicLobbies().size(); index++) {
            LobbyEntry lobby = snapshot.publicLobbies().get(index);
            inventory.setItem(PUBLIC_LOBBY_SLOTS[index], context.button(Material.CHEST,
                    context.legacy(NamedTextColor.AQUA, "") + "Join Public Lobby",
                    "Leader: " + lobby.leaderName(),
                    "Players: " + lobby.participantCount() + "/5",
                    "Click to join"));
        }
        for (int index = 0; index < snapshot.invitedLobbies().size(); index++) {
            LobbyEntry lobby = snapshot.invitedLobbies().get(index);
            inventory.setItem(INVITED_LOBBY_SLOTS[index], context.button(Material.ENDER_PEARL,
                    context.legacy(NamedTextColor.LIGHT_PURPLE, "") + "Accept Private Invitation",
                    "Leader: " + lobby.leaderName(),
                    "Click to join the private lobby"));
        }
        inventory.setItem(backSlot, context.button(Material.ARROW,
                context.legacy(NamedTextColor.YELLOW, "") + "Back"));
    }

    public static void renderInvitePlayers(Inventory inventory, InviteSnapshot snapshot,
                                           int backSlot, Context context) {
        Objects.requireNonNull(inventory, "inventory");
        Objects.requireNonNull(snapshot, "snapshot");
        Objects.requireNonNull(context, "context");
        validateBackSlot(inventory, backSlot);
        inventory.setItem(4, context.button(Material.BOOK,
                context.legacy(NamedTextColor.GOLD, "") + "Choose invitees",
                "Only nearby online players are listed.",
                "Invitations expire when the lobby starts or times out."));
        for (int index = 0; index < snapshot.players().size(); index++) {
            inventory.setItem(10 + index, context.button(Material.PLAYER_HEAD,
                    context.legacy(NamedTextColor.AQUA, "") + snapshot.players().get(index),
                    "Click to send a private dungeon invitation."));
        }
        inventory.setItem(backSlot, context.button(Material.ARROW,
                context.legacy(NamedTextColor.YELLOW, "") + "Back"));
    }

    private static void validateBackSlot(Inventory inventory, int backSlot) {
        if (backSlot < 0 || backSlot >= inventory.getSize()) {
            throw new IllegalArgumentException("backSlot must be within the target inventory");
        }
    }

    public record LobbySnapshot(String dungeonId, OwnLobby ownLobby,
                                List<LobbyEntry> publicLobbies, List<LobbyEntry> invitedLobbies) {
        public LobbySnapshot {
            requireText(dungeonId, "dungeonId");
            publicLobbies = List.copyOf(Objects.requireNonNull(publicLobbies, "publicLobbies"));
            invitedLobbies = List.copyOf(Objects.requireNonNull(invitedLobbies, "invitedLobbies"));
            if (publicLobbies.size() > PUBLIC_LOBBY_SLOTS.length
                    || invitedLobbies.size() > INVITED_LOBBY_SLOTS.length) {
                throw new IllegalArgumentException("lobby entries exceed their display capacity");
            }
        }
    }

    public record OwnLobby(int participantCount, boolean privateLobby) {
        public OwnLobby {
            if (participantCount < 0 || participantCount > 5) {
                throw new IllegalArgumentException("lobby participant count must be between zero and five");
            }
        }
    }

    public record LobbyEntry(String leaderName, int participantCount) {
        public LobbyEntry {
            requireText(leaderName, "leaderName");
            if (participantCount < 1 || participantCount > 5) {
                throw new IllegalArgumentException("lobby participant count must be between one and five");
            }
        }
    }

    public record InviteSnapshot(List<String> players) {
        public InviteSnapshot {
            players = List.copyOf(Objects.requireNonNull(players, "players"));
            if (players.size() > 28) throw new IllegalArgumentException("at most 28 invitees may be displayed");
            for (String player : players) requireText(player, "player");
        }
    }

    private static void requireText(String value, String name) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(name + " is required");
    }

    public interface Context {
        ItemStack button(Material material, String title, String... lore);
        String legacy(NamedTextColor color, String text);
    }
}
