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
    void dueRespawnPageIsBoundedAndLeavesLaterDueRecordsForNextPass() throws Exception {
        PopulationNpcDirectory npcs = new PopulationNpcDirectory(
                new PopulationNpcRepository(directory, Logger.getLogger("population-life-directory-page-test")));
        npcs.load();
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();
        npcs.register(new PopulationNpcIdentity(first, PopulationNpcIdentity.Role.HOSTILE,
                "raiders", "Raider One", new PopulationNpcIdentity.Home("minecraft:overworld", 0, 64, 0)));
        npcs.register(new PopulationNpcIdentity(second, PopulationNpcIdentity.Role.HOSTILE,
                "raiders", "Raider Two", new PopulationNpcIdentity.Home("minecraft:overworld", 4, 64, 0)));
        PopulationNpcLifeDirectory life = new PopulationNpcLifeDirectory(
                new PopulationNpcLifeRepository(directory, Logger.getLogger("population-life-directory-page-test")), npcs);
        life.load();
        long now = 1_800_000_000_000L;
        life.markDefeated(first, now, 1_000L, "minecraft:overworld", 0, 64, 0, "Test");
        life.markDefeated(second, now, 1_000L, "minecraft:overworld", 4, 64, 0, "Test");

        var firstPage = life.dueRespawns(now + 1_000L, 1);
        assertEquals(1, firstPage.size());
        var secondPage = life.dueRespawns(now + 1_000L, 1);
        assertEquals(1, secondPage.size());
        assertNotEquals(firstPage.keySet().iterator().next(), secondPage.keySet().iterator().next());
        var remaining = life.dueRespawns(now + 1_000L, 10);
        assertEquals(2, remaining.size());
        assertThrows(IllegalArgumentException.class, () -> life.dueRespawns(now, 0));
    }

    @Test
    void uncertainSpawnAttemptsAreVisibleForLoadedEntityRecovery() throws Exception {
        PopulationNpcDirectory npcs = new PopulationNpcDirectory(
                new PopulationNpcRepository(directory, Logger.getLogger("population-life-review-test")));
        npcs.load();
        UUID npcId = UUID.randomUUID();
        npcs.register(new PopulationNpcIdentity(npcId, PopulationNpcIdentity.Role.HOSTILE,
                "raiders", "Raider", new PopulationNpcIdentity.Home("minecraft:overworld", 0, 64, 0)));
        PopulationNpcLifeDirectory life = new PopulationNpcLifeDirectory(
                new PopulationNpcLifeRepository(directory, Logger.getLogger("population-life-review-test")), npcs);
        life.load();
        long now = 1_800_000_000_000L;
        life.markDefeated(npcId, now, 1_000L, "minecraft:overworld", 0, 64, 0, "Test");
        life.requireReview(npcId, now + 1_000L);

        assertEquals(PopulationNpcLifeState.Status.RECOVERY_REVIEW, life.status(npcId));
        assertTrue(life.recoveryReviews(10).containsKey(npcId));
        life.markActive(npcId, now + 2_000L);
        assertTrue(life.recoveryReviews(10).isEmpty());
    }

    @Test
    void initialSpawnIntentIsPersistedBeforeEntityCreation() throws Exception {
        PopulationNpcDirectory npcs = new PopulationNpcDirectory(
                new PopulationNpcRepository(directory, Logger.getLogger("population-life-spawn-intent-test")));
        npcs.load();
        UUID npcId = UUID.randomUUID();
        npcs.register(new PopulationNpcIdentity(npcId, PopulationNpcIdentity.Role.FRIENDLY,
                "town", "Guide", new PopulationNpcIdentity.Home("minecraft:overworld", 4, 64, 4)));
        PopulationNpcLifeDirectory life = new PopulationNpcLifeDirectory(
                new PopulationNpcLifeRepository(directory, Logger.getLogger("population-life-spawn-intent-test")), npcs);
        life.load();

        var intent = life.beginSpawnAttempt(npcId, 1_800_000_000_000L,
                "minecraft:overworld", 4, 64, 4);

        assertEquals(PopulationNpcLifeState.Status.RECOVERY_REVIEW, intent.status());
        assertEquals(PopulationNpcLifeState.Status.RECOVERY_REVIEW, life.status(npcId));
        assertThrows(IllegalStateException.class, () -> life.beginSpawnAttempt(npcId,
                1_800_000_000_001L, "minecraft:overworld", 4, 64, 4));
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
