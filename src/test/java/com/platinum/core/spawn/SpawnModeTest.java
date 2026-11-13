package com.platinum.core.spawn;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SpawnModeTest {
    @Test
    void defaultsToVanillaWorldSpawnForMissingOrInvalidValues() {
        assertEquals(SpawnMode.WORLD_SPAWN, SpawnMode.fromConfig(null));
        assertEquals(SpawnMode.WORLD_SPAWN, SpawnMode.fromConfig(""));
        assertEquals(SpawnMode.WORLD_SPAWN, SpawnMode.fromConfig("unknown"));
    }

    @Test
    void parsesConfiguredModesWithoutCaseSensitivity() {
        assertEquals(SpawnMode.CUSTOM, SpawnMode.fromConfig("custom"));
        assertEquals(SpawnMode.VILLAGE_HUB, SpawnMode.fromConfig(" village_hub "));
        assertEquals(SpawnMode.WORLD_SPAWN, SpawnMode.fromConfig("WORLD_SPAWN"));
    }

    @Test
    void onlyNewPlayersInConfiguredModesReceiveFirstJoinRouting() {
        assertFalse(SpawnMode.WORLD_SPAWN.shouldRouteFirstJoin(false));
        assertFalse(SpawnMode.CUSTOM.shouldRouteFirstJoin(true));
        assertFalse(SpawnMode.VILLAGE_HUB.shouldRouteFirstJoin(true));
        assertTrue(SpawnMode.CUSTOM.shouldRouteFirstJoin(false));
        assertTrue(SpawnMode.VILLAGE_HUB.shouldRouteFirstJoin(false));
    }

    @Test
    void onlyConfiguredModesOverrideRespawnLocation() {
        assertFalse(SpawnMode.WORLD_SPAWN.shouldOverrideRespawn());
        assertTrue(SpawnMode.CUSTOM.shouldOverrideRespawn());
        assertTrue(SpawnMode.VILLAGE_HUB.shouldOverrideRespawn());
    }

    @Test
    void onlyCustomAndVillageHubUseTheSavedArrivalLocation() {
        assertFalse(SpawnMode.WORLD_SPAWN.usesConfiguredLocation());
        assertTrue(SpawnMode.CUSTOM.usesConfiguredLocation());
        assertTrue(SpawnMode.VILLAGE_HUB.usesConfiguredLocation());
    }
}
