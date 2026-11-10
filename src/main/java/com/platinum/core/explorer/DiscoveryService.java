package com.platinum.core.explorer;

import java.io.IOException;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import java.util.logging.Logger;

/** Coordinates idempotent first-discovery recording and durable snapshots. */
public final class DiscoveryService {
    private final DiscoveryRegistry registry;
    private final DiscoveryStore store;
    private final Logger logger;

    public DiscoveryService(DiscoveryRegistry registry, DiscoveryStore store, Logger logger) {
        this.registry = Objects.requireNonNull(registry, "registry");
        this.store = Objects.requireNonNull(store, "store");
        this.logger = Objects.requireNonNull(logger, "logger");
    }

    public synchronized DiscoveryRecordResult discover(
            String world, String profile, String discoveryId, UUID playerId) {
        DiscoveryRecord record = new DiscoveryRecord(
                world, profile, discoveryId, playerId, Instant.now());
        DiscoveryRecordResult result = registry.record(record);
        if (result != DiscoveryRecordResult.CREATED) return result;
        try {
            store.save(registry.snapshot());
        } catch (IOException failure) {
            logger.severe("[Atlas] Could not persist first discovery; record remains in memory: "
                    + failure.getMessage());
            return DiscoveryRecordResult.PERSISTENCE_FAILED;
        }
        return result;
    }
}
