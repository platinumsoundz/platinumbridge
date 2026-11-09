package com.platinum.core.admin;

import java.util.Objects;
import java.util.function.Predicate;

/**
 * A deliberately registered setting that may be changed by Developer Mode.
 * Arbitrary configuration paths are never accepted.
 */
public record SettingDefinition<T>(
        String id,
        Class<T> type,
        T defaultValue,
        Predicate<T> validator,
        boolean confirmationRequired,
        String description
) {
    public SettingDefinition {
        id = normalize(id);
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(validator, "validator");
        description = Objects.requireNonNullElse(description, "");
        if (defaultValue != null && !type.isInstance(defaultValue)) {
            throw new IllegalArgumentException("Default value does not match setting type.");
        }
        if (defaultValue != null && !validator.test(defaultValue)) {
            throw new IllegalArgumentException("Default value fails validation.");
        }
    }

    private static String normalize(String value) {
        String normalized = Objects.requireNonNull(value, "id").trim()
                .toLowerCase(java.util.Locale.ROOT);
        if (!normalized.matches("[a-z0-9][a-z0-9._-]*")) {
            throw new IllegalArgumentException("Invalid setting ID: " + value);
        }
        return normalized;
    }
}
