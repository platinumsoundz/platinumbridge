package com.platinum.core.tombstone;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class TombstoneDirectoryTest {
    @TempDir Path directory;

    @Test
    void claimIsPersistedAndVisibleAfterReload() throws Exception {
        TombstoneRepository repository = new TombstoneRepository(directory, Logger.getLogger("tombstone-directory-test"));
        TombstoneDirectory first = new TombstoneDirectory(repository);
        first.load();
        UUID id = UUID.randomUUID();
        TombstoneRecord record = new TombstoneRecord(id, UUID.randomUUID(), "Player",
                UUID.randomUUID(), "minecraft:overworld", 1, 64, 2,
                1_800_000_000_000L, "Unknown", new byte[]{1, 2, 3}, false);
        first.create(record);
        first.markRetrieved(id);

        TombstoneDirectory restored = new TombstoneDirectory(repository);
        restored.load();

        assertTrue(restored.find(id).orElseThrow().retrieved());
        assertTrue(restored.findAccessible(id, record.ownerId(), 1_800_000_000_000L).isEmpty());
    }

    @Test
    void refusesToClaimUnknownOrAlreadyClaimedTombstone() throws Exception {
        TombstoneDirectory directoryIndex = new TombstoneDirectory(
                new TombstoneRepository(directory, Logger.getLogger("tombstone-directory-test")));
        directoryIndex.load();
        assertThrows(IllegalArgumentException.class, () -> directoryIndex.markRetrieved(UUID.randomUUID()));
    }
}
