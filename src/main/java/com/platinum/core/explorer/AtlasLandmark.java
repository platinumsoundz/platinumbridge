package com.platinum.core.explorer;

import java.util.Objects;

/** Explicitly configured landmark point; no world or chunk is loaded by this model. */
public record AtlasLandmark(String worldName, String profileId, String discoveryId,
                            String displayName, double x, double y, double z, double radius) {
    public AtlasLandmark {
        worldName = requireText(worldName, "worldName");
        profileId = requireText(profileId, "profileId");
        discoveryId = requireText(discoveryId, "discoveryId");
        displayName = requireText(displayName, "displayName");
        if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z)
                || !Double.isFinite(radius) || radius < 1.0 || radius > 64.0) {
            throw new IllegalArgumentException("Landmark coordinates and radius must be finite; radius must be 1–64.");
        }
    }

    private static String requireText(String value, String field) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(field + " is required.");
        return value.trim();
    }
}
