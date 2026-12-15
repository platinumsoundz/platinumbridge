package com.platinum.core.sleeve;

import com.platinum.core.content.ContentId;

import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Data-driven definition for one canon-approved Sleeve.
 *
 * Names, descriptions, modifiers, and abilities are supplied by approved
 * content data. No lore or power is inferred from the placeholder ID.
 */
public record SleeveDefinition(
        ContentId id,
        String displayName,
        String description,
        Map<String, Double> passiveModifiers,
        Set<String> activeAbilityIds,
        boolean canonApproved
) {
    public SleeveDefinition {
        Objects.requireNonNull(id, "id");
        if (!SleeveIds.isCanonicalSleeve(id)) {
            throw new IllegalArgumentException("Not one of the five canonical Sleeve IDs: " + id);
        }
        displayName = requireText(displayName, "displayName");
        description = Objects.requireNonNull(description, "description").trim();
        passiveModifiers = Map.copyOf(new TreeMap<>(
                Objects.requireNonNull(passiveModifiers, "passiveModifiers")));
        passiveModifiers.forEach((key, value) -> {
            if (key == null || !key.matches("[a-z0-9][a-z0-9._-]*")
                    || value == null || !Double.isFinite(value)) {
                throw new IllegalArgumentException("Invalid passive modifier: " + key);
            }
        });
        activeAbilityIds = Set.copyOf(new TreeSet<>(
                Objects.requireNonNull(activeAbilityIds, "activeAbilityIds")));
        activeAbilityIds.forEach(abilityId -> {
            if (abilityId == null || !abilityId.matches("[a-z0-9][a-z0-9._-]*")) {
                throw new IllegalArgumentException("Invalid active ability ID: " + abilityId);
            }
        });
    }

    private static String requireText(String value, String field) {
        Objects.requireNonNull(value, field);
        String normalized = value.trim();
        if (normalized.isEmpty()) {
            throw new IllegalArgumentException(field + " cannot be blank");
        }
        return normalized;
    }
}
