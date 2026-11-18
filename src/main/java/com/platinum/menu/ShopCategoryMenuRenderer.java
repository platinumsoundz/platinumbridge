package com.platinum.menu;

import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.Objects;

/** Read-only presentation and catalogue labels for the server shop category screen. */
public final class ShopCategoryMenuRenderer {
    private ShopCategoryMenuRenderer() { }

    public static void render(Inventory inventory, Snapshot snapshot, Context context) {
        Objects.requireNonNull(inventory, "inventory");
        Objects.requireNonNull(snapshot, "snapshot");
        Objects.requireNonNull(context, "context");
        for (int index = 0; index < snapshot.categories().size() && index < snapshot.slots().length; index++) {
            CategoryEntry entry = snapshot.categories().get(index);
            inventory.setItem(snapshot.slots()[index], context.button(categoryIcon(entry.category()),
                    context.legacy(NamedTextColor.GREEN, "") + categoryName(entry.category()),
                    context.legacy(NamedTextColor.GRAY, "") + entry.productCount() + " products",
                    context.legacy(NamedTextColor.YELLOW, "") + "Click to browse"));
        }
        if (snapshot.categories().isEmpty()) inventory.setItem(13, context.button(Material.BARREL,
                context.legacy(NamedTextColor.GREEN, "") + "Marketplace Catalogue",
                "No products are configured yet."));
        inventory.setItem(4, context.button(Material.COMPASS,
                context.legacy(NamedTextColor.AQUA, "") + "Search the Shop",
                "Find an item by name, material or category.",
                "Click and type your search in chat."));
        inventory.setItem(snapshot.backSlot(), context.button(Material.ARROW,
                context.legacy(NamedTextColor.YELLOW, "") + "Back",
                "Return to Economy & Trading."));
    }

    public static Material categoryIcon(String category) {
        return switch (category.toLowerCase(java.util.Locale.ROOT)) {
            case "blocks" -> Material.GRASS_BLOCK;
            case "food" -> Material.COOKED_BEEF;
            case "ores" -> Material.DIAMOND;
            case "tools" -> Material.DIAMOND_PICKAXE;
            case "weapons" -> Material.IRON_SWORD;
            case "armor" -> Material.IRON_CHESTPLATE;
            case "redstone" -> Material.REDSTONE;
            case "misc" -> Material.CHEST;
            case "nether" -> Material.NETHERRACK;
            case "spawners" -> Material.SPAWNER;
            default -> Material.BARREL;
        };
    }

    public static String categoryName(String category) {
        return switch (category) {
            case "blocks" -> "Blocks & Building";
            case "food" -> "Food & Farming";
            case "ores" -> "Ores & Minerals";
            case "tools" -> "Tools & Utility";
            case "weapons" -> "Weapons & Combat";
            case "armor" -> "Armour & Protection";
            case "redstone" -> "Redstone";
            case "misc" -> "Miscellaneous";
            case "nether" -> "Nether & End";
            case "spawners" -> "Mob Spawners";
            default -> category.substring(0, 1).toUpperCase(java.util.Locale.ROOT) + category.substring(1);
        };
    }

    public static int categoryOrder(String category) {
        return switch (category.toLowerCase(java.util.Locale.ROOT)) {
            case "blocks" -> 0;
            case "food" -> 1;
            case "ores" -> 2;
            case "tools" -> 3;
            case "weapons" -> 4;
            case "armor" -> 5;
            case "redstone" -> 6;
            case "nether" -> 7;
            case "misc" -> 8;
            case "spawners" -> 9;
            default -> 10;
        };
    }

    public record Snapshot(List<CategoryEntry> categories, int[] slots, int backSlot) {
        public Snapshot {
            categories = List.copyOf(Objects.requireNonNull(categories, "categories"));
            slots = Objects.requireNonNull(slots, "slots").clone();
            if (backSlot < 0) throw new IllegalArgumentException("backSlot cannot be negative");
            if (slots.length == 0) throw new IllegalArgumentException("category slots are required");
            if (categories.size() > slots.length) throw new IllegalArgumentException("categories exceed available slots");
        }
        @Override public int[] slots() { return slots.clone(); }
    }

    public record CategoryEntry(String category, int productCount) {
        public CategoryEntry {
            if (category == null || category.isBlank()) throw new IllegalArgumentException("category is required");
            if (productCount < 0) throw new IllegalArgumentException("productCount cannot be negative");
        }
    }

    public interface Context {
        ItemStack button(Material material, String title, String... lore);
        String legacy(NamedTextColor color, String text);
    }
}
