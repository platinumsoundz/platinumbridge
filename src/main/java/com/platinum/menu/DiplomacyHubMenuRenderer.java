package com.platinum.menu;

import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.Objects;

/** Read-only paginated presentation for groups a player leads. */
public final class DiplomacyHubMenuRenderer {

    private DiplomacyHubMenuRenderer() { }

    public static void render(Inventory inventory, Snapshot snapshot, Context context) {
        Objects.requireNonNull(inventory, "inventory");
        Objects.requireNonNull(snapshot, "snapshot");
        Objects.requireNonNull(context, "context");

        inventory.setItem(4, context.button(Material.WHITE_BANNER,
                context.legacy(NamedTextColor.GOLD, "") + "Choose a group you lead",
                "Diplomacy actions are only available to that group's current leader."));
        int start = snapshot.page() * 36;
        for (int i = 0; i < snapshot.groups().size(); i++) {
            GroupEntry group = snapshot.groups().get(i);
            inventory.setItem(9 + i, context.button(Material.SHIELD,
                    context.legacy(NamedTextColor.AQUA, "") + group.name(),
                    "Type: " + group.type(), "Open alliance and war controls."));
        }
        if (snapshot.totalGroups() == 0) inventory.setItem(22, context.button(Material.GRAY_STAINED_GLASS_PANE,
                context.legacy(NamedTextColor.GRAY, "") + "No groups to manage",
                "You must lead a guild, faction, town or nation."));
        if (snapshot.page() > 0) inventory.setItem(45, context.button(Material.ARROW,
                context.legacy(NamedTextColor.YELLOW, "") + "Previous"));
        if (start + snapshot.groups().size() < snapshot.totalGroups()) inventory.setItem(53,
                context.button(Material.ARROW, context.legacy(NamedTextColor.YELLOW, "") + "Next"));
        inventory.setItem(49, context.button(Material.ARROW,
                context.legacy(NamedTextColor.YELLOW, "") + "Back"));
    }

    public record Snapshot(int page, int totalGroups, List<GroupEntry> groups) {
        public Snapshot {
            if (page < 0) throw new IllegalArgumentException("page cannot be negative");
            if (totalGroups < 0) throw new IllegalArgumentException("totalGroups cannot be negative");
            groups = List.copyOf(Objects.requireNonNull(groups, "groups"));
            if (groups.size() > 36) throw new IllegalArgumentException("at most 36 groups can be displayed");
            if (page * 36 > totalGroups || groups.size() > totalGroups - page * 36) {
                throw new IllegalArgumentException("page entries exceed total group count");
            }
        }
    }

    public record GroupEntry(String name, String type) {
        public GroupEntry {
            requireText(name, "name");
            requireText(type, "type");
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
