package com.platinum.core.quest;

import java.util.Locale;

/** Keeps rotating challenges hidden until their supporting gameplay feature is usable. */
public final class QuestChallengeAvailabilityRules {
    private QuestChallengeAvailabilityRules() { }

    public static boolean isAvailable(String objective, boolean dungeonEnabled,
                                      boolean parkourEnabled, boolean hasParkourCourses,
                                      boolean puzzleEnabled, boolean hasPuzzleCourses,
                                      boolean racingEnabled) {
        if (objective == null || objective.isBlank()) return false;
        return switch (objective.trim().toLowerCase(Locale.ROOT)) {
            case "complete_dungeon" -> dungeonEnabled;
            case "complete_parkour" -> parkourEnabled && hasParkourCourses;
            case "complete_puzzle" -> puzzleEnabled && hasPuzzleCourses;
            case "complete_race" -> racingEnabled;
            default -> QuestObjectiveRules.isSupported(objective);
        };
    }
}
