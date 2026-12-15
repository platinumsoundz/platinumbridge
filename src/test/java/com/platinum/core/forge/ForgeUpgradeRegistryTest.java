package com.platinum.core.forge;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ForgeUpgradeRegistryTest {

    private ForgeUpgradeDefinition definition(String id, String path, int from, boolean enabled) {
        return new ForgeUpgradeDefinition(id, path, from, from + 1,
                "Test Upgrade", ForgeUpgradeDefinition.Category.TOOL,
                ForgeUpgradeDefinition.Rarity.UNCOMMON, "mining", 3,
                new BigDecimal("125.00"), 0L, Map.of("IRON_INGOT", 2), enabled);
    }

    @Test
    void registersAndFindsTheNextStepInAnUpgradePath() {
        ForgeUpgradeRegistry registry = new ForgeUpgradeRegistry();
        ForgeUpgradeDefinition first = definition("pickaxe_reinforced", "wooden_pickaxe", 0, true);
        registry.register(first);

        assertEquals(first, registry.find("pickaxe_reinforced").orElseThrow());
        assertEquals(first, registry.next("wooden_pickaxe", 0).orElseThrow());
        assertTrue(registry.next("wooden_pickaxe", 1).isEmpty());
        assertEquals(1, registry.enabledUpgrades().size());
    }

    @Test
    void preventsDuplicateIdsAndAmbiguousPathTransitions() {
        ForgeUpgradeRegistry registry = new ForgeUpgradeRegistry();
        registry.register(definition("upgrade_one", "path_one", 0, true));

        assertThrows(IllegalArgumentException.class,
                () -> registry.register(definition("upgrade_one", "path_two", 0, true)));
        assertThrows(IllegalArgumentException.class,
                () -> registry.register(definition("upgrade_two", "path_one", 0, true)));
    }

    @Test
    void validatesTierStepsCostsAndIngredients() {
        assertThrows(IllegalArgumentException.class, () -> new ForgeUpgradeDefinition(
                "bad_step", "path", 0, 2, "Bad", ForgeUpgradeDefinition.Category.TOOL,
                ForgeUpgradeDefinition.Rarity.COMMON, "", 0, BigDecimal.ZERO, 0,
                Map.of("STICK", 1), false));
        assertThrows(IllegalArgumentException.class, () -> new ForgeUpgradeDefinition(
                "bad_cost", "path", 0, 1, "Bad", ForgeUpgradeDefinition.Category.TOOL,
                ForgeUpgradeDefinition.Rarity.COMMON, "", 0, new BigDecimal("1.001"), 0,
                Map.of("STICK", 1), false));
        assertThrows(IllegalArgumentException.class, () -> new ForgeUpgradeDefinition(
                "bad_ingredient", "path", 0, 1, "Bad", ForgeUpgradeDefinition.Category.TOOL,
                ForgeUpgradeDefinition.Rarity.COMMON, "", 0, BigDecimal.ZERO, 0,
                Map.of("STICK", 0), false));
    }

    @Test
    void rejectsTierOverflowNegativeCostsAndMissingIngredients() {
        assertThrows(IllegalArgumentException.class, () -> new ForgeUpgradeDefinition(
                "overflow", "path", Integer.MAX_VALUE, Integer.MIN_VALUE, "Overflow",
                ForgeUpgradeDefinition.Category.TOOL, ForgeUpgradeDefinition.Rarity.COMMON,
                "", 0, BigDecimal.ZERO, 0, Map.of("STICK", 1), false));
        assertThrows(IllegalArgumentException.class, () -> new ForgeUpgradeDefinition(
                "negative_currency", "path", 0, 1, "Bad",
                ForgeUpgradeDefinition.Category.TOOL, ForgeUpgradeDefinition.Rarity.COMMON,
                "", 0, new BigDecimal("-0.01"), 0, Map.of("STICK", 1), false));
        assertThrows(IllegalArgumentException.class, () -> new ForgeUpgradeDefinition(
                "negative_xp", "path", 0, 1, "Bad",
                ForgeUpgradeDefinition.Category.TOOL, ForgeUpgradeDefinition.Rarity.COMMON,
                "", 0, BigDecimal.ZERO, -1, Map.of("STICK", 1), false));
        assertThrows(IllegalArgumentException.class, () -> new ForgeUpgradeDefinition(
                "no_ingredients", "path", 0, 1, "Bad",
                ForgeUpgradeDefinition.Category.TOOL, ForgeUpgradeDefinition.Rarity.COMMON,
                "", 0, BigDecimal.ZERO, 0, Map.of(), false));
    }

    @Test
    void keepsIngredientRequirementsImmutable() {
        ForgeUpgradeDefinition upgrade = definition("upgrade", "path", 0, false);
        assertThrows(UnsupportedOperationException.class,
                () -> upgrade.ingredients().put("DIAMOND", 1));
    }
}
