package com.platinum.core.quest;

import java.util.Objects;

/** Matching rules for challenge progress that shares an objective with a unique-activity transaction. */
public final class QuestChallengeProgressRules {
    private QuestChallengeProgressRules() { }

    public static boolean shouldAdvance(String challengeId, String challengeObjective,
                                        String objective, String excludedChallengeId) {
        return challengeId != null && !challengeId.isBlank()
                && Objects.equals(challengeObjective, objective)
                && !challengeId.equals(excludedChallengeId);
    }
}
