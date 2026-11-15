package com.platinum.core.dungeon;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class DungeonInstanceLeaseStoreTest {
    @TempDir Path temporary;

    private DungeonInstanceLeaseRules.Lease lease(DungeonInstanceLeaseRules.State state) {
        return new DungeonInstanceLeaseRules.Lease("lease-12345678",
                "dungeon-0123456789abcdef0123456789abcdef", "crypt",
                "pb-dungeon-0123456789", 4, 1_000L, 60_000L, state);
    }

    @Test
    void restartMarksEveryUnreleasedLeaseOrphaned() throws IOException {
        DungeonInstanceLeaseStore store = new DungeonInstanceLeaseStore(temporary);
        store.save(List.of(lease(DungeonInstanceLeaseRules.State.IN_USE),
                new DungeonInstanceLeaseRules.Lease("lease-abcdefgh",
                        "dungeon-1123456789abcdef0123456789abcdef", "crypt",
                        "pb-dungeon-1123456789", 3, 2_000L, 61_000L,
                        DungeonInstanceLeaseRules.State.RELEASING)), Set.of("crypt"));

        List<DungeonInstanceLeaseRules.Lease> loaded = store.load(Set.of("crypt"));
        assertEquals(2, loaded.size());
        assertEquals(DungeonInstanceLeaseRules.State.ORPHANED, loaded.get(0).state());
        assertEquals(DungeonInstanceLeaseRules.State.ORPHANED, loaded.get(1).state());
    }

    @Test
    void interruptedReleaseIsOrphanedAfterRestart() throws IOException {
        DungeonInstanceLeaseStore store = new DungeonInstanceLeaseStore(temporary);
        store.save(List.of(lease(DungeonInstanceLeaseRules.State.RELEASING)), Set.of("crypt"));
        assertEquals(DungeonInstanceLeaseRules.State.ORPHANED,
                store.load(Set.of("crypt")).get(0).state());
    }

    @Test
    void rejectsUnapprovedTemplatesAndDuplicateWorldNames() {
        DungeonInstanceLeaseStore store = new DungeonInstanceLeaseStore(temporary);
        assertThrows(IOException.class,
                () -> store.save(List.of(lease(DungeonInstanceLeaseRules.State.ALLOCATED)), Set.of("arena")));
        var first = lease(DungeonInstanceLeaseRules.State.ALLOCATED);
        var second = new DungeonInstanceLeaseRules.Lease("lease-abcdefgh",
                "dungeon-1123456789abcdef0123456789abcdef", "crypt",
                first.worldName(), 3, 2_000L, 61_000L, DungeonInstanceLeaseRules.State.ALLOCATED);
        assertThrows(IOException.class, () -> store.save(List.of(first, second), Set.of("crypt")));
    }


    @Test
    void refusesBackupOnlyRegistrySaveUntilValidatedRecoveryLoad() throws Exception {
        DungeonInstanceLeaseStore writer = new DungeonInstanceLeaseStore(temporary);
        writer.save(List.of(lease(DungeonInstanceLeaseRules.State.IN_USE)), Set.of("crypt"));
        writer.save(List.of(lease(DungeonInstanceLeaseRules.State.RELEASING)), Set.of("crypt"));
        Path primary = temporary.resolve("dungeons/instances.yml");
        Path backup = temporary.resolve("dungeons/instances.yml.bak");
        String originalBackup = Files.readString(backup);
        Files.delete(primary);

        DungeonInstanceLeaseStore recovery = new DungeonInstanceLeaseStore(temporary);
        assertThrows(IOException.class, () -> recovery.save(List.of(), Set.of("crypt")));
        assertEquals(originalBackup, Files.readString(backup));
        assertFalse(Files.exists(primary));

        List<DungeonInstanceLeaseRules.Lease> restored = recovery.load(Set.of("crypt"));
        assertEquals(DungeonInstanceLeaseRules.State.ORPHANED, restored.getFirst().state());
        recovery.save(restored, Set.of("crypt"));
        assertTrue(Files.exists(primary));
        assertEquals(originalBackup, Files.readString(backup));
    }


    @Test
    void refusesToOverwriteCorruptLeasePrimaryBeforeLoadingBackup() throws Exception {
        DungeonInstanceLeaseStore writer = new DungeonInstanceLeaseStore(temporary);
        writer.save(List.of(lease(DungeonInstanceLeaseRules.State.IN_USE)), Set.of("crypt"));
        writer.save(List.of(lease(DungeonInstanceLeaseRules.State.RELEASING)), Set.of("crypt"));
        Path primary = temporary.resolve("dungeons/instances.yml");
        Path backup = temporary.resolve("dungeons/instances.yml.bak");
        Files.writeString(primary, "schema: [broken");
        String damagedPrimary = Files.readString(primary);
        String knownGoodBackup = Files.readString(backup);

        assertThrows(IOException.class, () -> new DungeonInstanceLeaseStore(temporary)
                .save(List.of(), Set.of("crypt")));
        assertEquals(damagedPrimary, Files.readString(primary));
        assertEquals(knownGoodBackup, Files.readString(backup));
    }

    @Test
    void rejectsSymbolicLinkRegistryWhenSupported() throws IOException {
        Path directory = temporary.resolve("dungeons");
        Files.createDirectories(directory);
        Path outside = temporary.resolve("outside.yml");
        Files.writeString(outside, "schema: 1\nleases: []\n");
        Path registry = directory.resolve("instances.yml");
        try {
            Files.createSymbolicLink(registry, outside);
        } catch (UnsupportedOperationException | SecurityException unavailable) {
            return;
        } catch (IOException unavailable) {
            return;
        }
        assertThrows(IOException.class, () -> new DungeonInstanceLeaseStore(temporary).load(Set.of("crypt")));
    }

    @Test
    void repairsCorruptPrimaryFromBackupAndPreservesDamagedRegistry() throws Exception {
        DungeonInstanceLeaseStore store = new DungeonInstanceLeaseStore(temporary);
        store.save(List.of(lease(DungeonInstanceLeaseRules.State.IN_USE)), Set.of("crypt"));
        store.save(List.of(lease(DungeonInstanceLeaseRules.State.RELEASING)), Set.of("crypt"));
        Path primary = temporary.resolve("dungeons").resolve("instances.yml");
        Files.writeString(primary, "schema: [broken");

        List<DungeonInstanceLeaseRules.Lease> recovered = store.load(Set.of("crypt"));
        assertEquals(DungeonInstanceLeaseRules.State.ORPHANED, recovered.getFirst().state());
        store.save(recovered, Set.of("crypt"));

        try (var files = Files.list(primary.getParent())) {
            assertTrue(files.anyMatch(path -> path.getFileName().toString()
                    .startsWith("instances.yml.corrupt-")));
        }
        assertEquals(DungeonInstanceLeaseRules.State.ORPHANED,
                store.load(Set.of("crypt")).getFirst().state());
    }

}
