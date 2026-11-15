package com.platinum.command;

import java.util.ArrayList;
import java.util.List;

/** Pure command-discovery rules; handlers remain responsible for authorization. */
final class CommandSuggestionRules {
    private CommandSuggestionRules() { }

    static List<String> platinumRoots(boolean adminPanel, boolean developerTools,
                                      boolean diagnostics, boolean moderatorReports,
                                      boolean adminEvents, boolean populationDebug,
                                      boolean populationSpawn) {
        List<String> candidates = new ArrayList<>(List.of(
                "help", "menu", "balance", "pay", "progress", "xp", "level",
                "skills", "abilities", "ability", "companions", "onboarding",
                "profile", "market", "guildbank", "trade", "survival"));
        if (adminPanel) candidates.addAll(List.of(
                "admin", "config", "setup", "health", "modules", "platform",
                "economy", "money", "shop", "rewards", "challenge",
                "recovery", "dungeon-recovery", "world"));
        if (adminEvents) candidates.add("event");
        if (moderatorReports || adminPanel) candidates.add("moderate");
        if (developerTools) candidates.addAll(List.of(
                "debug", "plugins", "setting", "confirm", "cancel", "tester"));
        if (diagnostics) candidates.addAll(List.of("diagnostics", "performance"));
        if (populationDebug || populationSpawn) candidates.add("population");
        return candidates.stream().distinct().toList();
    }

    static List<String> filter(String prefix, List<String> candidates) {
        String normalized = prefix == null ? "" : prefix.toLowerCase(java.util.Locale.ROOT);
        return candidates.stream().filter(value ->
                value.toLowerCase(java.util.Locale.ROOT).startsWith(normalized)).toList();
    }
}
