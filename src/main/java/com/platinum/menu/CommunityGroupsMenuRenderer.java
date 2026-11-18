package com.platinum.menu;

import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.Objects;

/** Read-only presentation for community group navigation and consent-based party travel. */
public final class CommunityGroupsMenuRenderer {

    private CommunityGroupsMenuRenderer() { }

    public static void renderGroups(Inventory inventory, GroupsSnapshot snapshot,
                                    int backSlot, Context context) {
        Objects.requireNonNull(inventory, "inventory");
        Objects.requireNonNull(snapshot, "snapshot");
        Objects.requireNonNull(context, "context");
        validateBackSlot(inventory, backSlot);

        inventory.setItem(4, context.button(Material.BOOK,
                context.legacy(NamedTextColor.GOLD, "") + "Community Groups",
                snapshot.guildLine(), snapshot.factionLine(),
                "Guilds, factions and territory use separate membership records."));
        inventory.setItem(8, context.button(Material.ENDER_PEARL,
                context.legacy(NamedTextColor.GREEN, "") + "Party Travel",
                "Party leader: invite online party members to your location.",
                "Members: accept or decline travel invitations."));
        inventory.setItem(10, context.button(snapshot.guildJoined() ? Material.CHEST : Material.GRAY_STAINED_GLASS_PANE,
                context.legacy(snapshot.guildJoined() ? NamedTextColor.GOLD : NamedTextColor.GRAY, "") + "Guild Storage",
                snapshot.guildJoined() ? "Shared 54-slot storage for all guild members."
                        : "Join a guild to access its shared item storage."));
        inventory.setItem(12, context.button(snapshot.hasFaction() ? Material.SHIELD : Material.WHITE_BANNER,
                context.legacy(NamedTextColor.AQUA, "") + snapshot.factionTitle(),
                snapshot.factionActionLine(), snapshot.factionDetailLine()));
        if (snapshot.hasFaction()) {
            inventory.setItem(14, context.button(Material.MAP,
                    context.legacy(NamedTextColor.GREEN, "") + "Faction Territory",
                    "Claim the current unclaimed chunk for your faction.",
                    "Owner/officer can unclaim faction territory.",
                    "Uses existing property protection."));
            inventory.setItem(16, context.button(Material.PLAYER_HEAD,
                    context.legacy(NamedTextColor.YELLOW, "") + "Invite to Faction",
                    "Invite an online player who is not already in a faction.",
                    "Faction owner/officers can invite."));
            if (snapshot.factionOwner()) {
                inventory.setItem(22, context.button(Material.GOLDEN_HELMET,
                        context.legacy(NamedTextColor.GOLD, "") + "Manage Faction Ranks",
                        "Choose an online faction member to promote or demote as Officer."));
            }
            if (snapshot.factionOwner()) {
                inventory.setItem(23, context.button(Material.DIAMOND,
                        context.legacy(NamedTextColor.LIGHT_PURPLE, "") + "Transfer Faction Leadership",
                        "Choose an online faction member as the new owner.",
                        "You will become an Officer."));
            }
            inventory.setItem(18, context.button(Material.BARRIER,
                    context.legacy(NamedTextColor.RED, "") + "Leave Faction",
                    "Leadership passes to an officer or member.",
                    "A faction with territory cannot be disbanded."));
        }
        inventory.setItem(20, context.button(Material.OAK_SIGN,
                context.legacy(NamedTextColor.GREEN, "") + "Towns & Nations",
                "Create and join towns, form nations and take part in elections."));
        inventory.setItem(24, context.button(Material.WHITE_BANNER,
                context.legacy(NamedTextColor.LIGHT_PURPLE, "") + "Diplomacy",
                "Propose alliances, declare wars and make peace for groups you lead."));
        inventory.setItem(backSlot, context.button(Material.ARROW,
                context.legacy(NamedTextColor.YELLOW, "") + "Back"));
    }

    public static void renderPartyTravel(Inventory inventory, PartyTravelSnapshot snapshot,
                                         int backSlot, Context context) {
        Objects.requireNonNull(inventory, "inventory");
        Objects.requireNonNull(snapshot, "snapshot");
        Objects.requireNonNull(context, "context");
        validateBackSlot(inventory, backSlot);

        inventory.setItem(4, context.button(Material.ENDER_PEARL,
                context.legacy(NamedTextColor.GOLD, "") + "Consent-based Party Travel",
                snapshot.leaderLine(),
                "Each member chooses whether to travel.",
                "A five-second countdown can be cancelled by movement or damage.",
                "Combat and destination safety are checked again before arrival."));
        if (snapshot.partyLeader()) {
            inventory.setItem(11, context.button(Material.ENDER_EYE,
                    context.legacy(NamedTextColor.GREEN, "") + "Invite Party Online",
                    "Send a 60-second travel invitation to each eligible online party member.",
                    "Your current safe location is the destination."));
        }
        if (snapshot.firstRequesterLine() != null) {
            inventory.setItem(20, context.button(Material.LIME_DYE,
                    context.legacy(NamedTextColor.GREEN, "") + "Accept Party Travel",
                    "From: " + snapshot.firstRequesterLine(),
                    "Pending invitations: " + snapshot.pendingCount(),
                    "Starts the shared five-second teleport countdown."));
            inventory.setItem(21, context.button(Material.RED_DYE,
                    context.legacy(NamedTextColor.RED, "") + "Decline Invitation",
                    "From: " + snapshot.firstRequesterLine(),
                    "Declines the oldest valid invitation."));
        }
        inventory.setItem(24, context.button(Material.SUNFLOWER,
                context.legacy(NamedTextColor.YELLOW, "") + "Refresh"));
        inventory.setItem(backSlot, context.button(Material.ARROW,
                context.legacy(NamedTextColor.YELLOW, "") + "Back"));
    }

    private static void validateBackSlot(Inventory inventory, int backSlot) {
        if (backSlot < 0 || backSlot >= inventory.getSize()) {
            throw new IllegalArgumentException("backSlot must be within the target inventory");
        }
    }

    public record GroupsSnapshot(boolean guildJoined, String guildLine, String factionLine,
                                 boolean hasFaction, boolean factionOwner, String factionTitle,
                                 String factionActionLine, String factionDetailLine) {
        public GroupsSnapshot {
            requireText(guildLine, "guildLine");
            requireText(factionLine, "factionLine");
            if (factionOwner && !hasFaction) {
                throw new IllegalArgumentException("faction owner controls require faction membership");
            }
            requireText(factionTitle, "factionTitle");
            requireText(factionActionLine, "factionActionLine");
            requireText(factionDetailLine, "factionDetailLine");
        }
    }

    public record PartyTravelSnapshot(boolean partyLeader, String leaderLine,
                                      int pendingCount, String firstRequesterLine) {
        public PartyTravelSnapshot {
            requireText(leaderLine, "leaderLine");
            if (pendingCount < 0) throw new IllegalArgumentException("pendingCount cannot be negative");
            if (pendingCount == 0 && firstRequesterLine != null) {
                throw new IllegalArgumentException("requester line requires a pending invitation");
            }
            if (pendingCount > 0) requireText(firstRequesterLine, "firstRequesterLine");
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
