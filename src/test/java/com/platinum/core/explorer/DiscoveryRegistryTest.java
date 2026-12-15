package com.platinum.core.explorer;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class DiscoveryRegistryTest {
    private DiscoveryRecord record(String world, String profile, String id) {
        return new DiscoveryRecord(world, profile, id, UUID.randomUUID(),
                Instant.parse("2026-11-10T12:00:00Z"));
    }

    @Test
    void recordsFirstDiscoveryOnlyOnceCaseInsensitively() {
        DiscoveryRegistry registry = new DiscoveryRegistry();
        assertEquals(DiscoveryRecordResult.CREATED, registry.record(record("World", "Platinum", "Village-A")));
        DiscoveryRecord samePlayer = new DiscoveryRecord("world", "platinum", "village-a",
                registry.snapshot().get(0).discoveredBy(), Instant.parse("2026-11-10T12:01:00Z"));
        assertEquals(DiscoveryRecordResult.ALREADY_RECORDED, registry.record(samePlayer));
        assertEquals(1, registry.size());
        assertEquals(DiscoveryRecordResult.CREATED,
                registry.record(record("world", "platinum", "village-a")));
        assertEquals(2, registry.size());
    }

    @Test
    void tracksTheSameLandmarkSeparatelyForDifferentPlayers() {
        DiscoveryRegistry registry = new DiscoveryRegistry();
        UUID firstPlayer = UUID.randomUUID();
        UUID secondPlayer = UUID.randomUUID();
        registry.record(new DiscoveryRecord("world", "platinum", "ruins",
                firstPlayer, Instant.EPOCH));
        registry.record(new DiscoveryRecord("world", "platinum", "ruins",
                secondPlayer, Instant.EPOCH));

        assertEquals(2, registry.size());
        assertTrue(registry.findForPlayer("world", "platinum", "ruins", firstPlayer).isPresent());
        assertTrue(registry.findForPlayer("world", "platinum", "ruins", secondPlayer).isPresent());
        assertEquals(1, registry.recordsForPlayer(firstPlayer).size());
    }

    @Test
    void isolatesDiscoveriesByWorldAndProfile() {
        DiscoveryRegistry registry = new DiscoveryRegistry();
        registry.record(record("world", "legacy", "village-a"));
        registry.record(record("world", "platinum", "village-a"));
        registry.record(record("world_nether", "legacy", "village-a"));

        assertEquals(1, registry.recordsFor("world", "legacy").size());
        assertEquals(1, registry.recordsFor("world", "platinum").size());
        assertEquals(3, registry.size());
    }

    @Test
    void refusesNewRecordsAtCapacityWithoutEvictingExistingData() {
        DiscoveryRegistry registry = new DiscoveryRegistry(1);
        DiscoveryRecord first = record("world", "platinum", "one");
        registry.record(first);

        assertEquals(DiscoveryRecordResult.CAPACITY_REACHED,
                registry.record(record("world", "platinum", "two")));
        assertEquals(1, registry.size());
        assertTrue(registry.find("world", "platinum", "one").isPresent());
    }
}
