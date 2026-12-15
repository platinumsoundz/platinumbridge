package com.platinum.core.world;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Resolves a loaded world's configured profile without mutating world state.
 *
 * Unassigned worlds use the explicitly configured fallback profile. The
 * registry never guesses a profile from a world's name or environment.
 */
public final class WorldProfileRegistry {

    private final Map<String, WorldProfile> profiles;
    private final Map<String, String> assignments;
    private final WorldProfile fallbackProfile;

    public WorldProfileRegistry(Collection<WorldProfile> profiles,
                                Map<String, String> worldAssignments,
                                String fallbackProfileId) {
        Objects.requireNonNull(profiles, "profiles");
        Objects.requireNonNull(worldAssignments, "worldAssignments");

        Map<String, WorldProfile> profileIndex = new LinkedHashMap<>();
        for (WorldProfile profile : profiles) {
            WorldProfile value = Objects.requireNonNull(profile, "profile");
            if (profileIndex.putIfAbsent(value.id(), value) != null) {
                throw new IllegalArgumentException("Duplicate world profile: " + value.id());
            }
        }
        String fallbackId = WorldProfile.normalizeId(fallbackProfileId, "fallback profile id");
        WorldProfile fallback = profileIndex.get(fallbackId);
        if (fallback == null) {
            throw new IllegalArgumentException("Unknown fallback world profile: " + fallbackId);
        }

        Map<String, String> normalizedAssignments = new LinkedHashMap<>();
        for (Map.Entry<String, String> entry : worldAssignments.entrySet()) {
            String worldId = normalizeWorldId(entry.getKey());
            String profileId = WorldProfile.normalizeId(entry.getValue(), "assigned profile id");
            if (!profileIndex.containsKey(profileId)) {
                throw new IllegalArgumentException("World '" + entry.getKey()
                        + "' references unknown profile '" + profileId + "'.");
            }
            if (normalizedAssignments.putIfAbsent(worldId, profileId) != null) {
                throw new IllegalArgumentException("Duplicate world assignment: " + entry.getKey());
            }
        }

        this.profiles = Collections.unmodifiableMap(profileIndex);
        this.assignments = Collections.unmodifiableMap(normalizedAssignments);
        this.fallbackProfile = fallback;
    }

    public WorldProfile profileForWorld(String worldName) {
        String worldId = normalizeWorldId(worldName);
        String profileId = assignments.get(worldId);
        return profileId == null ? fallbackProfile : profiles.get(profileId);
    }

    public Map<String, WorldProfile> profiles() {
        return profiles;
    }

    public Map<String, String> assignments() {
        return assignments;
    }

    public WorldProfile fallbackProfile() {
        return fallbackProfile;
    }

    static String normalizeWorldId(String value) {
        String normalized = Objects.requireNonNull(value, "world name").trim().toLowerCase(Locale.ROOT);
        if (normalized.isEmpty() || normalized.length() > 128) {
            throw new IllegalArgumentException("World name must contain 1-128 characters.");
        }
        return normalized;
    }
}
