package com.platinum.menu;

import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.List;

/** Presentation-only layouts for the administrative RPG and world setting pages. */
public final class RpgSettingsMenuRenderer {

    private RpgSettingsMenuRenderer() { }

    public static void renderSystems(Inventory inventory, List<ToggleEntry> toggles,
                                     boolean spawnVillageAvailable, Context context) {
        renderToggles(inventory, toggles, "Config gate: ", "Click to toggle and save.",
                "Only implemented mechanics respond to these switches.", context);
        inventory.setItem(7, context.button(Material.SHIELD,
                context.legacy(NamedTextColor.GOLD, "") + "Combat, Equipment & Professions",
                "Configure combat tags, boss encounters, gathering and profession progression."));
        inventory.setItem(8, context.button(Material.CAMPFIRE,
                context.legacy(NamedTextColor.GREEN, "") + "Survival & Environment",
                "Configure thirst, stamina, temperature, injuries and world events."));
        inventory.setItem(9, context.button(Material.HEART_OF_THE_SEA,
                context.legacy(NamedTextColor.AQUA, "") + "Health & Combat Feedback",
                "Configure player/mob HP displays and ability notices."));
        if (spawnVillageAvailable) {
            inventory.setItem(6, context.button(Material.VILLAGER_SPAWN_EGG,
                    context.legacy(NamedTextColor.LIGHT_PURPLE, "") + "Spawn Village Developer Centre",
                    "Edit the configured spawn village and manage versioned blueprints."));
        }
        inventory.setItem(25, context.button(Material.ZOMBIE_HEAD,
                context.legacy(NamedTextColor.GOLD, "") + "Mob Difficulty & AI",
                "Configure mob ranks, levels and special behaviours."));
        inventory.setItem(26, context.button(Material.ARROW,
                context.legacy(NamedTextColor.YELLOW, "") + "Back"));
    }

    public static void renderCombat(Inventory inventory, List<ToggleEntry> toggles,
                                    boolean pluginTeleports, String logoutPolicy, Context context) {
        renderToggles(inventory, toggles, "Config gate: ", "Click to toggle and save.",
                "These feature switches apply live.", context);
        inventory.setItem(20, context.button(pluginTeleports ? Material.LIME_DYE : Material.GRAY_DYE,
                context.legacy(NamedTextColor.YELLOW, "") + "Plugin Teleports While Tagged: "
                        + onOff(pluginTeleports, context),
                "Allow trusted plugin teleports to bypass combat-tag restrictions."));
        inventory.setItem(22, context.button("clear-tag".equalsIgnoreCase(logoutPolicy)
                        ? Material.RED_DYE : Material.YELLOW_DYE,
                context.legacy(NamedTextColor.YELLOW, "") + "Logout Policy: " + logoutPolicy,
                "Click to switch between keep-tag and clear-tag.",
                "keep-tag retains the remaining timer after reconnect.",
                "clear-tag removes the timer when the player disconnects."));
        inventory.setItem(26, context.button(Material.ARROW,
                context.legacy(NamedTextColor.YELLOW, "") + "Back"));
    }

    public static void renderSurvival(Inventory inventory, List<ToggleEntry> toggles, Context context) {
        renderToggles(inventory, toggles, "Config: ", "Click to toggle and save.",
                "Changes apply live; recipe changes are reconciled immediately.", context);
        inventory.setItem(26, context.button(Material.ARROW,
                context.legacy(NamedTextColor.YELLOW, "") + "Back",
                "Return to Admin & Developer systems."));
    }

    public static void renderHud(Inventory inventory, List<ToggleEntry> toggles, Context context) {
        renderToggles(inventory, toggles, "Config: ", "Click to toggle and save.", null, context);
        inventory.setItem(26, context.button(Material.ARROW,
                context.legacy(NamedTextColor.YELLOW, "") + "Back"));
    }

    public static void renderMobs(Inventory inventory, List<ToggleEntry> toggles, Context context) {
        renderToggles(inventory, toggles, "Config gate: ", "Click to toggle and save.",
                "Mob rank and level data is implemented; special AI is not.", context);
        inventory.setItem(25, context.button(Material.FEATHER,
                context.legacy(NamedTextColor.GOLD, "") + "Flight & Mob Behaviours",
                "Configure individual aerial and AI feature gates."));
        inventory.setItem(26, context.button(Material.ARROW,
                context.legacy(NamedTextColor.YELLOW, "") + "Back"));
    }

    public static void renderAdvanced(Inventory inventory, List<ToggleEntry> toggles, Context context) {
        renderToggles(inventory, toggles, "Config gate: ", "Click to toggle and save.",
                "Only implemented mechanics respond; unfinished features remain inactive.", context);
        inventory.setItem(24, context.button(Material.COMPARATOR,
                context.legacy(NamedTextColor.GOLD, "") + "Advanced Scaling & Weather",
                "Configure weather effects and mob scaling sources."));
        inventory.setItem(25, context.button(Material.ARROW,
                context.legacy(NamedTextColor.YELLOW, "") + "Previous: Mob Difficulty"));
        inventory.setItem(26, context.button(Material.ARROW,
                context.legacy(NamedTextColor.YELLOW, "") + "Back"));
    }

    public static void renderWorld(Inventory inventory, List<ToggleEntry> toggles,
                                   String difficultyPreset, Context context) {
        inventory.setItem(10, context.button(Material.DIAMOND,
                context.legacy(NamedTextColor.GOLD, "") + "Mob Difficulty: " + difficultyPreset.toUpperCase(),
                "Click to cycle: relaxed → standard → challenging → brutal → adaptive.",
                "Preset adjusts bounded Platinum mob health and damage scaling when a hostile mob is first profiled.",
                "Existing mobs keep their saved scaling; newly profiled mobs use the selected preset.",
                "This does not change Minecraft's vanilla world difficulty."));
        renderToggles(inventory, toggles, "Config gate: ", "Click to toggle and save.",
                "Mob scaling sources affect newly profiled mobs; Distance and Depth also require mob Level Scaling. Flight weather options remain reserved.",
                context);
        inventory.setItem(22, context.button(Material.COMPASS,
                context.legacy(NamedTextColor.AQUA, "") + "Adventure & Vehicles",
                "Configure the native bestiary, companions, exploration, activities, garage and racing."));
        inventory.setItem(25, context.button(Material.ARROW,
                context.legacy(NamedTextColor.YELLOW, "") + "Previous: Flight & Mob Behaviours"));
        inventory.setItem(26, context.button(Material.ARROW,
                context.legacy(NamedTextColor.YELLOW, "") + "Back"));
    }

    private static void renderToggles(Inventory inventory, List<ToggleEntry> toggles,
                                      String configPrefix, String clickDescription,
                                      String extraDescription, Context context) {
        for (ToggleEntry toggle : toggles) {
            ItemStack item = extraDescription == null
                    ? context.button(toggle.active() ? Material.LIME_DYE : Material.GRAY_DYE,
                            context.legacy(NamedTextColor.YELLOW, "") + toggle.label() + ": "
                                    + onOff(toggle.active(), context),
                            configPrefix + toggle.path(), clickDescription)
                    : context.button(toggle.active() ? Material.LIME_DYE : Material.GRAY_DYE,
                            context.legacy(NamedTextColor.YELLOW, "") + toggle.label() + ": "
                                    + onOff(toggle.active(), context),
                            configPrefix + toggle.path(), clickDescription, extraDescription);
            inventory.setItem(toggle.slot(), item);
        }
    }

    private static String onOff(boolean active, Context context) {
        return active
                ? context.legacy(NamedTextColor.GREEN, "") + "ON"
                : context.legacy(NamedTextColor.RED, "") + "OFF";
    }

    public record ToggleEntry(int slot, String label, String path, boolean active) {
        public ToggleEntry {
            if (slot < 0 || slot >= 54) throw new IllegalArgumentException("slot must be within a 54-slot inventory");
            if (label == null || label.isBlank()) throw new IllegalArgumentException("label is required");
            if (path == null || path.isBlank()) throw new IllegalArgumentException("path is required");
        }
    }

    public interface Context {
        ItemStack button(Material material, String title, String... lore);
        String legacy(NamedTextColor color, String text);
    }
}
