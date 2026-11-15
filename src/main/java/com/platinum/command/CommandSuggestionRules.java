package com.platinum.command;

import java.util.ArrayList;
import java.util.List;

/** Pure command-discovery rules; handlers remain responsible for authorization. */
final class CommandSuggestionRules {
    private CommandSuggestionRules() { }

    static List<String> platinumRoots(java.util.Set<String> capabilities) {
        List<String> candidates = new ArrayList<>(List.of(
                "help", "menu", "balance", "pay", "progress", "xp", "level",
                "skills", "abilities", "ability", "companions", "onboarding",
                "profile", "market", "guildbank", "trade", "survival", "challenge"));
        if (capabilities.contains("admin.panel")) candidates.addAll(List.of(
                "admin", "recovery", "dungeon-recovery", "world", "tester"));
        if (capabilities.contains("admin.config")) candidates.addAll(List.of("config", "setup"));
        if (capabilities.contains("admin.health")) candidates.add("health");
        if (capabilities.contains("admin.modules")) candidates.add("modules");
        if (capabilities.contains("admin.platform")) candidates.add("platform");
        if (capabilities.contains("admin.economy.manage")) candidates.add("money");
        if (capabilities.contains("admin.economy.reconcile")) candidates.add("economy");
        if (capabilities.contains("admin.shop.manage")) candidates.add("shop");
        if (capabilities.contains("admin.rewards")) candidates.add("rewards");
        if (capabilities.contains("admin.events.manage")) candidates.add("event");
        if (capabilities.contains("moderator.reports.review")) candidates.add("moderate");
        if (capabilities.contains("developer.tools")) candidates.add("debug");
        if (capabilities.contains("developer.settings")) candidates.addAll(List.of(
                "setting", "confirm", "cancel"));
        if (capabilities.contains("developer.diagnostics")) candidates.add("diagnostics");
        if (capabilities.contains("admin.plugins.inspect")) candidates.add("plugins");
        if (capabilities.contains("platinum.performance.notify")
                || capabilities.contains("admin.panel")
                || capabilities.contains("developer.tools")) candidates.add("performance");
        if (capabilities.contains("population.debug") || capabilities.contains("population.spawn")) {
            candidates.add("population");
        }
        return candidates.stream().distinct().toList();
    }

    static List<String> filter(String prefix, List<String> candidates) {
        String normalized = prefix == null ? "" : prefix.toLowerCase(java.util.Locale.ROOT);
        return candidates.stream().filter(value ->
                value.toLowerCase(java.util.Locale.ROOT).startsWith(normalized)).toList();
    }
}
