package com.platinum.core.world;

import java.util.Locale;
import java.util.Objects;

/** Immutable description of a world policy profile. */
public record WorldProfile(String id, Kind kind) {

    public WorldProfile {
        id = normalizeId(id, "profile id");
        kind = Objects.requireNonNull(kind, "kind");
    }

    public enum Kind {
        LEGACY,
        PLATINUM
    }

    static String normalizeId(String value, String label) {
        String normalized = Objects.requireNonNull(value, label).trim().toLowerCase(Locale.ROOT);
        if (!normalized.matches("[a-z0-9][a-z0-9._-]*")) {
            throw new IllegalArgumentException("Invalid " + label + ": " + value);
        }
        return normalized;
    }

    /** Player scope IDs accept canonical UUIDs as well as explicitly configured aliases. */
    static String normalizePlayerId(String value) {
        String normalized = Objects.requireNonNull(value, "player scope id").trim().toLowerCase(Locale.ROOT);
        try {
            return java.util.UUID.fromString(normalized).toString();
        } catch (IllegalArgumentException notUuid) {
            return normalizeId(normalized, "player scope id");
        }
    }
}
