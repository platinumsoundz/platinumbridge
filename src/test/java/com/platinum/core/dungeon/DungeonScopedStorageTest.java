package com.platinum.core.dungeon;

import com.platinum.core.quest.PlayerChallengeGovernance;
import com.platinum.core.setup.TestModeStorageScope;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class DungeonScopedStorageTest {
    @TempDir Path directory;

    @Test
    void runHistoryReturnAnchorsAndChallengeGovernanceAreSessionScoped() throws Exception {
        UUID owner = UUID.randomUUID();
        TestModeStorageScope firstScope = TestModeStorageScope.test(UUID.randomUUID());
        TestModeStorageScope secondScope = TestModeStorageScope.test(UUID.randomUUID());

        DungeonRunCoordinator coordinator = new DungeonRunCoordinator();
        String runId = "dungeon-" + UUID.randomUUID().toString().replace("-", "");
        var run = coordinator.create(runId, "forgotten-crypt", owner, 3,
                1_800_000_000_000L, 120_000L);
        assertNotNull(run);
        DungeonRunStore liveRuns = new DungeonRunStore(directory);
        DungeonRunStore firstRuns = new DungeonRunStore(directory, firstScope);
        DungeonRunStore secondRuns = new DungeonRunStore(directory, secondScope);
        liveRuns.save(List.of());
        firstRuns.save(List.of(run));
        assertTrue(liveRuns.load().isEmpty());
        assertEquals(1, firstRuns.load().size());
        assertTrue(secondRuns.load().isEmpty());

        DungeonInstanceReturnStore liveReturns = new DungeonInstanceReturnStore(directory);
        DungeonInstanceReturnStore firstReturns = new DungeonInstanceReturnStore(directory, firstScope);
        DungeonInstanceReturnStore secondReturns = new DungeonInstanceReturnStore(directory, secondScope);
        liveReturns.load();
        firstReturns.load();
        secondReturns.load();
        firstReturns.put(new DungeonInstanceReturnStore.ReturnPoint(owner, run.id(), "lease-one-123",
                UUID.randomUUID(), "world", 1.0D, 64.0D, 2.0D, 0.0F, 0.0F));
        assertTrue(liveReturns.snapshots().isEmpty());
        assertEquals(1, firstReturns.snapshots().size());
        assertTrue(secondReturns.snapshots().isEmpty());

        PlayerChallengeGovernance liveChallenges = new PlayerChallengeGovernance(directory);
        PlayerChallengeGovernance firstChallenges = new PlayerChallengeGovernance(directory, firstScope);
        PlayerChallengeGovernance secondChallenges = new PlayerChallengeGovernance(directory, secondScope);
        assertNotNull(firstChallenges.submit(owner, "Test challenge", "Collect a small amount of wood",
                "gather_wood", "daily", 1, 1, 1_800_000_000_000L));
        assertTrue(liveChallenges.snapshots().isEmpty());
        assertEquals(1, firstChallenges.snapshots().size());
        assertTrue(secondChallenges.snapshots().isEmpty());

        Path namespace = directory.resolve(firstScope.namespaceSegment()).resolve("dungeons");
        assertTrue(Files.exists(namespace.resolve("runs.yml")));
        assertTrue(Files.exists(namespace.resolve("return-points.yml")));
        assertTrue(Files.exists(namespace.resolve("player-challenges.yml")));
    }
}
