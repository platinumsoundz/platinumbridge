package com.platinum.core.world;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MobSpawnRewardPolicyTest {
    @Test
    void excludesAllPlayerControlledSpawnerOrigins() {
        assertTrue(MobSpawnRewardPolicy.suppressGameplayRewards("SPAWNER"));
        assertTrue(MobSpawnRewardPolicy.suppressGameplayRewards("SPAWNER_EGG"));
        assertTrue(MobSpawnRewardPolicy.suppressGameplayRewards("DISPENSE_EGG"));
        assertTrue(MobSpawnRewardPolicy.suppressGameplayRewards("TRIAL_SPAWNER"));
        assertTrue(MobSpawnRewardPolicy.suppressGameplayRewards(" trial_spawner "));
    }

    @Test
    void preservesNaturalAndOtherNonSpawnerSpawnReasons() {
        assertFalse(MobSpawnRewardPolicy.suppressGameplayRewards("NATURAL"));
        assertFalse(MobSpawnRewardPolicy.suppressGameplayRewards("CHUNK_GEN"));
        assertFalse(MobSpawnRewardPolicy.suppressGameplayRewards("REINFORCEMENTS"));
        assertFalse(MobSpawnRewardPolicy.suppressGameplayRewards(null));
        assertFalse(MobSpawnRewardPolicy.suppressGameplayRewards(""));
    }
}
