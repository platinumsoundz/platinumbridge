package com.platinum.core.quest;

/** Shared eligibility rules for quest, rotating challenge and guild objective progress. */
public final class QuestRewardPolicy {
    private QuestRewardPolicy() { }

    public static boolean shouldAdvanceMonsterObjective(
            boolean hostileMonster, boolean hasPlayerKiller, boolean spawnerSpawned) {
        return hostileMonster && hasPlayerKiller && !spawnerSpawned;
    }

    public static boolean shouldAdvanceBlockObjective(boolean markedNonNatural) {
        return !markedNonNatural;
    }
}
