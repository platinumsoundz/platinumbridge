package com.platinum.core.dungeon;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class DungeonRunStoreTest {
    @TempDir Path temporaryDirectory;

    @Test void savesAndRestoresRunSnapshots() throws Exception {
        DungeonRunCoordinator coordinator = new DungeonRunCoordinator();
        UUID leader = UUID.randomUUID();
        var run = coordinator.create("stored-run", "crypt", leader, 3,
                1_000L, 600_000L, DungeonRunCoordinator.Access.PRIVATE);
        assertNotNull(run);
        DungeonRunStore store = new DungeonRunStore(temporaryDirectory);
        store.save(coordinator.allRuns());

        var loaded = store.load();
        assertEquals(1, loaded.size());
        assertEquals(run.id(), loaded.getFirst().id());
        assertEquals(DungeonRunCoordinator.Access.PRIVATE, loaded.getFirst().access());
        assertEquals(Set.of(leader), loaded.getFirst().participants());
    }

    @Test void fallsBackToValidatedBackupAndRepairsPrimary() throws Exception {
        DungeonRunCoordinator coordinator = new DungeonRunCoordinator();
        UUID leader = UUID.randomUUID();
        var first = coordinator.create("first-run", "crypt", leader, 2,
                1_000L, 600_000L);
        DungeonRunStore store = new DungeonRunStore(temporaryDirectory);
        store.save(coordinator.allRuns());

        var second = coordinator.create("second-run", "arena", leader, 3,
                2_000L, 600_000L);
        store.save(coordinator.allRuns());

        Path primary = temporaryDirectory.resolve("dungeons").resolve("runs.yml");
        Files.writeString(primary, "invalid: [yaml");
        var fallback = store.load();
        assertEquals(1, fallback.size());
        assertEquals(first.id(), fallback.getFirst().id());

        DungeonRunCoordinator recovered = new DungeonRunCoordinator();
        assertTrue(recovered.restoreInterrupted(fallback));
        store.save(recovered.allRuns());
        try (var files = Files.list(primary.getParent())) {
            assertTrue(files.anyMatch(path -> path.getFileName().toString().startsWith("runs.yml.corrupt-")));
        }
        assertEquals(DungeonRunCoordinator.State.INTERRUPTED,
                store.load().getFirst().state());
    }


    @Test
    void refusesBackupOnlySaveUntilValidatedHistoryIsLoaded() throws Exception {
        DungeonRunCoordinator coordinator = new DungeonRunCoordinator();
        UUID leader = UUID.randomUUID();
        coordinator.create("first-run", "crypt", leader, 2, 1_000L, 600_000L);
        DungeonRunStore writer = new DungeonRunStore(temporaryDirectory);
        writer.save(coordinator.allRuns());
        coordinator.create("second-run", "arena", leader, 3, 2_000L, 600_000L);
        writer.save(coordinator.allRuns());

        Path primary = temporaryDirectory.resolve("dungeons").resolve("runs.yml");
        Path backup = temporaryDirectory.resolve("dungeons").resolve("runs.yml.bak");
        String originalBackup = Files.readString(backup);
        Files.delete(primary);

        DungeonRunStore recovery = new DungeonRunStore(temporaryDirectory);
        assertThrows(IOException.class, () -> recovery.save(java.util.List.of()));
        assertEquals(originalBackup, Files.readString(backup));
        assertFalse(Files.exists(primary));

        var restored = recovery.load();
        assertEquals(1, restored.size());
        recovery.save(restored);
        assertTrue(Files.exists(primary));
        assertEquals(originalBackup, Files.readString(backup));
    }


    @Test
    void refusesToOverwriteCorruptRunPrimaryBeforeLoadingBackup() throws Exception {
        DungeonRunCoordinator coordinator = new DungeonRunCoordinator();
        UUID leader = UUID.randomUUID();
        coordinator.create("first-run", "crypt", leader, 2, 1_000L, 600_000L);
        DungeonRunStore writer = new DungeonRunStore(temporaryDirectory);
        writer.save(coordinator.allRuns());
        coordinator.create("second-run", "arena", leader, 3, 2_000L, 600_000L);
        writer.save(coordinator.allRuns());

        Path primary = temporaryDirectory.resolve("dungeons/runs.yml");
        Path backup = temporaryDirectory.resolve("dungeons/runs.yml.bak");
        Files.writeString(primary, "invalid: [yaml");
        String damagedPrimary = Files.readString(primary);
        String knownGoodBackup = Files.readString(backup);

        assertThrows(IOException.class, () -> new DungeonRunStore(temporaryDirectory).save(java.util.List.of()));
        assertEquals(damagedPrimary, Files.readString(primary));
        assertEquals(knownGoodBackup, Files.readString(backup));
    }

    @Test void refusesUnsafeOrOversizedHistory() throws Exception {
        DungeonRunStore store = new DungeonRunStore(temporaryDirectory);
        assertThrows(IOException.class, () -> store.save(java.util.Collections.nCopies(257, null)));
    }
}
