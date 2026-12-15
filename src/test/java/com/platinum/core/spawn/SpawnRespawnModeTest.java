package com.platinum.core.spawn;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SpawnRespawnModeTest {
    @Test
    void preservesVanillaBedAndAnchorRespawnsByDefault() {
        assertEquals(SpawnRespawnMode.WORLD_DEFAULT, SpawnRespawnMode.fromConfig(null));
        assertEquals(SpawnRespawnMode.WORLD_DEFAULT, SpawnRespawnMode.fromConfig(""));
        assertEquals(SpawnRespawnMode.WORLD_DEFAULT, SpawnRespawnMode.fromConfig("invalid"));
        assertFalse(SpawnRespawnMode.WORLD_DEFAULT.usesConfiguredLocation());
    }

    @Test
    void serverSpawnRespawnMustBeExplicitlySelected() {
        assertEquals(SpawnRespawnMode.SERVER_SPAWN, SpawnRespawnMode.fromConfig("server_spawn"));
        assertTrue(SpawnRespawnMode.SERVER_SPAWN.usesConfiguredLocation());
    }
}
