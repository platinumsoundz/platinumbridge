package com.platinum.core.explorer;

import org.bukkit.configuration.ConfigurationSection;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Loads a small, explicit landmark catalogue from configuration. */
public final class AtlasLandmarkCatalog {
    public static final int MAXIMUM_LANDMARKS = 500;
    private final List<AtlasLandmark> landmarks;

    private AtlasLandmarkCatalog(List<AtlasLandmark> landmarks) {
        this.landmarks = List.copyOf(landmarks);
    }

    public static AtlasLandmarkCatalog load(ConfigurationSection section) {
        if (section == null) return new AtlasLandmarkCatalog(List.of());
        List<Map<?, ?>> configured = section.getMapList("landmarks");
        if (configured.size() > MAXIMUM_LANDMARKS) {
            throw new IllegalArgumentException("Atlas landmark catalogue exceeds " + MAXIMUM_LANDMARKS + " entries.");
        }
        List<AtlasLandmark> loaded = new ArrayList<>();
        java.util.Set<String> identifiers = new java.util.HashSet<>();
        for (Map<?, ?> entry : configured) {
            try {
                AtlasLandmark landmark = new AtlasLandmark(
                        string(entry, "world"),
                        stringOr(entry, "profile", "platinum"),
                        string(entry, "id"),
                        stringOr(entry, "name", string(entry, "id")),
                        number(entry, "x"), number(entry, "y"), number(entry, "z"),
                        numberOr(entry, "radius", 8.0));
                String key = landmark.worldName().toLowerCase(java.util.Locale.ROOT) + "|"
                        + landmark.profileId().toLowerCase(java.util.Locale.ROOT) + "|"
                        + landmark.discoveryId().toLowerCase(java.util.Locale.ROOT);
                if (!identifiers.add(key)) {
                    throw new IllegalArgumentException("Duplicate landmark ID for the same world/profile: "
                            + landmark.discoveryId());
                }
                loaded.add(landmark);
            } catch (RuntimeException invalid) {
                throw new IllegalArgumentException("Invalid Atlas landmark entry " + loaded.size()
                        + ": " + invalid.getMessage(), invalid);
            }
        }
        return new AtlasLandmarkCatalog(loaded);
    }

    public List<AtlasLandmark> inWorld(String worldName, String profileId) {
        return landmarks.stream()
                .filter(item -> item.worldName().equalsIgnoreCase(worldName)
                        && item.profileId().equalsIgnoreCase(profileId))
                .toList();
    }

    public List<AtlasLandmark> landmarks() { return landmarks; }\n\n    public int size() { return landmarks.size(); }

    private static String string(Map<?, ?> entry, String key) {
        Object value = entry.get(key);
        if (!(value instanceof String text) || text.isBlank()) {
            throw new IllegalArgumentException("'" + key + "' must be non-empty text.");
        }
        return text;
    }

    private static String stringOr(Map<?, ?> entry, String key, String fallback) {
        Object value = entry.get(key);
        return value instanceof String text && !text.isBlank() ? text : fallback;
    }

    private static double number(Map<?, ?> entry, String key) {
        Object value = entry.get(key);
        if (!(value instanceof Number number)) throw new IllegalArgumentException("'" + key + "' must be numeric.");
        return number.doubleValue();
    }

    private static double numberOr(Map<?, ?> entry, String key, double fallback) {
        Object value = entry.get(key);
        return value instanceof Number number ? number.doubleValue() : fallback;
    }
}
