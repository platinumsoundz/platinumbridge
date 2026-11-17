package com.platinum.core.quest;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

/** Bounded, deterministic quest-chain prerequisites shared by UI and acceptance checks. */
public final class QuestPrerequisiteRules {
    private static final Map<String, Set<String>> PREREQUISITES = Map.of(
            "archaeology", Set.of("explore_biome"),
            "treasure_hunter", Set.of("archaeology"),
            "complete_dungeon", Set.of("treasure_hunter"));

    private static final Map<String, String> DISPLAY_NAMES = Map.of(
            "explore_biome", "Far and Wide",
            "archaeology", "Careful Excavation",
            "treasure_hunter", "Buried Secrets",
            "complete_dungeon", "Dungeon Delver");

    private QuestPrerequisiteRules() { }

    public static String displayName(String questId) {
        if (questId == null || questId.isBlank()) return "Unknown quest";
        String normalized = questId.trim().toLowerCase(java.util.Locale.ROOT);
        return DISPLAY_NAMES.getOrDefault(normalized,
                normalized.replace('_', ' ').replace('-', ' '));
    }

    public static List<String> prerequisites(String questId) {
        if (questId == null) return List.of();
        return PREREQUISITES.getOrDefault(questId.trim().toLowerCase(java.util.Locale.ROOT), Set.of())
                .stream().sorted().toList();
    }

    public static boolean isAvailable(String questId, Predicate<String> completed) {
        if (questId == null || completed == null) return false;
        return prerequisites(questId).stream().allMatch(completed);
    }
}
