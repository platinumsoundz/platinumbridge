package com.platinum.menu;

import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.Objects;

/** Presentation-only layouts for the player movement and personal HUD settings screens. */
public final class MovementHudMenuRenderer {

    private static final int[] MOVEMENT_SLOTS = {10, 12, 14, 16, 22};
    private static final int[] HUD_SLOTS = {11, 13, 15, 17};

    private MovementHudMenuRenderer() { }

    public static int[] movementSlots() {
        return MOVEMENT_SLOTS.clone();
    }

    public static int[] hudSlots() {
        return HUD_SLOTS.clone();
    }

    public static void renderMovement(Inventory inventory, MovementSnapshot snapshot, Context context) {
        Objects.requireNonNull(inventory, "inventory");
        Objects.requireNonNull(snapshot, "snapshot");
        Objects.requireNonNull(context, "context");

        inventory.setItem(4, context.button(Material.FEATHER,
                context.legacy(NamedTextColor.AQUA, "") + "Movement Progression",
                "Platinum Level: " + snapshot.platinumLevel(),
                "Agility Level: " + snapshot.agilityLevel(),
                "Abilities consume stamina and have individual cooldowns."));

        for (MovementAbilityEntry ability : snapshot.abilities()) {
            String status = !ability.enabled()
                    ? context.legacy(NamedTextColor.GRAY, "") + "Disabled by server"
                    : snapshot.platinumLevel() < ability.platinumLevelRequired()
                    ? context.legacy(NamedTextColor.RED, "") + "Platinum Lv. " + ability.platinumLevelRequired() + " required"
                    : snapshot.agilityLevel() < ability.agilityLevelRequired()
                    ? context.legacy(NamedTextColor.YELLOW, "") + "Agility Lv. " + ability.agilityLevelRequired() + " required"
                    : !ability.unlocked()
                    ? context.legacy(NamedTextColor.YELLOW, "") + "Unlock pending profile sync"
                    : context.legacy(NamedTextColor.GREEN, "") + "UNLOCKED";

            inventory.setItem(ability.slot(), context.button(
                    ability.enabled() && ability.unlocked() ? ability.icon() : Material.GRAY_DYE,
                    context.legacy(NamedTextColor.YELLOW, "") + ability.label() + " • " + status,
                    "Platinum level: " + ability.platinumLevelRequired(),
                    "Agility level: " + ability.agilityLevelRequired(),
                    "Use your normal jump/sneak controls in-game."));
        }
        inventory.setItem(26, context.button(Material.ARROW,
                context.legacy(NamedTextColor.YELLOW, "") + "Back",
                "Return to World & Adventure."));
    }

    public static void renderHudSettings(Inventory inventory, HudSettingsSnapshot snapshot,
                                         int backSlot, Context context) {
        Objects.requireNonNull(inventory, "inventory");
        Objects.requireNonNull(snapshot, "snapshot");
        Objects.requireNonNull(context, "context");
        if (backSlot < 0 || backSlot >= inventory.getSize()) {
            throw new IllegalArgumentException("backSlot must be within the target inventory");
        }

        renderHudToggle(inventory, 11, snapshot.sidebarEnabled(), Material.LIME_DYE,
                "Sidebar: ", "Cash, level, XP, Agility, thirst and stamina.",
                "Click to toggle for your player.", context);
        renderHudToggle(inventory, 13, snapshot.healthEnabled(), Material.LIME_DYE,
                "Player Health Display: ", "Show other players' health beneath their names.",
                "Also adds your current/max HP to your sidebar.", context);
        renderHudToggle(inventory, 15, snapshot.nameplatesEnabled(), Material.LIME_DYE,
                "Player Nameplates: ", "Show your Platinum overall level above your name.",
                "Click to toggle for your player.", context);
        renderHudToggle(inventory, 17, snapshot.mobTrackerEnabled(), Material.LIME_DYE,
                "Mob Tracker Bar: ", "Track the nearest hostile mob with a personal boss bar.",
                "Includes rank, level and current health.",
                "This setting affects only your own display.", context);
        inventory.setItem(backSlot, context.button(Material.ARROW,
                context.legacy(NamedTextColor.YELLOW, "") + "Back",
                "Return to Settings & Help."));
    }

    private static void renderHudToggle(Inventory inventory, int slot, boolean enabled,
                                        Material enabledMaterial, String label, String firstLore,
                                        String secondLore, Context context) {
        inventory.setItem(slot, context.button(enabled ? enabledMaterial : Material.GRAY_DYE,
                context.legacy(NamedTextColor.YELLOW, "") + label
                        + (enabled
                        ? context.legacy(NamedTextColor.GREEN, "") + "ON"
                        : context.legacy(NamedTextColor.RED, "") + "OFF"),
                firstLore, secondLore));
    }

    private static void renderHudToggle(Inventory inventory, int slot, boolean enabled,
                                        Material enabledMaterial, String label, String firstLore,
                                        String secondLore, String thirdLore, Context context) {
        inventory.setItem(slot, context.button(enabled ? enabledMaterial : Material.GRAY_DYE,
                context.legacy(NamedTextColor.YELLOW, "") + label
                        + (enabled
                        ? context.legacy(NamedTextColor.GREEN, "") + "ON"
                        : context.legacy(NamedTextColor.RED, "") + "OFF"),
                firstLore, secondLore, thirdLore));
    }

    public record MovementSnapshot(int platinumLevel, int agilityLevel,
                                   List<MovementAbilityEntry> abilities) {
        public MovementSnapshot {
            if (platinumLevel < 0 || agilityLevel < 0) {
                throw new IllegalArgumentException("progression levels cannot be negative");
            }
            abilities = List.copyOf(Objects.requireNonNull(abilities, "abilities"));
            if (abilities.size() != MOVEMENT_SLOTS.length) {
                throw new IllegalArgumentException("exactly five movement abilities are required");
            }
            for (int index = 0; index < MOVEMENT_SLOTS.length; index++) {
                if (abilities.get(index).slot() != MOVEMENT_SLOTS[index]) {
                    throw new IllegalArgumentException("movement abilities must use their stable display slots");
                }
            }
        }
    }

    public record MovementAbilityEntry(int slot, String label, Material icon, boolean enabled,
                                       int platinumLevelRequired, int agilityLevelRequired,
                                       boolean unlocked) {
        public MovementAbilityEntry {
            if (slot < 0 || slot >= 54) throw new IllegalArgumentException("slot must be within a 54-slot inventory");
            if (label == null || label.isBlank()) throw new IllegalArgumentException("label is required");
            Objects.requireNonNull(icon, "icon");
        }
    }

    public record HudSettingsSnapshot(boolean sidebarEnabled, boolean healthEnabled,
                                      boolean nameplatesEnabled, boolean mobTrackerEnabled) { }

    public interface Context {
        ItemStack button(Material material, String title, String... lore);
        String legacy(NamedTextColor color, String text);
    }
}
