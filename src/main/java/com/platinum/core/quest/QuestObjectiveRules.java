package com.platinum.core.quest;

import java.util.Locale;
import java.util.Set;

/** Shared validation and bounded progress arithmetic for every quest/activity objective. */
public final class QuestObjectiveRules {
    public static final long MAXIMUM_TARGET = 1_000_000L;
    public static final long MAXIMUM_INCREMENT = 10_000L;
    private static final Set<String> OBJECTIVES = Set.of(
            "gather_wood", "monster_hunter", "angler", "mine_ore", "craft_item",
            "explore_biome", "complete_dungeon", "event_participant", "boss_hunter", "deliver_item",
            "survive_night", "interact_npc", "discover_structure", "discover_landmark", "archaeology", "archery_hit", "target_hit", "complete_parkour", "complete_puzzle", "complete_race");

    private QuestObjectiveRules() { }

    public static String normalize(String objective) {
        if (objective == null) return "";
        return objective.trim().toLowerCase(Locale.ROOT);
    }

    public static boolean isSupported(String objective) {
        return OBJECTIVES.contains(normalize(objective));
    }

    /** Maps an activity objective to the matching one-time quest ID. */
    public static String questIdForObjective(String objective) {
        String normalized = normalize(objective);
        return switch (normalized) {
            case "discover_structure" -> "treasure_hunter";
            default -> normalized;
        };
    }

    public static long nextProgress(long current, long target, long increment) {
        if (target < 1L || target > MAXIMUM_TARGET || increment < 0L
                || increment > MAXIMUM_INCREMENT) {
            throw new IllegalArgumentException("Invalid objective progress bounds.");
        }
        long safeCurrent = Math.max(0L, Math.min(target, current));
        if (safeCurrent >= target || increment == 0L) return safeCurrent;
        return safeCurrent + Math.min(increment, target - safeCurrent);
    }

    public static boolean completed(long progress, long target) {
        return target >= 1L && target <= MAXIMUM_TARGET && progress >= target;
    }
}
