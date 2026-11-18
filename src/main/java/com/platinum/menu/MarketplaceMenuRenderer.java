package com.platinum.menu;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Read-only presentation for player marketplace listings and purchase review. */
public final class MarketplaceMenuRenderer {
    private MarketplaceMenuRenderer() { }

    public static void renderListings(Inventory inventory, ListingSnapshot snapshot, Context context) {
        Objects.requireNonNull(inventory, "inventory");
        Objects.requireNonNull(snapshot, "snapshot");
        Objects.requireNonNull(context, "context");
        for (int index = 0; index < snapshot.listings().size(); index++) {
            ListingEntry listing = snapshot.listings().get(index);
            ItemStack display = listing.item();
            ItemMeta meta = display.getItemMeta();
            if (meta != null) {
                List<Component> lore = meta.lore() == null
                        ? new ArrayList<>() : new ArrayList<>(meta.lore());
                lore.add(context.component(context.legacy(NamedTextColor.GOLD, "") + "Price: " + listing.price()));
                lore.add(context.component(context.legacy(NamedTextColor.GRAY, "") + "Seller: " + listing.sellerName()));
                lore.add(context.component(context.legacy(NamedTextColor.GRAY, "") + "Category: " + listing.category()));
                lore.add(context.component(context.legacy(NamedTextColor.DARK_GRAY, "") + "Listing: " + listing.id()));
                lore.add(context.component(context.legacy(NamedTextColor.YELLOW, "") + "Click to review purchase"));
                meta.lore(lore);
                display.setItemMeta(meta);
            }
            inventory.setItem(snapshot.slots()[index], display);
        }
        if (snapshot.page() > 0) inventory.setItem(snapshot.previousSlot(),
                context.button(Material.ARROW, context.legacy(NamedTextColor.YELLOW, "") + "Previous"));
        if (snapshot.page() + 1 < snapshot.pageCount()) inventory.setItem(snapshot.nextSlot(),
                context.button(Material.ARROW, context.legacy(NamedTextColor.YELLOW, "") + "Next"));
        inventory.setItem(snapshot.backSlot(),
                context.button(Material.ARROW, context.legacy(NamedTextColor.YELLOW, "") + "Back to Economy & Trading"));
        inventory.setItem(snapshot.infoSlot(), context.button(Material.BOOK,
                context.legacy(NamedTextColor.GOLD, "") + "Marketplace",
                "Browse active player listings.",
                "Purchases reserve the listing and use one atomic economy transfer.",
                "Items are delivered through your persistent mailbox.",
                "List an item: /platinum market list <price> [category] [hours]"));
    }

    public static void renderConfirmation(Inventory inventory, ConfirmationSnapshot snapshot, Context context) {
        Objects.requireNonNull(inventory, "inventory");
        Objects.requireNonNull(snapshot, "snapshot");
        Objects.requireNonNull(context, "context");
        inventory.setItem(13, context.button(snapshot.material(),
                context.legacy(NamedTextColor.GOLD, "") + snapshot.amount() + "x " + snapshot.material(),
                "Seller: " + snapshot.sellerName(), "Price: " + snapshot.price(),
                "The item will be sent to your mailbox if inventory space is unavailable."));
        inventory.setItem(11, context.button(Material.LIME_CONCRETE,
                context.legacy(NamedTextColor.GREEN, "") + "Confirm Purchase",
                "Charge " + snapshot.price() + " once."));
        inventory.setItem(15, context.button(Material.RED_CONCRETE,
                context.legacy(NamedTextColor.RED, "") + "Cancel"));
    }

    public record ListingSnapshot(int page, int pageCount, List<ListingEntry> listings,
                                  int[] slots, int previousSlot, int nextSlot, int backSlot, int infoSlot) {
        public ListingSnapshot {
            if (page < 0 || pageCount < 1 || page >= pageCount) throw new IllegalArgumentException("invalid page");
            listings = List.copyOf(Objects.requireNonNull(listings, "listings"));
            slots = Objects.requireNonNull(slots, "slots").clone();
            if (listings.size() > slots.length) throw new IllegalArgumentException("listings exceed available slots");
            if (previousSlot < 0 || nextSlot < 0 || backSlot < 0 || infoSlot < 0) {
                throw new IllegalArgumentException("menu slots are required");
            }
        }
        @Override public int[] slots() { return slots.clone(); }
    }

    public record ListingEntry(String id, ItemStack item, String price,
                               String sellerName, String category) {
        public ListingEntry {
            if (id == null || id.isBlank()) throw new IllegalArgumentException("id is required");
            item = Objects.requireNonNull(item, "item").clone();
            if (item.getType().isAir()) throw new IllegalArgumentException("listing item cannot be air");
            if (price == null || price.isBlank() || sellerName == null || sellerName.isBlank()
                    || category == null || category.isBlank()) {
                throw new IllegalArgumentException("listing details are required");
            }
        }
        @Override public ItemStack item() { return item.clone(); }
    }

    public record ConfirmationSnapshot(Material material, int amount, String sellerName, String price) {
        public ConfirmationSnapshot {
            Objects.requireNonNull(material, "material");
            if (material.isAir() || amount < 1) throw new IllegalArgumentException("valid item details are required");
            if (sellerName == null || sellerName.isBlank() || price == null || price.isBlank()) {
                throw new IllegalArgumentException("confirmation details are required");
            }
        }
    }

    public interface Context {
        ItemStack button(Material material, String title, String... lore);
        String legacy(NamedTextColor color, String text);
        Component component(String legacyText);
    }
}
