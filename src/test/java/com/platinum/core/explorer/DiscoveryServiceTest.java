package com.platinum.core.explorer;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class DiscoveryServiceTest {
    @TempDir Path temporaryDirectory;

    @Test
    void retriesPersistenceForAnAlreadyRecordedDiscovery() throws Exception {
        Path atlasPath = temporaryDirectory.resolve("atlas");
        Files.writeString(atlasPath, "blocks directory creation");
        DiscoveryRegistry registry = new DiscoveryRegistry();
        DiscoveryStore store = new DiscoveryStore(temporaryDirectory, Logger.getLogger("atlas-service-test"));
        DiscoveryService service = new DiscoveryService(registry, store, Logger.getLogger("atlas-service-test"));
        UUID player = UUID.randomUUID();

        assertEquals(DiscoveryRecordResult.PERSISTENCE_FAILED,
                service.discover("world", "platinum", "village-1", player));
        assertEquals(1, registry.size());

        Files.delete(atlasPath);
        assertEquals(DiscoveryRecordResult.ALREADY_RECORDED,
                service.discover("world", "platinum", "village-1", player));
        assertEquals(1, store.load(100).size());
    }
}
