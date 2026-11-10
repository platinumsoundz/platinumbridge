package com.platinum.core.explorer;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Bounded, idempotent first-discovery registry.
 * Records are isolated by world and profile; duplicate discoveries never
 * create a second reward-trigger opportunity.
 */
public final class DiscoveryRegistry {
    public static final int DEFAULT_MAX_RECORDS = 10_000;

    private final int maximumRecords;
    private final Map<String, DiscoveryRecord> records = new LinkedHashMap<>();

    public DiscoveryRegistry() {
        this(DEFAULT_MAX_RECORDS);
    }

    public DiscoveryRegistry(int maximumRecords) {
        if (maximumRecords < 1) throw new IllegalArgumentException("maximumRecords must be positive.");
        this.maximumRecords = maximumRecords;
    }

    public synchronized DiscoveryRecordResult record(DiscoveryRecord record) {
        Objects.requireNonNull(record, "record");
        String key = record.key();
        if (records.containsKey(key)) return DiscoveryRecordResult.ALREADY_RECORDED;
        if (records.size() >= maximumRecords) return DiscoveryRecordResult.CAPACITY_REACHED;
        records.put(key, record);
        return DiscoveryRecordResult.CREATED;
    }

    public synchronized Optional<DiscoveryRecord> find(
            String worldName, String profileId, String discoveryId) {
        if (isBlank(worldName) || isBlank(profileId) || isBlank(discoveryId)) return Optional.empty();
        String key = normalise(worldName) + "|" + normalise(profileId) + "|" + normalise(discoveryId);
        return Optional.ofNullable(records.get(key));
    }

    public synchronized List<DiscoveryRecord> recordsFor(String worldName, String profileId) {
        if (isBlank(worldName) || isBlank(profileId)) return List.of();
        String world = normalise(worldName);
        String profile = normalise(profileId);
        return records.values().stream()
                .filter(record -> normalise(record.worldName()).equals(world)
                        && normalise(record.profileId()).equals(profile))
                .toList();
    }

    /** Returns an immutable snapshot for persistence and administrative reporting. */
    public synchronized List<DiscoveryRecord> snapshot() {
        return List.copyOf(records.values());
    }

    public synchronized int size() {
        return records.size();
    }

    public int maximumRecords() {
        return maximumRecords;
    }

    private static String normalise(String value) {
        return value.trim().toLowerCase(Locale.ROOT);
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
