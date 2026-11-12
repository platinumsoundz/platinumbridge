package com.platinum.core.explorer;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** A player-owned bookmark tied to one world and one world profile. */
public record AtlasWaypoint(String world, String profile, UUID playerId, String name,
                            double x, double y, double z, float yaw, float pitch,
                            Instant createdAt) {
    public AtlasWaypoint {
        world = requireText(world, "world");
        profile = requireText(profile, "profile");
        Objects.requireNonNull(playerId, "playerId");
        name = normalizeName(name);
        if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z)
                || !Float.isFinite(yaw) || !Float.isFinite(pitch)) {
            throw new IllegalArgumentException("Waypoint coordinates and rotation must be finite.");
        }
        Objects.requireNonNull(createdAt, "createdAt");
    }

    public static String normalizeName(String value) {
        if (value == null) throw new IllegalArgumentException("Waypoint name is required.");
        String name = value.trim().toLowerCase(java.util.Locale.ROOT);
        if (!name.matches("[a-z0-9_-]{1,24}")) {
            throw new IllegalArgumentException("Waypoint names must be 1–24 letters, numbers, underscores or hyphens.");
        }
        return name;
    }

    String key() {
        return world.toLowerCase(java.util.Locale.ROOT) + "|"
                + profile.toLowerCase(java.util.Locale.ROOT) + "|" + playerId + "|" + name;
    }

    private static String requireText(String value, String field) {
        if (value == null || value.isBlank() || value.length() > 128) {
            throw new IllegalArgumentException(field + " must contain 1–128 characters.");
        }
        return value.trim();
    }
}
