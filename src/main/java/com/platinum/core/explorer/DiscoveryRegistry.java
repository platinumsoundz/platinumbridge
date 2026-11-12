package com.platinum.core.explorer;

import org.bukkit.entity.Player;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** Bounded, idempotent first-discovery registry, tracked separately for each player. */
public final class DiscoveryRegistry {
    public static final int DEFAULT_MAX_RECORDS = 10_000;

    private final int maximumRecords;
    private final java.util.Map<String, DiscoveryRecord> records = new java.util.LinkedHashMap<>();

    public DiscoveryRegistry() { this(DEFAULT_MAX_RECORDS); }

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

    public synchronized java.util.Optional<DiscoveryRecord> find(
            String worldName, String profileId, String discoveryId) {
        if (isBlank(worldName) || isBlank(profileId) || isBlank(discoveryId)) {
            return java.util.Optional.empty();
        }
        return records.values().stream()
                .filter(record -> record.worldName().equalsIgnoreCase(worldName.trim())
                        && record.profileId().equalsIgnoreCase(profileId.trim())
                        && record.discoveryId().equalsIgnoreCase(discoveryId.trim()))
                .findFirst();
    }

    public synchronized java.util.Optional<DiscoveryRecord> findForPlayer(
            String worldName, String profileId, String discoveryId, UUID playerId) {
        if (playerId == null) return java.util.Optional.empty();
        if (isBlank(worldName) || isBlank(profileId) || isBlank(discoveryId)) {
            return java.util.Optional.empty();
        }
        return records.values().stream()
                .filter(record -> record.worldName().equalsIgnoreCase(worldName.trim())
                        && record.profileId().equalsIgnoreCase(profileId.trim())
                        && record.discoveryId().equalsIgnoreCase(discoveryId.trim())
                        && record.discoveredBy().equals(playerId))
                .findFirst();
    }

    public synchronized List<DiscoveryRecord> recordsFor(String worldName, String profileId) {
        if (isBlank(worldName) || isBlank(profileId)) return List.of();
        return records.values().stream()
                .filter(record -> record.worldName().equalsIgnoreCase(worldName.trim())
                        && record.profileId().equalsIgnoreCase(profileId.trim()))
                .toList();
    }

    public synchronized List<DiscoveryRecord> recordsForPlayer(UUID playerId) {
        if (playerId == null) return List.of();
        return records.values().stream()
                .filter(record -> record.discoveredBy().equals(playerId))
                .toList();
    }

    public synchronized int size() { return records.size(); }
    public int maximumRecords() { return maximumRecords; }
    public synchronized List<DiscoveryRecord> snapshot() { return List.copyOf(records.values()); }

    private static boolean isBlank(String value) { return value == null || value.isBlank(); }
}
