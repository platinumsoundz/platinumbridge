package com.platinum.core.forge;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collections;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/**
 * Immutable, data-driven definition for one step in an equipment upgrade path.
 * Definitions describe costs and gates; they do not themselves mutate items.
 */
public record ForgeUpgradeDefinition(
        String id,
        String pathId,
        int fromTier,
        int toTier,
        String displayName,
        Category category,
        Rarity rarity,
        String requiredSkill,
        int requiredSkillLevel,
        BigDecimal currencyCost,
        long experienceCost,
        Map<String, Integer> ingredients,
        boolean enabled
) {
    public enum Category { WEAPON, ARMOUR, TOOL, ACCESSORY, SURVIVAL }
    public enum Rarity { COMMON, UNCOMMON, RARE, EPIC, LEGENDARY, MYTHIC }

    public ForgeUpgradeDefinition {
        id = normalizeId(id, "id");
        pathId = normalizeId(pathId, "pathId");
        if (fromTier < 0 || fromTier == Integer.MAX_VALUE || toTier != fromTier + 1) {
            throw new IllegalArgumentException("Forge upgrades must advance exactly one non-negative tier.");
        }
        displayName = requireText(displayName, "displayName");
        category = Objects.requireNonNull(category, "category");
        rarity = Objects.requireNonNull(rarity, "rarity");
        requiredSkill = requiredSkill == null || requiredSkill.isBlank()
                ? "" : normalizeId(requiredSkill, "requiredSkill");
        if (requiredSkillLevel < 0 || experienceCost < 0) {
            throw new IllegalArgumentException("Skill level and experience cost cannot be negative.");
        }
        Objects.requireNonNull(currencyCost, "currencyCost");
        try {
            currencyCost = currencyCost.setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException exception) {
            throw new IllegalArgumentException("Currency cost may have at most two decimal places.", exception);
        }
        if (currencyCost.signum() < 0) {
            throw new IllegalArgumentException("Currency cost cannot be negative.");
        }

        TreeMap<String, Integer> normalizedIngredients = new TreeMap<>();
        if (ingredients != null) {
            ingredients.forEach((material, amount) -> {
                String key = Objects.requireNonNull(material, "ingredient material")
                        .trim().toUpperCase(Locale.ROOT);
                if (!key.matches("[A-Z0-9_]+")) {
                    throw new IllegalArgumentException("Invalid ingredient material: " + material);
                }
                if (amount == null || amount < 1) {
                    throw new IllegalArgumentException("Ingredient amounts must be positive.");
                }
                if (normalizedIngredients.putIfAbsent(key, amount) != null) {
                    throw new IllegalArgumentException("Duplicate ingredient material: " + key);
                }
            });
        }
        if (normalizedIngredients.isEmpty()) {
            throw new IllegalArgumentException("An upgrade must require at least one ingredient.");
        }
        ingredients = Collections.unmodifiableMap(normalizedIngredients);
    }

    private static String normalizeId(String value, String field) {
        String normalized = requireText(value, field).toLowerCase(Locale.ROOT);
        if (!normalized.matches("[a-z0-9][a-z0-9._-]*")) {
            throw new IllegalArgumentException("Invalid " + field + ": " + value);
        }
        return normalized;
    }

    private static String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " is required.");
        }
        return value.trim();
    }
}
