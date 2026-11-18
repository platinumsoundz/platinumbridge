package com.platinum.menu;

import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.Objects;

/** Presentation-only layout for the player's live Survival status screen. */
public final class SurvivalMenuRenderer {

    private static final int[] DISPLAY_SLOTS = {10, 12, 14, 16, 18, 19, 21};

    private SurvivalMenuRenderer() { }

    public static int[] displaySlots() {
        return DISPLAY_SLOTS.clone();
    }

    public static void render(Inventory inventory, Snapshot snapshot, int backSlot, Context context) {
        Objects.requireNonNull(inventory, "inventory");
        Objects.requireNonNull(snapshot, "snapshot");
        Objects.requireNonNull(context, "context");
        if (backSlot < 0 || backSlot >= inventory.getSize()) {
            throw new IllegalArgumentException("backSlot must be within the target inventory");
        }

        inventory.setItem(10, context.button(
                snapshot.thirstEnabled() ? Material.POTION : Material.GRAY_STAINED_GLASS_PANE,
                context.legacy(NamedTextColor.AQUA, "") + "Hydration",
                snapshot.thirstEnabled()
                        ? context.legacy(NamedTextColor.GRAY, "") + "Thirst: " + snapshot.thirstPercent() + "%"
                        : context.legacy(NamedTextColor.RED, "") + "Disabled by server configuration.",
                context.legacy(NamedTextColor.GRAY, "") + "Drink clean water to recover."));
        inventory.setItem(12, context.button(
                snapshot.staminaEnabled() ? Material.SUGAR : Material.GRAY_STAINED_GLASS_PANE,
                context.legacy(NamedTextColor.YELLOW, "") + "Stamina",
                snapshot.staminaEnabled()
                        ? context.legacy(NamedTextColor.GRAY, "") + "Stamina: " + snapshot.staminaPercent() + "%"
                        : context.legacy(NamedTextColor.RED, "") + "Disabled by server configuration.",
                context.legacy(NamedTextColor.GRAY, "") + "Sprinting consumes stamina."));
        inventory.setItem(14, context.button(
                snapshot.temperatureEnabled() ? Material.CLOCK : Material.GRAY_STAINED_GLASS_PANE,
                context.legacy(NamedTextColor.GOLD, "") + "Body Temperature",
                snapshot.temperatureEnabled()
                        ? context.legacy(NamedTextColor.GRAY, "") + "Temperature: "
                                + String.format(java.util.Locale.ROOT, "%.1f°C", snapshot.temperature())
                        : context.legacy(NamedTextColor.RED, "") + "Disabled by server configuration.",
                context.legacy(NamedTextColor.GRAY, "") + "Seek shelter from extreme conditions."));

        String[] injuryLore;
        if (snapshot.injuriesEnabled()) {
            ConditionSnapshot conditions = snapshot.conditions();
            injuryLore = new String[]{
                    condition("Bleeding", conditions.bleeding(), context),
                    condition("Broken leg", conditions.fracture(), context),
                    condition("Broken arm", conditions.brokenArm(), context),
                    condition("Sprain", conditions.sprain(), context),
                    condition("Infection", conditions.infection(), context),
                    condition("Concussion", conditions.concussion(), context)
            };
        } else {
            injuryLore = new String[]{context.legacy(NamedTextColor.RED, "")
                    + "Disabled by server configuration."};
        }
        inventory.setItem(16, context.button(
                snapshot.injuriesEnabled() ? Material.RED_DYE : Material.GRAY_STAINED_GLASS_PANE,
                context.legacy(NamedTextColor.RED, "") + "Injuries & Conditions", injuryLore));

        inventory.setItem(18, context.button(
                snapshot.foodIllnessEnabled() ? Material.ROTTEN_FLESH : Material.GRAY_STAINED_GLASS_PANE,
                context.legacy(NamedTextColor.DARK_GREEN, "") + "Food Illness",
                snapshot.foodIllnessEnabled()
                        ? condition("Status", snapshot.foodPoisoning(), context)
                        : context.legacy(NamedTextColor.RED, "") + "Disabled by server configuration.",
                context.legacy(NamedTextColor.GRAY, "") + "Unsafe food can cause temporary illness."));
        inventory.setItem(19, context.button(
                snapshot.eventsEnabled() ? Material.REDSTONE_TORCH : Material.GRAY_STAINED_GLASS_PANE,
                context.legacy(NamedTextColor.DARK_RED, "") + "Blood Moon",
                !snapshot.eventsEnabled()
                        ? context.legacy(NamedTextColor.RED, "") + "Disabled by server configuration."
                        : snapshot.bloodMoon()
                        ? context.legacy(NamedTextColor.RED, "") + "ACTIVE • Hostile mobs are empowered"
                        : context.legacy(NamedTextColor.GRAY, "") + "Inactive • Watch the night sky."));
        inventory.setItem(21, context.button(
                snapshot.eventsEnabled() ? Material.WATER_BUCKET : Material.GRAY_STAINED_GLASS_PANE,
                context.legacy(NamedTextColor.GREEN, "") + "Acid Rain",
                !snapshot.eventsEnabled()
                        ? context.legacy(NamedTextColor.RED, "") + "Disabled by server configuration."
                        : snapshot.acidRain()
                        ? context.legacy(NamedTextColor.RED, "") + "ACTIVE • Take shelter immediately"
                        : context.legacy(NamedTextColor.GRAY, "") + "Inactive • Shelter protects you during storms."));
        inventory.setItem(backSlot, context.button(Material.ARROW,
                context.legacy(NamedTextColor.YELLOW, "") + "Back",
                "Return to Player & Profile."));
    }

    private static String condition(String label, boolean active, Context context) {
        return context.legacy(NamedTextColor.GRAY, "") + label + ": "
                + (active
                ? context.legacy(NamedTextColor.RED, "") + "Active"
                : context.legacy(NamedTextColor.GREEN, "") + "Clear");
    }

    public record Snapshot(boolean thirstEnabled, long thirstPercent,
                           boolean staminaEnabled, long staminaPercent,
                           boolean temperatureEnabled, double temperature,
                           boolean injuriesEnabled, ConditionSnapshot conditions,
                           boolean foodIllnessEnabled, boolean foodPoisoning,
                           boolean eventsEnabled, boolean bloodMoon, boolean acidRain) {
        public Snapshot {
            Objects.requireNonNull(conditions, "conditions");
        }
    }

    public record ConditionSnapshot(boolean bleeding, boolean fracture, boolean brokenArm,
                                    boolean sprain, boolean infection, boolean concussion) { }

    public interface Context {
        ItemStack button(Material material, String title, String... lore);
        String legacy(NamedTextColor color, String text);
    }
}
