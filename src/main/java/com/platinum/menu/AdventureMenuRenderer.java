package com.platinum.menu;

import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.Objects;

/** Presentation-only layouts for the Adventure hub, journals and activity summaries. */
public final class AdventureMenuRenderer {

    private static final int[] HUB_SLOTS = {10, 12, 14, 16, 20, 22, 24};
    private static final int[] JOURNAL_SLOTS = java.util.stream.IntStream.range(0, 36)
            .map(index -> 9 + index).toArray();
    private static final int[] SUMMARY_SLOTS = {20, 21, 22, 23, 24};

    private AdventureMenuRenderer() { }

    public static int[] hubSlots() { return HUB_SLOTS.clone(); }
    public static int[] journalSlots() { return JOURNAL_SLOTS.clone(); }
    public static int[] summarySlots() { return SUMMARY_SLOTS.clone(); }

    public static void renderHub(Inventory inventory, HubSnapshot snapshot, int backSlot, Context context) {
        Objects.requireNonNull(inventory, "inventory");
        Objects.requireNonNull(snapshot, "snapshot");
        Objects.requireNonNull(context, "context");
        validateSlot(inventory, backSlot);
        for (FeatureCard feature : snapshot.features()) {
            inventory.setItem(feature.slot(), context.featureStatusButton(
                    feature.available(), feature.icon(), feature.title(), feature.lore().toArray(String[]::new)));
        }
        inventory.setItem(backSlot, context.button(Material.ARROW,
                context.legacy(NamedTextColor.YELLOW, "") + "Back",
                "Return to World & Adventure."));
    }

    public static void renderJournal(Inventory inventory, JournalSnapshot snapshot,
                                     int backSlot, Context context) {
        Objects.requireNonNull(inventory, "inventory");
        Objects.requireNonNull(snapshot, "snapshot");
        Objects.requireNonNull(context, "context");
        validateSlot(inventory, backSlot);
        inventory.setItem(4, context.button(snapshot.headerIcon(),
                context.legacy(NamedTextColor.AQUA, "") + snapshot.headerTitle(),
                "Recorded discoveries: " + snapshot.discoveryCount(),
                snapshot.savedDescription()));
        if (snapshot.entries().isEmpty()) {
            inventory.setItem(22, context.button(snapshot.emptyIcon(),
                    context.legacy(NamedTextColor.GRAY, "") + snapshot.emptyTitle(),
                    snapshot.emptyDescription()));
        } else {
            for (int index = 0; index < snapshot.entries().size(); index++) {
                inventory.setItem(JOURNAL_SLOTS[index], context.button(snapshot.entryIcon(),
                        context.legacy(NamedTextColor.GREEN, "") + snapshot.entries().get(index),
                        snapshot.entryDescription()));
            }
        }
        inventory.setItem(backSlot, context.button(Material.ARROW,
                context.legacy(NamedTextColor.YELLOW, "") + "Back"));
    }

    public static void renderSummary(Inventory inventory, SummarySnapshot snapshot,
                                     int backSlot, Context context) {
        Objects.requireNonNull(inventory, "inventory");
        Objects.requireNonNull(snapshot, "snapshot");
        Objects.requireNonNull(context, "context");
        validateSlot(inventory, backSlot);
        inventory.setItem(4, context.button(snapshot.headerIcon(),
                context.legacy(NamedTextColor.GOLD, "") + snapshot.headerTitle(),
                snapshot.headerDescription()));
        for (int index = 0; index < snapshot.entries().size(); index++) {
            inventory.setItem(SUMMARY_SLOTS[index], context.button(
                    index == 0 ? snapshot.firstEntryIcon() : Material.PAPER,
                    context.legacy(NamedTextColor.AQUA, "") + snapshot.entries().get(index)));
        }
        inventory.setItem(backSlot, context.button(Material.ARROW,
                context.legacy(NamedTextColor.YELLOW, "") + "Back"));
    }

    private static void validateSlot(Inventory inventory, int slot) {
        if (slot < 0 || slot >= inventory.getSize()) {
            throw new IllegalArgumentException("backSlot must be within the target inventory");
        }
    }

    public record HubSnapshot(List<FeatureCard> features) {
        public HubSnapshot {
            features = List.copyOf(Objects.requireNonNull(features, "features"));
            if (features.size() != HUB_SLOTS.length) {
                throw new IllegalArgumentException("exactly seven adventure hub features are required");
            }
            for (int index = 0; index < HUB_SLOTS.length; index++) {
                if (features.get(index).slot() != HUB_SLOTS[index]) {
                    throw new IllegalArgumentException("adventure hub features must retain their stable slots");
                }
            }
        }
    }

    public record FeatureCard(int slot, boolean available, Material icon, String title, List<String> lore) {
        public FeatureCard {
            if (slot < 0 || slot >= 54) throw new IllegalArgumentException("feature slot must be within a 54-slot inventory");
            Objects.requireNonNull(icon, "icon");
            requireText(title, "title");
            lore = List.copyOf(Objects.requireNonNull(lore, "lore"));
        }
    }

    public record JournalSnapshot(Material headerIcon, String headerTitle, int discoveryCount,
                                  String savedDescription, Material emptyIcon, String emptyTitle,
                                  String emptyDescription, Material entryIcon, String entryDescription,
                                  List<String> entries) {
        public JournalSnapshot {
            Objects.requireNonNull(headerIcon, "headerIcon");
            requireText(headerTitle, "headerTitle");
            if (discoveryCount < 0) throw new IllegalArgumentException("discovery count cannot be negative");
            requireText(savedDescription, "savedDescription");
            Objects.requireNonNull(emptyIcon, "emptyIcon");
            requireText(emptyTitle, "emptyTitle");
            requireText(emptyDescription, "emptyDescription");
            Objects.requireNonNull(entryIcon, "entryIcon");
            requireText(entryDescription, "entryDescription");
            entries = List.copyOf(Objects.requireNonNull(entries, "entries"));
            if (entries.size() > JOURNAL_SLOTS.length) {
                throw new IllegalArgumentException("journal exceeds its 36-entry display capacity");
            }
        }
    }

    public record SummarySnapshot(Material headerIcon, String headerTitle, String headerDescription,
                                  Material firstEntryIcon, List<String> entries) {
        public SummarySnapshot {
            Objects.requireNonNull(headerIcon, "headerIcon");
            requireText(headerTitle, "headerTitle");
            requireText(headerDescription, "headerDescription");
            Objects.requireNonNull(firstEntryIcon, "firstEntryIcon");
            entries = List.copyOf(Objects.requireNonNull(entries, "entries"));
            if (entries.size() > SUMMARY_SLOTS.length) {
                throw new IllegalArgumentException("summary exceeds its five-entry display capacity");
            }
        }
    }

    private static void requireText(String value, String name) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(name + " is required");
    }

    public interface Context {
        ItemStack button(Material material, String title, String... lore);
        ItemStack featureStatusButton(boolean available, Material material, String title, String... lore);
        String legacy(NamedTextColor color, String text);
    }
}
