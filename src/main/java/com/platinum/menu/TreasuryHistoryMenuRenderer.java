package com.platinum.menu;

import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.Objects;

/** Read-only presentation for town and nation treasury history. */
public final class TreasuryHistoryMenuRenderer {

    private TreasuryHistoryMenuRenderer() { }

    public static void render(Inventory inventory, Snapshot snapshot, Context context) {
        Objects.requireNonNull(inventory, "inventory");
        Objects.requireNonNull(snapshot, "snapshot");
        Objects.requireNonNull(context, "context");

        inventory.setItem(4, context.button(Material.BOOK,
                context.legacy(NamedTextColor.GOLD, "") + "Recent Treasury Activity",
                "Showing up to 17 recent entries across your town and nation.",
                "A payment receipt confirms the economy transfer only."));
        int slot = 9;
        for (HistoryItem entry : snapshot.entries()) {
            inventory.setItem(slot++, context.button(Material.GOLD_NUGGET,
                    context.legacy(NamedTextColor.YELLOW, "") + entry.action() + " " + entry.amount(),
                    entry.groupName() + " • " + entry.status(),
                    entry.receiptLine(),
                    "Transaction: " + entry.transactionId()));
        }
        if (snapshot.entries().isEmpty()) inventory.setItem(13, context.button(Material.PAPER,
                context.legacy(NamedTextColor.GRAY, "") + "No treasury activity yet",
                "Deposits and withdrawals will appear here."));
        inventory.setItem(snapshot.backSlot(), context.button(Material.ARROW,
                context.legacy(NamedTextColor.YELLOW, "") + "Back"));
    }

    public record Snapshot(List<HistoryItem> entries, int backSlot) {
        public Snapshot {
            entries = List.copyOf(Objects.requireNonNull(entries, "entries"));
            if (entries.size() > 17) throw new IllegalArgumentException("at most 17 history entries can be displayed");
            if (backSlot < 0 || backSlot >= 36) throw new IllegalArgumentException("backSlot must fit the 36-slot menu");
        }
    }

    public record HistoryItem(String action, String amount, String groupName, String status,
                              String receiptLine, String transactionId) {
        public HistoryItem {
            requireText(action, "action");
            requireText(amount, "amount");
            requireText(groupName, "groupName");
            requireText(status, "status");
            requireText(receiptLine, "receiptLine");
            requireText(transactionId, "transactionId");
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
