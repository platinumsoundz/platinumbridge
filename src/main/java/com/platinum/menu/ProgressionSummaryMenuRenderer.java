package com.platinum.menu;

import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.Objects;

/** Presentation-only layout for the player's Platinum level and XP summary. */
public final class ProgressionSummaryMenuRenderer {

    private static final int SUMMARY_SLOT = 13;

    private ProgressionSummaryMenuRenderer() { }

    public static int summarySlot() {
        return SUMMARY_SLOT;
    }

    public static void render(Inventory inventory, Snapshot snapshot, int backSlot, Context context) {
        Objects.requireNonNull(inventory, "inventory");
        Objects.requireNonNull(snapshot, "snapshot");
        Objects.requireNonNull(context, "context");
        if (backSlot < 0 || backSlot >= inventory.getSize()) {
            throw new IllegalArgumentException("backSlot must be within the target inventory");
        }

        java.util.List<String> lore = new java.util.ArrayList<>();
        lore.add(context.legacy(NamedTextColor.GRAY, "") + "Level " + snapshot.level());
        lore.add(context.legacy(NamedTextColor.GRAY, "") + "Total XP: " + snapshot.totalExperience());
        lore.add(context.legacy(NamedTextColor.GRAY, "") + snapshot.progressBar());
        if (snapshot.maximumLevelReached()) {
            lore.add(context.legacy(NamedTextColor.GREEN, "") + "Maximum level reached.");
        } else {
            lore.add(context.legacy(NamedTextColor.YELLOW, "") + snapshot.experienceIntoLevel() + " / "
                    + (snapshot.experienceIntoLevel() + snapshot.experienceRemaining()) + " XP");
            lore.add(context.legacy(NamedTextColor.GRAY, "") + snapshot.experienceRemaining() + " XP to next level");
        }
        inventory.setItem(SUMMARY_SLOT, context.button(Material.EXPERIENCE_BOTTLE,
                context.legacy(NamedTextColor.GOLD, "") + "Your Progress", lore.toArray(String[]::new)));
        inventory.setItem(backSlot, context.button(Material.ARROW,
                context.legacy(NamedTextColor.YELLOW, "") + "Back",
                snapshot.returnToProfile() ? "Return to your profile." : "Return to Skills & Progression."));
    }

    public record Snapshot(int level, long totalExperience, String progressBar,
                           long experienceIntoLevel, long experienceRemaining,
                           boolean maximumLevelReached, boolean returnToProfile) {
        public Snapshot {
            if (level < 0 || totalExperience < 0L || experienceIntoLevel < 0L || experienceRemaining < 0L) {
                throw new IllegalArgumentException("progression values cannot be negative");
            }
            Objects.requireNonNull(progressBar, "progressBar");
        }
    }

    public interface Context {
        ItemStack button(Material material, String title, String... lore);
        String legacy(NamedTextColor color, String text);
    }
}
