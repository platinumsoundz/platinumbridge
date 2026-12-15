package com.platinum.core.vehicle;

import com.platinum.core.content.ContentId;

import java.util.Objects;

/** Server-owned description of a supported garage vehicle type. */
public record VehicleDefinition(ContentId contentId, String entityType, boolean railBound,
                                int passengerLimit, String displayName) {
    public VehicleDefinition {
        Objects.requireNonNull(contentId, "contentId");
        Objects.requireNonNull(entityType, "entityType");
        Objects.requireNonNull(displayName, "displayName");
        if (!contentId.namespace().equals("platinum") || !contentId.value().startsWith("vehicle/")) {
            throw new IllegalArgumentException("Vehicle content IDs must use the platinum:vehicle namespace.");
        }
        if (!entityType.matches("[A-Z0-9_]+")) {
            throw new IllegalArgumentException("Vehicle entity type must be a canonical Bukkit type name.");
        }
        if (passengerLimit < 1 || passengerLimit > 8) {
            throw new IllegalArgumentException("Vehicle passenger limit must be between 1 and 8.");
        }
        if (displayName.isBlank() || displayName.length() > 48) {
            throw new IllegalArgumentException("Vehicle display name must contain 1–48 characters.");
        }
    }
}
