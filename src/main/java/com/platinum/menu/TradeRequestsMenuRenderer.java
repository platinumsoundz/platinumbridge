package com.platinum.menu;

import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.Objects;

/** Read-only presentation for incoming and outgoing player trade invitations. */
public final class TradeRequestsMenuRenderer {
    private TradeRequestsMenuRenderer() { }

    public static void render(Inventory inventory, Snapshot snapshot, Context context) {
        Objects.requireNonNull(inventory, "inventory");
        Objects.requireNonNull(snapshot, "snapshot");
        Objects.requireNonNull(context, "context");
        for (int index = 0; index < snapshot.entries().size(); index++) {
            RequestEntry entry = snapshot.entries().get(index);
            inventory.setItem(index, context.button(Material.PLAYER_HEAD,
                    context.legacy(NamedTextColor.AQUA, "") + entry.playerName(),
                    snapshot.incoming() ? "Wants to trade items with you."
                            : "Invitation is awaiting a response.",
                    context.legacy(NamedTextColor.YELLOW, "") + "Expires in "
                            + entry.secondsRemaining() + " seconds",
                    snapshot.incoming() ? "Click to accept or decline."
                            : "Click to cancel this request."));
        }
        if (snapshot.totalRequests() == 0) {
            inventory.setItem(22, context.button(Material.GRAY_DYE,
                    context.legacy(NamedTextColor.GRAY, "") + (snapshot.incoming()
                            ? "No incoming requests" : "No sent requests"),
                    snapshot.incoming() ? "New invitations will appear here."
                            : "Invitations you send will appear here."));
        }
        if (snapshot.page() > 0) inventory.setItem(45, context.button(Material.ARROW,
                context.legacy(NamedTextColor.YELLOW, "") + "Previous page"));
        if ((snapshot.page() + 1) * 36 < snapshot.totalRequests()) {
            inventory.setItem(53, context.button(Material.ARROW,
                    context.legacy(NamedTextColor.YELLOW, "") + "Next page"));
        }
        inventory.setItem(49, context.button(Material.ARROW,
                context.legacy(NamedTextColor.YELLOW, "") + "Back",
                snapshot.incoming() ? "Return to Community." : "Return to player trading."));
    }

    public record Snapshot(boolean incoming, int page, int totalRequests, List<RequestEntry> entries) {
        public Snapshot {
            if (page < 0) throw new IllegalArgumentException("page cannot be negative");
            if (totalRequests < 0) throw new IllegalArgumentException("totalRequests cannot be negative");
            entries = List.copyOf(Objects.requireNonNull(entries, "entries"));
            if (entries.size() > 36) throw new IllegalArgumentException("a page cannot contain more than 36 requests");
            if ((long) page * 36 + entries.size() > totalRequests) {
                throw new IllegalArgumentException("page entries exceed the request count");
            }
        }
    }

    public record RequestEntry(String playerName, long secondsRemaining) {
        public RequestEntry {
            if (playerName == null || playerName.isBlank()) throw new IllegalArgumentException("playerName is required");
            if (secondsRemaining < 0) throw new IllegalArgumentException("secondsRemaining cannot be negative");
        }
    }

    public interface Context {
        ItemStack button(Material material, String title, String... lore);
        String legacy(NamedTextColor color, String text);
    }
}
