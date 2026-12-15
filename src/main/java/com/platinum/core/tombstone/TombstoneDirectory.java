package com.platinum.core.tombstone;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Loaded in-memory index for permanent tombstones.
 *
 * <p>Creation is persisted before it becomes visible. This directory does not
 * expose destructive retrieval operations: item delivery must be coordinated
 * by a future journalled retrieval transaction.</p>
 */
public final class TombstoneDirectory {
    private final TombstoneRepository repository;
    private final Map<UUID, TombstoneRecord> records = new LinkedHashMap<>();
    private boolean loaded;

    public TombstoneDirectory(TombstoneRepository repository) {
        this.repository = Objects.requireNonNull(repository, "repository");
    }

    public void load() throws IOException {
        Map<UUID, TombstoneRecord> restored = repository.loadAll();
        records.clear();
        records.putAll(restored);
        loaded = true;
    }

    public boolean isLoaded() { return loaded; }

    public int size() {
        requireLoaded();
        return records.size();
    }

    public Map<UUID, TombstoneRecord> snapshot() {
        requireLoaded();
        return Map.copyOf(records);
    }

    public Optional<TombstoneRecord> find(UUID tombstoneId) {
        requireLoaded();
        return Optional.ofNullable(records.get(Objects.requireNonNull(tombstoneId, "tombstoneId")));
    }

    public void create(TombstoneRecord record) throws IOException {
        requireLoaded();
        Objects.requireNonNull(record, "record");
        if (records.containsKey(record.tombstoneId())) {
            throw new IllegalStateException("Tombstone already exists: " + record.tombstoneId());
        }
        if (records.size() >= TombstoneRepository.MAX_TOMBSTONES) {
            throw new IllegalStateException("Permanent tombstone capacity reached.");
        }
        Map<UUID, TombstoneRecord> next = new LinkedHashMap<>(records);
        next.put(record.tombstoneId(), record);
        repository.saveAll(next.values());
        records.clear();
        records.putAll(next);
    }


    /**
     * Marks a tombstone claimed only after a future delivery coordinator has
     * independently confirmed durable, receipt-backed item delivery.
     * The updated index is saved before the in-memory state is published.
     */
    public void markRetrieved(UUID tombstoneId) throws IOException {
        requireLoaded();
        Objects.requireNonNull(tombstoneId, "tombstoneId");
        TombstoneRecord current = records.get(tombstoneId);
        if (current == null) throw new IllegalArgumentException("Unknown tombstone.");
        if (current.retrieved()) throw new IllegalStateException("Tombstone has already been retrieved.");
        Map<UUID, TombstoneRecord> next = new LinkedHashMap<>(records);
        next.put(tombstoneId, current.withRetrieved(true));
        repository.saveAll(next.values());
        records.clear();
        records.putAll(next);
    }

    /** Returns only unclaimed records the viewer is currently allowed to access. */
    public Optional<TombstoneRecord> findAccessible(UUID tombstoneId, UUID viewerId, long nowEpochMillis) {
        requireLoaded();
        Objects.requireNonNull(viewerId, "viewerId");
        TombstoneRecord record = records.get(Objects.requireNonNull(tombstoneId, "tombstoneId"));
        return record != null && record.mayAccess(viewerId, nowEpochMillis)
                ? Optional.of(record) : Optional.empty();
    }

    private void requireLoaded() {
        if (!loaded) throw new IllegalStateException("Tombstone directory must load before use.");
    }
}
