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
