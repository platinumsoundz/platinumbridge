package com.platinum.menu;

import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.Objects;

/** Read-only paginated presentation for eligible diplomacy targets. */
public final class DiplomacyTargetsMenuRenderer {

    private DiplomacyTargetsMenuRenderer() { }

    public static void render(Inventory inventory, Snapshot snapshot, Context context) {
        Objects.requireNonNull(inventory, "inventory");
        Objects.requireNonNull(snapshot, "snapshot");
        Objects.requireNonNull(context, "context");

        inventory.setItem(4, context.button(Material.BOOK,
                context.legacy(NamedTextColor.GOLD, "") + "Select target",
                "Only valid groups for this action are listed."));
        for (int i = 0; i < snapshot.targets().size(); i++) {
            TargetEntry target = snapshot.targets().get(i);
            inventory.setItem(9 + i, context.button(Material.SHIELD,
                    context.legacy(NamedTextColor.AQUA, "") + target.name(),
                    "Type: " + target.type(), "Current relation: " + target.relation()));
        }
        if (snapshot.totalTargets() == 0) inventory.setItem(22, context.button(Material.GRAY_STAINED_GLASS_PANE,
                context.legacy(NamedTextColor.GRAY, "") + "No eligible groups",
                "There are no groups available for this action."));
        if (snapshot.page() > 0) inventory.setItem(45, context.button(Material.ARROW,
                context.legacy(NamedTextColor.YELLOW, "") + "Previous"));
        if ((snapshot.page() * 36) + snapshot.targets().size() < snapshot.totalTargets()) {
            inventory.setItem(53, context.button(Material.ARROW,
                    context.legacy(NamedTextColor.YELLOW, "") + "Next"));
        }
        inventory.setItem(49, context.button(Material.ARROW,
                context.legacy(NamedTextColor.YELLOW, "") + "Back"));
    }

    public record Snapshot(int page, int totalTargets, List<TargetEntry> targets) {
        public Snapshot {
            if (page < 0) throw new IllegalArgumentException("page cannot be negative");
            if (totalTargets < 0) throw new IllegalArgumentException("totalTargets cannot be negative");
            targets = List.copyOf(Objects.requireNonNull(targets, "targets"));
            if (targets.size() > 36) throw new IllegalArgumentException("at most 36 targets can be displayed");
            if (page * 36 > totalTargets || targets.size() > totalTargets - page * 36) {
                throw new IllegalArgumentException("page entries exceed total target count");
            }
        }
    }

    public record TargetEntry(String name, String type, String relation) {
        public TargetEntry {
            requireText(name, "name");
            requireText(type, "type");
            requireText(relation, "relation");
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
