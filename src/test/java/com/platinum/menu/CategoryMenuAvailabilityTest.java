package com.platinum.menu;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class CategoryMenuAvailabilityTest {
    private static final Set<String> ALL_MODULES = Set.of(
            "character-build", "survival", "skills", "profiles",
            "adventure", "quests", "explorer", "properties", "spawn-village",
            "movement-abilities", "community", "trade", "shop", "economy",
            "marketplace", "forge", "hud", "professions", "adventure.pets");

    private static CategoryMenuAvailability.State state(Set<String> enabledModules,
                                                          boolean spawnEnabled,
                                                          String tradingReason,
                                                          boolean vip,
                                                          boolean vipChest,
                                                          boolean developerTools,
                                                          boolean diagnostics) {
        return new CategoryMenuAvailability.State(enabledModules::contains, spawnEnabled,
                tradingReason, vip, vipChest, developerTools, diagnostics);
    }

    private static CategoryMenuAvailability.State fullyAvailable() {
        return state(ALL_MODULES, true, null, true, true, true, true);
    }

    @Test
    void everyGuardedCategoryEntryIsAvailableWhenItsRequirementsAreMet() {
        var state = fullyAvailable();
        assertAll(
                () -> assertNull(CategoryMenuAvailability.unavailableReason(CategoryMenuAvailability.Category.PLAYER, 12, state)),
                () -> assertNull(CategoryMenuAvailability.unavailableReason(CategoryMenuAvailability.Category.PLAYER, 16, state)),
                () -> assertNull(CategoryMenuAvailability.unavailableReason(CategoryMenuAvailability.Category.PROGRESSION, 10, state)),
                () -> assertNull(CategoryMenuAvailability.unavailableReason(CategoryMenuAvailability.Category.PROGRESSION, 12, state)),
                () -> assertNull(CategoryMenuAvailability.unavailableReason(CategoryMenuAvailability.Category.PROGRESSION, 14, state)),
                () -> assertNull(CategoryMenuAvailability.unavailableReason(CategoryMenuAvailability.Category.PROGRESSION, 16, state)),
                () -> assertNull(CategoryMenuAvailability.unavailableReason(CategoryMenuAvailability.Category.WORLD, 10, state)),
                () -> assertNull(CategoryMenuAvailability.unavailableReason(CategoryMenuAvailability.Category.WORLD, 12, state)),
                () -> assertNull(CategoryMenuAvailability.unavailableReason(CategoryMenuAvailability.Category.WORLD, 14, state)),
                () -> assertNull(CategoryMenuAvailability.unavailableReason(CategoryMenuAvailability.Category.WORLD, 16, state)),
                () -> assertNull(CategoryMenuAvailability.unavailableReason(CategoryMenuAvailability.Category.WORLD, 28, state)),
                () -> assertNull(CategoryMenuAvailability.unavailableReason(CategoryMenuAvailability.Category.WORLD, 30, state)),
                () -> assertNull(CategoryMenuAvailability.unavailableReason(CategoryMenuAvailability.Category.WORLD, 32, state)),
                () -> assertNull(CategoryMenuAvailability.unavailableReason(CategoryMenuAvailability.Category.COMMUNITY, 10, state)),
                () -> assertNull(CategoryMenuAvailability.unavailableReason(CategoryMenuAvailability.Category.COMMUNITY, 12, state)),
                () -> assertNull(CategoryMenuAvailability.unavailableReason(CategoryMenuAvailability.Category.COMMUNITY, 14, state)),
                () -> assertNull(CategoryMenuAvailability.unavailableReason(CategoryMenuAvailability.Category.COMMUNITY, 16, state)),
                () -> assertNull(CategoryMenuAvailability.unavailableReason(CategoryMenuAvailability.Category.COMMUNITY, 28, state)),
                () -> assertNull(CategoryMenuAvailability.unavailableReason(CategoryMenuAvailability.Category.COMMUNITY, 30, state)),
                () -> assertNull(CategoryMenuAvailability.unavailableReason(CategoryMenuAvailability.Category.ECONOMY, 10, state)),
                () -> assertNull(CategoryMenuAvailability.unavailableReason(CategoryMenuAvailability.Category.ECONOMY, 12, state)),
                () -> assertNull(CategoryMenuAvailability.unavailableReason(CategoryMenuAvailability.Category.ECONOMY, 14, state)),
                () -> assertNull(CategoryMenuAvailability.unavailableReason(CategoryMenuAvailability.Category.ECONOMY, 18, state)),
                () -> assertNull(CategoryMenuAvailability.unavailableReason(CategoryMenuAvailability.Category.UTILITIES, 10, state)),
                () -> assertNull(CategoryMenuAvailability.unavailableReason(CategoryMenuAvailability.Category.UTILITIES, 14, state)),
                () -> assertNull(CategoryMenuAvailability.unavailableReason(CategoryMenuAvailability.Category.DEVELOPER, 10, state)),
                () -> assertNull(CategoryMenuAvailability.unavailableReason(CategoryMenuAvailability.Category.DEVELOPER, 12, state)),
                () -> assertNull(CategoryMenuAvailability.unavailableReason(CategoryMenuAvailability.Category.DEVELOPER, 14, state)),
                () -> assertNull(CategoryMenuAvailability.unavailableReason(CategoryMenuAvailability.Category.DEVELOPER, 16, state)));
    }

    @Test
    void playerAndProgressionEntriesFailClosedWhenTheirModulesAreDisabled() {
        var state = state(Set.of(), true, null, true, true, true, true);
        assertEquals("Character Build is currently unavailable.",
                CategoryMenuAvailability.unavailableReason(CategoryMenuAvailability.Category.PLAYER, 12, state));
        assertEquals("Survival & Health is currently unavailable.",
                CategoryMenuAvailability.unavailableReason(CategoryMenuAvailability.Category.PLAYER, 16, state));
        assertEquals("Skills are currently unavailable.",
                CategoryMenuAvailability.unavailableReason(CategoryMenuAvailability.Category.PROGRESSION, 10, state));
        assertEquals("Player progression data is currently unavailable.",
                CategoryMenuAvailability.unavailableReason(CategoryMenuAvailability.Category.PROGRESSION, 12, state));
        assertEquals("Jobs & Professions are currently unavailable.",
                CategoryMenuAvailability.unavailableReason(CategoryMenuAvailability.Category.PROGRESSION, 16, state));
    }

    @Test
    void worldEntriesRequireBothSpawnModuleAndSpawnConfiguration() {
        var disabledModule = state(Set.of(), true, null, true, true, true, true);
        var disabledConfig = state(Set.of("spawn-village"), false, null, true, true, true, true);
        assertNotNull(CategoryMenuAvailability.unavailableReason(CategoryMenuAvailability.Category.WORLD, 28, disabledModule));
        assertNotNull(CategoryMenuAvailability.unavailableReason(CategoryMenuAvailability.Category.WORLD, 28, disabledConfig));
        var missingProperties = state(ALL_MODULES.stream().filter(id -> !id.equals("properties")).collect(java.util.stream.Collectors.toSet()),
                true, null, true, true, true, true);
        assertEquals("Property services are currently unavailable.",
                CategoryMenuAvailability.unavailableReason(CategoryMenuAvailability.Category.WORLD, 32, missingProperties));
        assertEquals("Movement abilities are currently unavailable.",
                CategoryMenuAvailability.unavailableReason(CategoryMenuAvailability.Category.WORLD, 30, disabledModule));
    }

    @Test
    void flattenedCommunityDestinationsUseTheirOwnAvailabilityRules() {
        var state = state(ALL_MODULES, true,
                "Trading is awaiting escrow verification.", true, true, true, true);
        assertNull(CategoryMenuAvailability.unavailableReason(CategoryMenuAvailability.Category.COMMUNITY, 10, state));
        assertNull(CategoryMenuAvailability.unavailableReason(CategoryMenuAvailability.Category.COMMUNITY, 12, state));
        assertNull(CategoryMenuAvailability.unavailableReason(CategoryMenuAvailability.Category.COMMUNITY, 14, state));
        assertNull(CategoryMenuAvailability.unavailableReason(CategoryMenuAvailability.Category.COMMUNITY, 30, state));
        assertEquals("Trading is awaiting escrow verification.",
                CategoryMenuAvailability.unavailableReason(CategoryMenuAvailability.Category.COMMUNITY, 16, state));
        assertEquals("Trading is awaiting escrow verification.",
                CategoryMenuAvailability.unavailableReason(CategoryMenuAvailability.Category.COMMUNITY, 28, state));
    }

    @Test
    void economyEntriesRequireTheirOwnModulesAndEconomyModule() {
        var missingEconomy = state(ALL_MODULES.stream().filter(id -> !id.equals("economy")).collect(java.util.stream.Collectors.toSet()),
                true, null, true, true, true, true);
        assertNotNull(CategoryMenuAvailability.unavailableReason(CategoryMenuAvailability.Category.ECONOMY, 10, missingEconomy));
        assertNotNull(CategoryMenuAvailability.unavailableReason(CategoryMenuAvailability.Category.ECONOMY, 12, missingEconomy));
        var missingForge = state(ALL_MODULES.stream().filter(id -> !id.equals("forge")).collect(java.util.stream.Collectors.toSet()),
                true, null, true, true, true, true);
        assertNotNull(CategoryMenuAvailability.unavailableReason(CategoryMenuAvailability.Category.ECONOMY, 14, missingForge));
    }

    @Test
    void companionCatalogueRequiresTheAdventurePetsFeature() {
        var enabled = fullyAvailable();
        assertNull(CategoryMenuAvailability.unavailableReason(
                CategoryMenuAvailability.Category.ECONOMY, 18, enabled));

        var disabled = state(ALL_MODULES.stream()
                .filter(id -> !id.equals("adventure.pets"))
                .collect(java.util.stream.Collectors.toSet()), true, null, true, true, true, true);
        assertEquals("Companion services are currently unavailable.",
                CategoryMenuAvailability.unavailableReason(
                        CategoryMenuAvailability.Category.ECONOMY, 18, disabled));
    }

    @Test
    void vipAndDeveloperEntriesEnforceTheirPermissionAndFeatureGates() {
        var noVip = state(ALL_MODULES, true, null, false, true, false, false);
        assertEquals("The VIP Ender Chest requires platinum.vip.",
                CategoryMenuAvailability.unavailableReason(CategoryMenuAvailability.Category.UTILITIES, 14, noVip));
        assertEquals("Developer tools are not available to you.",
                CategoryMenuAvailability.unavailableReason(CategoryMenuAvailability.Category.DEVELOPER, 10, noVip));
        assertEquals("Diagnostics require the developer permission.",
                CategoryMenuAvailability.unavailableReason(CategoryMenuAvailability.Category.DEVELOPER, 12, noVip));
        var disabledVipChest = state(ALL_MODULES, true, null, true, false, true, true);
        assertEquals("The VIP Ender Chest is disabled on this server.",
                CategoryMenuAvailability.unavailableReason(CategoryMenuAvailability.Category.UTILITIES, 14, disabledVipChest));
    }

    @Test
    void unrelatedSlotsRemainUngatedAndUnknownInputsAreRejected() {
        assertNull(CategoryMenuAvailability.unavailableReason(
                CategoryMenuAvailability.Category.PLAYER, 10, fullyAvailable()));
        assertNull(CategoryMenuAvailability.unavailableReason(
                CategoryMenuAvailability.Category.PLAYER, 14, fullyAvailable()));
        assertThrows(NullPointerException.class, () ->
                CategoryMenuAvailability.unavailableReason(null, 10, fullyAvailable()));
        assertThrows(NullPointerException.class, () ->
                CategoryMenuAvailability.unavailableReason(CategoryMenuAvailability.Category.PLAYER, 10, null));
    }
}
