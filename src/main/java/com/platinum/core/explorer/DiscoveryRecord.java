package com.platinum.core.explorer;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Immutable record for one first-discovered Atlas point. */
public record DiscoveryRecord(
        String worldName,
        String profileId,
        String discoveryId,
        UUID discoveredBy,
        Instant discoveredAt) {
    public DiscoveryRecord {
        worldName = requireText(worldName, "worldName");
        profileId = requireText(profileId, "profileId");
        discoveryId = requireText(discoveryId, "discoveryId");
        Objects.requireNonNull(discoveredBy, "discoveredBy");
        Objects.requireNonNull(discoveredAt, "discoveredAt");
    }

    private static String requireText(String value, String field) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(field + " is required.");
        return value.trim();
    }

    String key() {
        return worldName.toLowerCase(java.util.Locale.ROOT) + "|"
                + profileId.toLowerCase(java.util.Locale.ROOT) + "|"
                + discoveryId.toLowerCase(java.util.Locale.ROOT) + "|" + discoveredBy;
    }
}
