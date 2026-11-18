package com.platinum.menu;

import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.time.Instant;
import java.util.Objects;

/** Read-only presentation for one pair of groups and their current diplomacy state. */
public final class DiplomacyRelationMenuRenderer {

    private DiplomacyRelationMenuRenderer() { }

    public static void render(Inventory inventory, Snapshot snapshot, Context context) {
        Objects.requireNonNull(inventory, "inventory");
        Objects.requireNonNull(snapshot, "snapshot");
        Objects.requireNonNull(context, "context");

        inventory.setItem(4, context.button(Material.WHITE_BANNER,
                context.legacy(NamedTextColor.GOLD, "") + snapshot.sourceName(),
                "Source: " + snapshot.sourceType()));
        inventory.setItem(10, context.button(Material.SHIELD,
                context.legacy(NamedTextColor.AQUA, "") + snapshot.targetName(),
                "Target: " + snapshot.targetType()));
        inventory.setItem(13, context.button(relationMaterial(snapshot.relation()),
                context.legacy(relationColor(snapshot.relation()), "") + "Relation: " + snapshot.relation(),
                relationDescription(snapshot.relation())));
        inventory.setItem(15, context.button(Material.WRITABLE_BOOK,
                context.legacy(snapshot.proposalStatus().equals("NONE")
                        ? NamedTextColor.GRAY : NamedTextColor.YELLOW, "") + "Alliance proposal: " + snapshot.proposalStatus(),
                snapshot.proposalTimestamp() == 0 ? "No pending proposal timestamp."
                        : "Created: " + Instant.ofEpochMilli(snapshot.proposalTimestamp())));
        inventory.setItem(16, context.button(Material.CLOCK,
                context.legacy(NamedTextColor.GRAY, "") + "Last updated",
                snapshot.updatedTimestamp() == 0 ? "No recorded update."
                        : Instant.ofEpochMilli(snapshot.updatedTimestamp()).toString()));
        if (snapshot.startedTimestamp() > 0) {
            inventory.setItem(22, context.button(Material.CLOCK,
                    context.legacy(NamedTextColor.YELLOW, "") + "War started",
                    Instant.ofEpochMilli(snapshot.startedTimestamp()).toString()));
        }
        inventory.setItem(26, context.button(Material.ARROW,
                context.legacy(NamedTextColor.YELLOW, "") + "Back"));
    }

    private static Material relationMaterial(String relation) {
        return switch (relation) {
            case "ALLIANCE" -> Material.LIME_BANNER;
            case "WAR" -> Material.IRON_SWORD;
            case "PEACE" -> Material.WHITE_BANNER;
            default -> Material.GRAY_STAINED_GLASS_PANE;
        };
    }

    private static NamedTextColor relationColor(String relation) {
        return switch (relation) {
            case "ALLIANCE" -> NamedTextColor.GREEN;
            case "WAR" -> NamedTextColor.RED;
            case "PEACE" -> NamedTextColor.AQUA;
            default -> NamedTextColor.GRAY;
        };
    }

    private static String relationDescription(String relation) {
        return switch (relation) {
            case "ALLIANCE" -> "These groups have a formal alliance.";
            case "WAR" -> "These groups are formally at war.";
            case "PEACE" -> "A previous war has been ended.";
            default -> "No formal alliance or war is recorded.";
        };
    }

    public record Snapshot(String sourceName, String sourceType, String targetName, String targetType,
                           String relation, String proposalStatus, long proposalTimestamp,
                           long startedTimestamp, long updatedTimestamp) {
        public Snapshot {
            requireText(sourceName, "sourceName");
            requireText(sourceType, "sourceType");
            requireText(targetName, "targetName");
            requireText(targetType, "targetType");
            requireText(relation, "relation");
            requireText(proposalStatus, "proposalStatus");
            if (proposalTimestamp < 0 || startedTimestamp < 0 || updatedTimestamp < 0)
                throw new IllegalArgumentException("timestamps cannot be negative");
            if ("NONE".equals(proposalStatus) && proposalTimestamp != 0)
                throw new IllegalArgumentException("no proposal cannot have a timestamp");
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
