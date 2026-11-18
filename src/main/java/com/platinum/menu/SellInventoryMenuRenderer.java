package com.platinum.menu;

import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.math.BigDecimal;
import java.util.Objects;

/** Presentation-only layout and quote display for the player sell basket. */
public final class SellInventoryMenuRenderer {
    private SellInventoryMenuRenderer() { }

    public static void renderInitial(Inventory inventory, Snapshot snapshot, Context context) {
        Objects.requireNonNull(inventory, "inventory");
        Objects.requireNonNull(snapshot, "snapshot");
        Objects.requireNonNull(context, "context");
        inventory.setItem(0, context.button(Material.CHEST,
                context.legacy(NamedTextColor.AQUA, "") + "Your Sell Basket",
                "Add items to the marked slots below.",
                "Drag items in, or shift-click to add a stack quickly.",
                "Basket entries are previews; originals stay in your inventory until confirmation."));
        inventory.setItem(2, context.button(Material.PAPER,
                context.legacy(NamedTextColor.YELLOW, "") + "How selling works",
                "Only items with a configured sell price are included.",
                "The total updates as you add or remove items.",
                "Unsellable items stay in your inventory."));
        renderQuote(inventory, new Quote(BigDecimal.ZERO, 0, 0, false), snapshot, context);
        inventory.setItem(6, context.button(Material.BARREL,
                context.legacy(NamedTextColor.GRAY, "") + "Sell area",
                "Use slots " + snapshot.firstItemSlot() + "–" + snapshot.lastItemSlot() + " for items you want to sell."));
        inventory.setItem(8, context.button(Material.BOOK,
                context.legacy(NamedTextColor.LIGHT_PURPLE, "") + "Sale protection",
                "Your items stay yours until confirmation.",
                "Cancelling clears the preview; your items stay in your inventory."));
        inventory.setItem(snapshot.backSlot(), context.button(Material.ARROW,
                context.legacy(NamedTextColor.YELLOW, "") + "Back to Economy"));
        inventory.setItem(snapshot.confirmSlot(), context.button(Material.LIME_DYE,
                context.legacy(NamedTextColor.GREEN, "") + "Confirm Sale",
                "Sell eligible items at the displayed total.",
                "Each product group is processed separately; any failure is reported."));
        inventory.setItem(snapshot.cancelSlot(), context.button(Material.BARRIER,
                context.legacy(NamedTextColor.RED, "") + "Cancel",
                "Close the page and clear the preview.",
                "Your original items remain in your inventory."));
    }

    public static void renderQuote(Inventory inventory, Quote quote, Snapshot snapshot, Context context) {
        Objects.requireNonNull(inventory, "inventory");
        Objects.requireNonNull(quote, "quote");
        Objects.requireNonNull(snapshot, "snapshot");
        Objects.requireNonNull(context, "context");
        inventory.setItem(snapshot.totalSlot(), context.button(Material.EMERALD,
                context.legacy(NamedTextColor.GREEN, "") + "Estimated total: $" + quote.total().toPlainString(),
                "Eligible items: " + quote.eligibleItems(),
                "Unsellable items: " + quote.unsellableItems(),
                "Your inventory is checked again at confirmation.",
                "If a quantity changed, that product will not be sold."));
        inventory.setItem(snapshot.confirmSlot(), context.button(
                quote.eligibleItems() > 0 ? Material.LIME_DYE : Material.GRAY_DYE,
                context.legacy(quote.eligibleItems() > 0 ? NamedTextColor.GREEN : NamedTextColor.GRAY, "")
                        + "Confirm Sale",
                "Eligible items: " + quote.eligibleItems(),
                "Estimated payout: $" + quote.total().toPlainString()));
    }

    public record Snapshot(int firstItemSlot, int lastItemSlot, int totalSlot,
                            int backSlot, int confirmSlot, int cancelSlot) {
        public Snapshot {
            if (firstItemSlot < 0 || lastItemSlot < firstItemSlot || lastItemSlot > 53
                    || totalSlot < 0 || backSlot < 0 || confirmSlot < 0 || cancelSlot < 0) {
                throw new IllegalArgumentException("valid sell inventory slots are required");
            }
        }
    }

    public record Quote(BigDecimal total, int eligibleItems, int unsellableItems, boolean authoritative) {
        public Quote {
            Objects.requireNonNull(total, "total");
            if (total.signum() < 0 || eligibleItems < 0 || unsellableItems < 0) {
                throw new IllegalArgumentException("quote values cannot be negative");
            }
        }
    }

    public interface Context {
        ItemStack button(Material material, String title, String... lore);
        String legacy(NamedTextColor color, String text);
    }
}
