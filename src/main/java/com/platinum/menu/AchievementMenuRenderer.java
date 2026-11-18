package com.platinum.menu;

import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.Objects;

/** Presentation-only layouts for achievement milestones and unlocked player titles. */
public final class AchievementMenuRenderer {

    private static final int[] ENTRY_SLOTS = {10, 11, 12, 13, 14, 15, 16};

    private AchievementMenuRenderer() { }

    public static int[] entrySlots() { return ENTRY_SLOTS.clone(); }

    public static void renderAchievements(Inventory inventory, AchievementSnapshot snapshot, Context context) {
        Objects.requireNonNull(inventory, "inventory");
        Objects.requireNonNull(snapshot, "snapshot");
        Objects.requireNonNull(context, "context");

        inventory.setItem(4, context.button(Material.NETHER_STAR,
                context.legacy(NamedTextColor.GOLD, "") + "Achievement Points: " + snapshot.points(),
                "Each unlocked achievement awards 10 points.",
                "Unlocks are saved to your Platinum profile."));
        for (int index = 0; index < snapshot.achievements().size(); index++) {
            AchievementEntry entry = snapshot.achievements().get(index);
            inventory.setItem(ENTRY_SLOTS[index], context.button(
                    entry.unlocked() ? Material.LIME_DYE : entry.icon(),
                    (entry.unlocked()
                            ? context.legacy(NamedTextColor.GREEN, "")
                            : context.legacy(NamedTextColor.GRAY, "")) + entry.title(),
                    entry.description(), entry.unlocked() ? "UNLOCKED" : "LOCKED",
                    "Reward: title and cosmetic collection emblem"));
        }
        inventory.setItem(22, context.button(Material.NAME_TAG,
                context.legacy(NamedTextColor.AQUA, "") + "Title Collection",
                "Choose an achievement title you have unlocked."));
        inventory.setItem(26, context.button(Material.ARROW,
                context.legacy(NamedTextColor.YELLOW, "") + "Back"));
    }

    public static void renderTitles(Inventory inventory, TitleSnapshot snapshot, Context context) {
        Objects.requireNonNull(inventory, "inventory");
        Objects.requireNonNull(snapshot, "snapshot");
        Objects.requireNonNull(context, "context");

        inventory.setItem(4, context.button(Material.NAME_TAG,
                context.legacy(NamedTextColor.GOLD, "") + "Unlocked Cosmetics: " + snapshot.unlockedCosmetics(),
                "Achievement emblems are stored in your profile collection.",
                "Visual cosmetic rendering will be connected to the resource-pack layer."));
        for (int index = 0; index < snapshot.titles().size(); index++) {
            TitleEntry entry = snapshot.titles().get(index);
            inventory.setItem(ENTRY_SLOTS[index], context.button(
                    entry.selected() ? Material.ENCHANTED_BOOK
                            : entry.unlocked() ? Material.WRITABLE_BOOK : Material.GRAY_DYE,
                    (entry.selected() ? context.legacy(NamedTextColor.GOLD, "")
                            : entry.unlocked() ? context.legacy(NamedTextColor.GREEN, "")
                            : context.legacy(NamedTextColor.GRAY, "")) + entry.name(),
                    entry.unlocked()
                            ? (entry.selected() ? "Currently selected" : "Click to select this title")
                            : "Unlock by completing its achievement.",
                    entry.selected() ? "SELECTED" : entry.unlocked() ? "UNLOCKED" : "LOCKED"));
        }
        inventory.setItem(26, context.button(Material.ARROW,
                context.legacy(NamedTextColor.YELLOW, "") + "Back"));
    }

    public record AchievementSnapshot(long points, List<AchievementEntry> achievements) {
        public AchievementSnapshot {
            if (points < 0) throw new IllegalArgumentException("achievement points cannot be negative");
            achievements = List.copyOf(Objects.requireNonNull(achievements, "achievements"));
            if (achievements.size() > ENTRY_SLOTS.length) {
                throw new IllegalArgumentException("at most seven achievements may be displayed");
            }
        }
    }

    public record AchievementEntry(String title, String description, Material icon, boolean unlocked) {
        public AchievementEntry {
            if (title == null || title.isBlank()) throw new IllegalArgumentException("achievement title is required");
            Objects.requireNonNull(description, "description");
            Objects.requireNonNull(icon, "icon");
        }
    }

    public record TitleSnapshot(int unlockedCosmetics, List<TitleEntry> titles) {
        public TitleSnapshot {
            if (unlockedCosmetics < 0) throw new IllegalArgumentException("unlocked cosmetics cannot be negative");
            titles = List.copyOf(Objects.requireNonNull(titles, "titles"));
            if (titles.size() > ENTRY_SLOTS.length) {
                throw new IllegalArgumentException("at most seven titles may be displayed");
            }
        }
    }

    public record TitleEntry(String id, String name, boolean unlocked, boolean selected) {
        public TitleEntry {
            if (id == null || id.isBlank()) throw new IllegalArgumentException("title id is required");
            if (name == null || name.isBlank()) throw new IllegalArgumentException("title name is required");
            if (selected && !unlocked) throw new IllegalArgumentException("a locked title cannot be selected");
        }
    }

    public interface Context {
        ItemStack button(Material material, String title, String... lore);
        String legacy(NamedTextColor color, String text);
    }
}
