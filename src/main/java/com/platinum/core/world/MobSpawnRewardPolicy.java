package com.platinum.core.world;

import java.util.Set;

/** Shared anti-farm classification for mobs created by player-controlled spawners. */
public final class MobSpawnRewardPolicy {
    private static final Set<String> EXCLUDED_REASONS = Set.of(
            "SPAWNER", "SPAWNER_EGG", "DISPENSE_EGG", "TRIAL_SPAWNER");

    private MobSpawnRewardPolicy() { }

    /** These origins do not grant ordinary combat, profession, quest or equipment rewards. */
    public static boolean suppressGameplayRewards(String spawnReason) {
        return spawnReason != null
                && EXCLUDED_REASONS.contains(spawnReason.trim().toUpperCase(java.util.Locale.ROOT));
    }
}
