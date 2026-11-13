package com.platinum.core.population;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class PopulationNpcLifeDirectoryTest {
    @TempDir Path directory;

    @Test
    void persistsDefeatAndOnlyReturnsDuePendingRecords() throws Exception {
        PopulationNpcDirectory npcs = new PopulationNpcDirectory(
                new PopulationNpcRepository(directory, Logger.getLogger("population-life-directory-test")));
        npcs.load();
        UUID npcId = UUID.randomUUID();
        npcs.register(new PopulationNpcIdentity(npcId, PopulationNpcIdentity.Role.HOSTILE,
                "raiders", "Raider", new PopulationNpcIdentity.Home("minecraft:overworld", 0, 64, 0)));
        PopulationNpcLifeDirectory life = new PopulationNpcLifeDirectory(
                new PopulationNpcLifeRepository(directory, Logger.getLogger("population-life-directory-test")), npcs);
        life.load();
        long now = 1_800_000_000_000L;

        PopulationNpcLifeState state = life.markDefeated(npcId, now, 60_000L,
                "minecraft:overworld", 2, 64, 3, "Killed by Player");

        assertEquals(PopulationNpcLifeState.Status.RESPAWN_PENDING, life.status(npcId));
        assertTrue(life.dueRespawns(now + 60_000L).containsKey(npcId));
        assertEquals(state, life.find(npcId).orElseThrow());
    }

    @Test
    void refusesLifeStateForUnknownNpc() throws Exception {
        PopulationNpcDirectory npcs = new PopulationNpcDirectory(
                new PopulationNpcRepository(directory, Logger.getLogger("population-life-directory-test")));
        npcs.load();
        PopulationNpcLifeDirectory life = new PopulationNpcLifeDirectory(
                new PopulationNpcLifeRepository(directory, Logger.getLogger("population-life-directory-test")), npcs);
        life.load();

        assertThrows(IllegalArgumentException.class, () -> life.markDefeated(UUID.randomUUID(),
                1_800_000_000_000L, 1_000L, "minecraft:overworld", 0, 64, 0, "Unknown"));
    }
}
