package com.platinum.menu;

import java.util.Objects;
import java.util.function.Predicate;

/**
 * Pure click-time availability rules for the category menus.
 *
 * The inventory icon is only a visual snapshot. These rules are evaluated
 * again when the player clicks, using current module, configuration and
 * permission state supplied by the menu.
 */
public final class CategoryMenuAvailability {
    public enum Category {
        PLAYER, PROGRESSION, WORLD, COMMUNITY, ECONOMY, UTILITIES, DEVELOPER
    }

    public record State(
            Predicate<String> moduleEnabled,
            boolean spawnVillageEnabled,
            String tradingUnavailableReason,
            boolean vipPermission,
            boolean vipEnderChestEnabled,
            boolean developerTools,
            boolean diagnostics) {
        public State {
            Objects.requireNonNull(moduleEnabled, "moduleEnabled");
        }
    }

    private CategoryMenuAvailability() { }

    /**
     * Returns a player-facing explanation when a known category entry is
     * unavailable, or null when it is available or the slot is not a guarded
     * category entry. Unknown slots deliberately remain the caller's concern.
     */
    public static String unavailableReason(Category category, int slot, State state) {
        Objects.requireNonNull(category, "category");
        Objects.requireNonNull(state, "state");

        return switch (category) {
            case PLAYER -> {
                if (slot == 12 && !state.moduleEnabled().test("character-build"))
                    yield "Character Build is currently unavailable.";
                if (slot == 14 && !state.moduleEnabled().test("sleeves"))
                    yield "Sleeve Collection is currently unavailable.";
                if (slot == 16 && !state.moduleEnabled().test("survival"))
                    yield "Survival & Health is currently unavailable.";
                yield null;
            }
            case PROGRESSION -> {
                if (slot == 10 && !state.moduleEnabled().test("skills"))
                    yield "Skills are currently unavailable.";
                if ((slot == 12 || slot == 14) && !state.moduleEnabled().test("profiles"))
                    yield "Player progression data is currently unavailable.";
                if (slot == 16 && (!state.moduleEnabled().test("professions")
                        || !state.moduleEnabled().test("profiles")))
                    yield "Jobs & Professions are currently unavailable.";
                yield null;
            }
            case WORLD -> {
                if (slot == 10 && !state.moduleEnabled().test("adventure"))
                    yield "Adventure is currently unavailable.";
                if (slot == 12 && !state.moduleEnabled().test("quests"))
                    yield "The Quest Board is currently unavailable.";
                if (slot == 14 && !state.moduleEnabled().test("explorer"))
                    yield "The World Atlas is currently unavailable.";
                if (slot == 16 && !state.moduleEnabled().test("properties"))
                    yield "Property services are currently unavailable.";
                if (slot == 28 && (!state.moduleEnabled().test("spawn-village")
                        || !state.spawnVillageEnabled()))
                    yield "The spawn hub is unavailable or disabled.";
                if (slot == 30 && !state.moduleEnabled().test("movement-abilities"))
                    yield "Movement abilities are currently unavailable.";
                yield null;
            }
            case COMMUNITY -> {
                if (slot == 10 && !state.moduleEnabled().test("community"))
                    yield "Community services are currently unavailable.";
                if (slot == 12 || slot == 14)
                    yield state.tradingUnavailableReason();
                yield null;
            }
            case ECONOMY -> {
                if (slot == 10 && (!state.moduleEnabled().test("shop")
                        || !state.moduleEnabled().test("economy")))
                    yield "The server shop is currently unavailable.";
                if (slot == 12 && (!state.moduleEnabled().test("marketplace")
                        || !state.moduleEnabled().test("economy")))
                    yield "The player marketplace is currently unavailable.";
                if (slot == 14 && !state.moduleEnabled().test("forge"))
                    yield "The Platinum Forge is currently unavailable.";
                yield null;
            }
            case UTILITIES -> {
                if (slot == 10 && !state.moduleEnabled().test("hud"))
                    yield "HUD settings are currently unavailable.";
                if (slot == 14 && !state.vipPermission())
                    yield "The VIP Ender Chest requires platinum.vip.";
                if (slot == 14 && !state.vipEnderChestEnabled())
                    yield "The VIP Ender Chest is disabled on this server.";
                yield null;
            }
            case DEVELOPER -> {
                if (slot == 10 && !state.developerTools())
                    yield "Developer tools are not available to you.";
                if (slot == 12 && !state.diagnostics())
                    yield "Diagnostics require the developer permission.";
                if ((slot == 14 || slot == 16) && !state.developerTools())
                    yield "Developer test items are not available to you.";
                yield null;
            }
        };
    }
}
