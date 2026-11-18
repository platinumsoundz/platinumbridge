package com.platinum.menu;

import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.Objects;

/** Read-only action selection presentation for a group diplomacy screen. */
public final class DiplomacyActionsMenuRenderer {

    private DiplomacyActionsMenuRenderer() { }

    public static void render(Inventory inventory, Snapshot snapshot, Context context) {
        Objects.requireNonNull(inventory, "inventory");
        Objects.requireNonNull(snapshot, "snapshot");
        Objects.requireNonNull(context, "context");

        inventory.setItem(4, context.button(Material.SHIELD,
                context.legacy(NamedTextColor.GOLD, "") + snapshot.groupType() + " • " + snapshot.groupName(),
                "Current group relations are shared across PlatinumBridge."));
        inventory.setItem(10, context.button(Material.LIME_BANNER,
                context.legacy(NamedTextColor.GREEN, "") + "Propose Alliance",
                "Send an alliance proposal to another group."));
        inventory.setItem(12, context.button(Material.IRON_SWORD,
                context.legacy(NamedTextColor.RED, "") + "Declare War",
                "Declare a formal war with another group."));
        inventory.setItem(14, context.button(Material.WHITE_BANNER,
                context.legacy(NamedTextColor.YELLOW, "") + "Make Peace",
                "End an active war."));
        inventory.setItem(16, context.button(Material.WRITABLE_BOOK,
                context.legacy(NamedTextColor.AQUA, "") + "Accept Alliance Proposals",
                "Review proposals sent to this group."));
        inventory.setItem(22, context.button(Material.BOOK,
                context.legacy(NamedTextColor.LIGHT_PURPLE, "") + "View Group Relations",
                "Inspect current relations and pending proposals with other groups."));
        inventory.setItem(26, context.button(Material.ARROW,
                context.legacy(NamedTextColor.YELLOW, "") + "Back"));
    }

    public record Snapshot(String groupType, String groupName) {
        public Snapshot {
            requireText(groupType, "groupType");
            requireText(groupName, "groupName");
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
