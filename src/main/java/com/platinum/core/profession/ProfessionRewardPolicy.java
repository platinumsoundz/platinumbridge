package com.platinum.core.profession;

/** Pure anti-farm rules shared by the profession event bridge and its regression tests. */
public final class ProfessionRewardPolicy {
    private ProfessionRewardPolicy() { }

    public static boolean shouldAwardHostileKill(
            boolean hostileMonster, boolean hasPlayerKiller, boolean spawnerSpawned) {
        return hostileMonster && hasPlayerKiller && !spawnerSpawned;
    }

    public static boolean shouldAwardBlockBreak(boolean markedNonNatural) {
        return !markedNonNatural;
    }
}
