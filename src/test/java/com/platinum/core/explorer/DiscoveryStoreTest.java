package com.platinum.core.explorer;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class DiscoveryStoreTest {
    @TempDir Path temporaryDirectory;

    @Test
    void savesAndReloadsDiscoveryRecords() throws Exception {
        DiscoveryStore store = new DiscoveryStore(temporaryDirectory, Logger.getLogger("atlas-test"));
        DiscoveryRecord expected = new DiscoveryRecord("world", "platinum", "village-1",
                UUID.randomUUID(), Instant.parse("2026-11-10T12:00:00Z"));

        store.save(List.of(expected));

        assertEquals(List.of(expected), store.load(100));
    }

    @Test
    void missingFileLoadsAsEmpty() throws Exception {
        DiscoveryStore store = new DiscoveryStore(temporaryDirectory, Logger.getLogger("atlas-test"));
        assertTrue(store.load(100).isEmpty());
    }

    @Test
    void refusesToLoadMalformedYamlWithoutTreatingItAsAnEmptyHistory() throws Exception {
        Path atlasDirectory = temporaryDirectory.resolve("atlas");
        java.nio.file.Files.createDirectories(atlasDirectory);
        Path file = atlasDirectory.resolve("discoveries.yml");
        java.nio.file.Files.writeString(file, "discoveries: [\n  - broken\n");
        DiscoveryStore store = new DiscoveryStore(temporaryDirectory, Logger.getLogger("atlas-test"));

        assertThrows(java.io.IOException.class, () -> store.load(100));
        assertTrue(java.nio.file.Files.exists(file));
    }

    @Test
    void refusesInvalidRecordsAndPreservesOriginalHistory() throws Exception {
        Path atlasDirectory = temporaryDirectory.resolve("atlas");
        java.nio.file.Files.createDirectories(atlasDirectory);
        Path file = atlasDirectory.resolve("discoveries.yml");
        String original = """
                discoveries:
                  "00001":
                    world: world
                    profile: platinum
                    discovery-id: village
                    discovered-by: not-a-uuid
                    discovered-at: invalid
                """;
        java.nio.file.Files.writeString(file, original);
        DiscoveryStore store = new DiscoveryStore(temporaryDirectory, Logger.getLogger("atlas-test"));

        assertThrows(java.io.IOException.class, () -> store.load(100));
        assertEquals(original, java.nio.file.Files.readString(file));
    }


    @Test
    void rejectsNonSectionDiscoveryEntriesWithoutDroppingHistory() throws Exception {
        Path atlasDirectory = temporaryDirectory.resolve("atlas");
        java.nio.file.Files.createDirectories(atlasDirectory);
        Path file = atlasDirectory.resolve("discoveries.yml");
        String original = "discoveries:\\n  00001: malformed-scalar\\n";
        java.nio.file.Files.writeString(file, original);
        DiscoveryStore store = new DiscoveryStore(temporaryDirectory, Logger.getLogger("atlas-test"));

        assertThrows(java.io.IOException.class, () -> store.load(100));
        assertEquals(original, java.nio.file.Files.readString(file));
    }


    @Test
    void recoversSemanticallyInvalidDiscoveryPrimaryFromValidatedBackup() throws Exception {
        Path atlasDirectory = temporaryDirectory.resolve("atlas");
        java.nio.file.Files.createDirectories(atlasDirectory);
        Path file = atlasDirectory.resolve("discoveries.yml");
        DiscoveryStore store = new DiscoveryStore(temporaryDirectory, Logger.getLogger("atlas-test"));
        DiscoveryRecord first = new DiscoveryRecord("world", "platinum", "first",
                UUID.randomUUID(), Instant.parse("2026-11-10T12:00:00Z"));
        DiscoveryRecord second = new DiscoveryRecord("world", "platinum", "second",
                UUID.randomUUID(), Instant.parse("2026-11-10T13:00:00Z"));
        store.save(List.of(first));
        store.save(List.of(first, second));
        String damaged = """
                discoveries:
                  00001:
                    world: world
                    profile: platinum
                    discovery-id: broken
                    discovered-by: invalid-uuid
                    discovered-at: 2026-11-10T12:00:00Z
                """;
        java.nio.file.Files.writeString(file, damaged);

        List<DiscoveryRecord> recovered = store.load(100);

        assertEquals(List.of(first), recovered);
        store.save(List.of(first, new DiscoveryRecord("world", "platinum", "third",
                UUID.randomUUID(), Instant.parse("2026-11-10T14:00:00Z"))));
        try (var files = java.nio.file.Files.list(atlasDirectory)) {
            Path archive = files.filter(candidate -> candidate.getFileName().toString()
                    .startsWith("discoveries.yml.corrupt-")).findFirst().orElseThrow();
            assertEquals(damaged, java.nio.file.Files.readString(archive));
        }
    }

    @Test
    void saveRejectsSnapshotsBeyondCapacity() {
        DiscoveryStore store = new DiscoveryStore(temporaryDirectory, Logger.getLogger("atlas-test"));
        List<DiscoveryRecord> records = java.util.stream.IntStream.range(0,
                DiscoveryRegistry.DEFAULT_MAX_RECORDS + 1)
                .mapToObj(i -> new DiscoveryRecord("world", "platinum", "id-" + i,
                        UUID.randomUUID(), Instant.EPOCH))
                .toList();
        assertThrows(java.io.IOException.class, () -> store.save(records));
    }
}
