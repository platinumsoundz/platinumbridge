package com.platinum.menu;

import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.Objects;

/** Read-only product-list presentation shared by shop category and search screens. */
public final class ShopProductListMenuRenderer {
    private ShopProductListMenuRenderer() { }

    public static void render(Inventory inventory, Snapshot snapshot, Context context) {
        Objects.requireNonNull(inventory, "inventory");
        Objects.requireNonNull(snapshot, "snapshot");
        Objects.requireNonNull(context, "context");
        if (snapshot.searchMode()) {
            inventory.setItem(4, context.button(Material.COMPASS,
                    context.legacy(NamedTextColor.AQUA, "") + "Search: " + snapshot.heading(),
                    snapshot.totalProducts() + " matching product(s).",
                    "Search includes item names, materials and categories."));
        }
        for (int index = 0; index < snapshot.products().size(); index++) {
            ProductEntry product = snapshot.products().get(index);
            String categoryLore = snapshot.searchMode()
                    ? context.legacy(NamedTextColor.GRAY, "") + "Category: " + product.categoryName()
                    : null;
            String buyLore = product.buyEnabled()
                    ? context.legacy(NamedTextColor.GRAY, "") + "Buy: " + product.buyPrice()
                    : context.legacy(NamedTextColor.DARK_GRAY, "") + "Buying disabled";
            String sellLore = product.sellEnabled()
                    ? context.legacy(NamedTextColor.GRAY, "")
                            + (snapshot.searchMode() ? "Sell bundle: " : "Sell: ") + product.sellPrice()
                    : context.legacy(NamedTextColor.DARK_GRAY, "") + "Selling disabled";
            String buyAction = product.buyEnabled()
                    ? context.legacy(NamedTextColor.YELLOW, "") + "Left-click: buy"
                    : context.legacy(NamedTextColor.DARK_GRAY, "") + "Left-click unavailable";
            String sellAction = product.sellEnabled()
                    ? context.legacy(NamedTextColor.YELLOW, "")
                            + (snapshot.searchMode() ? "Right-click: sell one bundle" : "Right-click: sell")
                    : context.legacy(NamedTextColor.DARK_GRAY, "") + "Right-click unavailable";
            if (categoryLore == null) {
                inventory.setItem(snapshot.slots()[index], context.button(product.material(),
                        context.legacy(NamedTextColor.GREEN, "") + product.name(), buyLore, sellLore,
                        buyAction, sellAction,
                        context.legacy(NamedTextColor.DARK_GRAY, "") + "Bundle: " + product.amount()));
            } else {
                inventory.setItem(snapshot.slots()[index], context.button(product.material(),
                        context.legacy(NamedTextColor.GREEN, "") + product.name(), categoryLore,
                        buyLore, sellLore, buyAction, sellAction));
            }
        }
        if (snapshot.totalProducts() == 0 && snapshot.searchMode()) {
            inventory.setItem(22, context.button(Material.BARRIER,
                    context.legacy(NamedTextColor.YELLOW, "") + "No matching items",
                    "Try a shorter name or a material name."));
        }
        if (snapshot.page() > 0) inventory.setItem(snapshot.previousSlot(),
                context.button(Material.ARROW, context.legacy(NamedTextColor.YELLOW, "") + "Previous Page"));
        if (snapshot.page() + 1 < snapshot.pageCount()) inventory.setItem(snapshot.nextSlot(),
                context.button(Material.ARROW, context.legacy(NamedTextColor.YELLOW, "") + "Next Page"));
        inventory.setItem(snapshot.backSlot(), context.button(Material.ARROW,
                context.legacy(NamedTextColor.YELLOW, "") + snapshot.backLabel()));
    }

    public record Snapshot(String heading, boolean searchMode, int page, int pageCount,
                           int totalProducts, List<ProductEntry> products, int[] slots,
                           int previousSlot, int nextSlot, int backSlot, String backLabel) {
        public Snapshot {
            if (heading == null || heading.isBlank()) throw new IllegalArgumentException("heading is required");
            if (page < 0 || pageCount < 1 || page >= pageCount) throw new IllegalArgumentException("invalid page");
            if (totalProducts < 0) throw new IllegalArgumentException("totalProducts cannot be negative");
            products = List.copyOf(Objects.requireNonNull(products, "products"));
            slots = Objects.requireNonNull(slots, "slots").clone();
            if (products.size() > slots.length) throw new IllegalArgumentException("products exceed available slots");
            if (backLabel == null || backLabel.isBlank()) throw new IllegalArgumentException("backLabel is required");
            if (previousSlot < 0 || nextSlot < 0 || backSlot < 0) throw new IllegalArgumentException("navigation slots are required");
        }
        @Override public int[] slots() { return slots.clone(); }
    }

    public record ProductEntry(Material material, String name, String categoryName,
                               String buyPrice, String sellPrice, int amount,
                               boolean buyEnabled, boolean sellEnabled) {
        public ProductEntry {
            Objects.requireNonNull(material, "material");
            if (name == null || name.isBlank()) throw new IllegalArgumentException("name is required");
            if (categoryName == null || categoryName.isBlank()) throw new IllegalArgumentException("categoryName is required");
            if (buyPrice == null || sellPrice == null) throw new IllegalArgumentException("prices are required");
            if (amount < 1) throw new IllegalArgumentException("amount must be positive");
        }
    }

    public interface Context {
        ItemStack button(Material material, String title, String... lore);
        String legacy(NamedTextColor color, String text);
    }
}
