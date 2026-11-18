package com.platinum.menu;

import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.Objects;

/** Read-only presentation for the main community hub. */
public final class CommunityHubMenuRenderer {

    private CommunityHubMenuRenderer() { }

    public static void render(Inventory inventory, Snapshot snapshot, Context context) {
        Objects.requireNonNull(inventory, "inventory");
        Objects.requireNonNull(snapshot, "snapshot");
        Objects.requireNonNull(context, "context");

        if (snapshot.partyChatVisible()) {
            inventory.setItem(4, context.button(
                    snapshot.partyChatEnabled() ? Material.LIME_DYE : Material.PAPER,
                    context.legacy(snapshot.partyChatEnabled() ? NamedTextColor.GREEN : NamedTextColor.AQUA, "")
                            + "Party Chat: " + (snapshot.partyChatEnabled() ? "ON" : "OFF"),
                    "Toggle private messages for your current party only."));
        }
        inventory.setItem(6, context.button(Material.BARRIER,
                context.legacy(NamedTextColor.RED, "") + "Block Online Player",
                "Prevent friend requests, mail, teleport and new party/guild invites.",
                "Shared party/guild membership is not automatically removed."));
        inventory.setItem(7, context.button(Material.SHIELD,
                context.legacy(NamedTextColor.YELLOW, "") + "Manage Blocks",
                "Review and unblock players you have blocked."));
        inventory.setItem(9, context.button(Material.ENDER_PEARL,
                context.legacy(NamedTextColor.GREEN, "") + "Request Teleport",
                "Choose an online player and request permission to teleport to them."));
        if (snapshot.teleportRequesterLine() != null) {
            inventory.setItem(11, context.button(Material.LIME_DYE,
                    context.legacy(NamedTextColor.GREEN, "") + "Accept Teleport Request",
                    "From: " + snapshot.teleportRequesterLine(),
                    "Pending requests: " + snapshot.teleportRequestCount(),
                    "Accepts the oldest unexpired request."));
            inventory.setItem(13, context.button(Material.RED_DYE,
                    context.legacy(NamedTextColor.RED, "") + "Decline Teleport Request",
                    "From: " + snapshot.teleportRequesterLine(),
                    "Declines the oldest unexpired request."));
        }
        inventory.setItem(10, context.button(Material.PLAYER_HEAD,
                context.legacy(NamedTextColor.AQUA, "") + "Friends • " + snapshot.friendCount(),
                "Pending requests: " + snapshot.pendingFriendRequests(),
                "Click to accept the first request or browse online players."));
        if (snapshot.partyOwner()) {
            inventory.setItem(2, context.button(Material.GOLDEN_HELMET,
                    context.legacy(NamedTextColor.GOLD, "") + "Transfer Party Leadership",
                    "Choose an online party member to become the new owner.",
                    "You will become an Officer."));
            inventory.setItem(5, context.button(Material.GOLDEN_HELMET,
                    context.legacy(NamedTextColor.GOLD, "") + "Manage Party Ranks",
                    "Choose an online party member to promote/demote as Officer."));
        }
        inventory.setItem(12, context.button(Material.SHIELD,
                context.legacy(NamedTextColor.GREEN, "") + "Party",
                snapshot.partySummaryLine(),
                "Members: " + snapshot.partySize(),
                "Pending invites: " + snapshot.pendingPartyInvites(),
                snapshot.partySize()>0
                        ? "Click to open a confirmation before leaving."
                        : "Click to create a party or accept a pending invite; use the player list to invite."));
        inventory.setItem(0, context.button(Material.CHEST,
                context.legacy(NamedTextColor.GOLD, "") + "Groups & Territory",
                "Open guild storage, faction membership and territory controls."));
        if (snapshot.guildOwner()) {
            inventory.setItem(1, context.button(Material.GOLDEN_HELMET,
                    context.legacy(NamedTextColor.GOLD, "") + "Transfer Guild Leadership",
                    "Choose an online guild member to become the new owner.",
                    "You will become an Officer."));
        }
        if (snapshot.guildJoined()) {
            inventory.setItem(3, context.button(
                    snapshot.guildChatEnabled() ? Material.LIME_DYE : Material.WRITABLE_BOOK,
                    context.legacy(snapshot.guildChatEnabled() ? NamedTextColor.GREEN : NamedTextColor.GOLD, "")
                            + "Guild Chat: " + (snapshot.guildChatEnabled() ? "ON" : "OFF"),
                    "Toggle private messages for your current guild only."));
        }
        inventory.setItem(14, context.button(Material.WHITE_BANNER,
                context.legacy(NamedTextColor.GOLD, "") + "Guild",
                snapshot.guildSummaryLine(), snapshot.guildDetailLine(),
                "Click to create, join or leave a guild."));
        if (snapshot.guildOwner()) {
            inventory.setItem(23, context.button(Material.GOLDEN_HELMET,
                    context.legacy(NamedTextColor.GOLD, "") + "Manage Guild Ranks",
                    "Choose an online guild member to promote/demote as Officer."));
        }
        if (snapshot.guildJoined()) {
            inventory.setItem(8, context.button(Material.GOLD_INGOT,
                    context.legacy(NamedTextColor.GOLD, "") + "Guild Bank",
                    "Shared guild treasury.",
                    "Deposit funds as any guild member.",
                    "Withdraw funds as owner or officer."));
        }
        inventory.setItem(16, context.button(Material.WRITABLE_BOOK,
                context.legacy(NamedTextColor.YELLOW, "") + "Mailbox • " + snapshot.unreadMail() + " unread",
                "Open your private mailbox."));
        if (snapshot.guildJoined()) {
            inventory.setItem(17, context.button(Material.NETHER_STAR,
                    context.legacy(NamedTextColor.GOLD, "") + "Guild Challenges",
                    "Shared daily and weekly goals. All members contribute and receive Guild XP on completion."));
        }
        inventory.setItem(19, context.button(Material.SUNFLOWER,
                context.legacy(NamedTextColor.GREEN, "") + "Find Friends",
                "Send a request to an online player."));
        inventory.setItem(20, context.button(Material.IRON_SWORD,
                context.legacy(NamedTextColor.GREEN, "") + "Invite to Party",
                "Invite an online player (party leader or officer)."));
        if (snapshot.guildCanInvite()) {
            inventory.setItem(21, context.button(Material.GOLDEN_HELMET,
                    context.legacy(NamedTextColor.GREEN, "") + "Invite to Guild",
                    "Invite an online player (guild owner or officer)."));
        }
        inventory.setItem(22, context.button(Material.WRITABLE_BOOK,
                context.legacy(NamedTextColor.YELLOW, "") + "Send Mail",
                "Choose an online player, then type a short message in chat."));
        if (snapshot.reportsEnabled()) {
            inventory.setItem(24, context.button(Material.PAPER,
                    context.legacy(NamedTextColor.RED, "") + "Report a Player",
                    "Choose a player and submit a private report for staff review."));
        }
        if (snapshot.canReviewReports()) {
            inventory.setItem(25, context.button(Material.WRITABLE_BOOK,
                    context.legacy(NamedTextColor.DARK_RED, "") + "Moderator • Review Reports",
                    "Private report inbox. This does not grant admin or developer access."));
        }
        if (snapshot.canModerate()) {
            inventory.setItem(15, context.button(Material.IRON_SWORD,
                    context.legacy(NamedTextColor.RED, "") + "Moderator Actions",
                    "Warn, mute, kick or temporarily ban an online player. Reasons are entered privately."));
        }
        if (snapshot.canViewModerationHistory()) {
            inventory.setItem(18, context.button(Material.IRON_INGOT,
                    context.legacy(NamedTextColor.GOLD, "") + "Staff Activity History",
                    "Recent warnings, mutes, kicks, temporary bans and reversals."));
        }
        inventory.setItem(26, context.button(Material.ARROW,
                context.legacy(NamedTextColor.YELLOW, "") + "Back"));
    }

    public record Snapshot(boolean partyChatVisible, boolean partyChatEnabled,
                           String partySummaryLine, int partySize, int pendingPartyInvites,
                           boolean partyOwner, String teleportRequesterLine, int teleportRequestCount,
                           int friendCount, int pendingFriendRequests, boolean guildJoined,
                           boolean guildChatEnabled, String guildSummaryLine, String guildDetailLine,
                           boolean guildOwner, boolean guildCanInvite, int unreadMail,
                           boolean reportsEnabled, boolean canReviewReports,
                           boolean canModerate, boolean canViewModerationHistory) {
        public Snapshot {
            requireText(partySummaryLine, "partySummaryLine");
            requireText(guildSummaryLine, "guildSummaryLine");
            requireText(guildDetailLine, "guildDetailLine");
            if (partySize < 0 || pendingPartyInvites < 0 || teleportRequestCount < 0
                    || friendCount < 0 || pendingFriendRequests < 0 || unreadMail < 0) {
                throw new IllegalArgumentException("community counts cannot be negative");
            }
            if (teleportRequestCount == 0 && teleportRequesterLine != null) {
                throw new IllegalArgumentException("requester line requires a pending teleport request");
            }
            if (teleportRequestCount > 0) requireText(teleportRequesterLine, "teleportRequesterLine");
            if (!guildJoined && (guildOwner || guildCanInvite || guildChatEnabled)) {
                throw new IllegalArgumentException("guild controls require guild membership");
            }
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
