package com.platinum.core.explorer;

import java.util.List;
import java.util.Locale;

/** Pure, permission-independent World Atlas command suggestion rules. */
final class AtlasCommandSuggestions {
    private AtlasCommandSuggestions() { }

    static List<String> rootActions() {
        return List.of("list", "waypoint");
    }

    static List<String> waypointActions() {
        return List.of("add", "list", "remove", "compass");
    }

    static List<String> filter(String prefix, List<String> candidates) {
        String normalized = prefix == null ? "" : prefix.toLowerCase(Locale.ROOT);
        return candidates.stream()
                .filter(candidate -> candidate.toLowerCase(Locale.ROOT).startsWith(normalized))
                .toList();
    }
}
