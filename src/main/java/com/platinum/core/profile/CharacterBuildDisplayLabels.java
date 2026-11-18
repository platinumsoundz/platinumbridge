package com.platinum.core.profile;

import java.util.Map;

/** Consistent player-facing names for the built-in character tree and attributes. */
public final class CharacterBuildDisplayLabels {
    private static final Map<String, String> NODES = Map.ofEntries(
            Map.entry("endurance", "Endurance"),
            Map.entry("fortitude", "Fortitude"),
            Map.entry("precision", "Precision"),
            Map.entry("efficient_miner", "Efficient Miner"),
            Map.entry("resourcefulness", "Resourcefulness"),
            Map.entry("trailblazer", "Trailblazer"),
            Map.entry("bulwark", "Bulwark"),
            Map.entry("duelist", "Duelist"),
            Map.entry("prospector", "Prospector"),
            Map.entry("wayfinder", "Wayfinder")
    );
    private static final Map<String, String> SPECIALISATIONS = Map.of(
            "vanguard", "Vanguard",
            "scout", "Scout",
            "artisan", "Artisan"
    );
    private static final Map<String, String> ATTRIBUTES = Map.of(
            "health", "Health",
            "stamina", "Stamina",
            "mining_speed", "Mining Speed",
            "gathering_yield", "Gathering Yield",
            "damage", "Damage",
            "defence", "Defence"
    );

    private CharacterBuildDisplayLabels() { }

    public static String nodeName(String id) { return display(NODES, id); }
    public static String specialisationName(String id) { return display(SPECIALISATIONS, id); }
    public static String attributeName(String id) { return display(ATTRIBUTES, id); }

    private static String display(Map<String, String> labels, String id) {
        if (id == null || id.isBlank()) return "Unknown";
        String normalized = id.trim().toLowerCase(java.util.Locale.ROOT);
        String known = labels.get(normalized);
        if (known != null) return known;
        String words = normalized.replace('_', ' ').replace('-', ' ');
        StringBuilder readable = new StringBuilder(words.length());
        boolean capitalizeNext = true;
        for (int index = 0; index < words.length(); index++) {
            char character = words.charAt(index);
            if (Character.isWhitespace(character)) {
                if (!readable.isEmpty()) {
                    readable.append(' ');
                    capitalizeNext = true;
                }
            } else {
                readable.append(capitalizeNext
                        ? Character.toUpperCase(character) : character);
                capitalizeNext = false;
            }
        }
        return readable.toString();
    }
}
