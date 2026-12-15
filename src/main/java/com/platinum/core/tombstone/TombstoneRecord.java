package com.platinum.core.tombstone;

import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Collections;
import java.util.Objects;
import java.util.UUID;

/**
 * Immutable, durable description of one permanent death tombstone.
 *
 * <p>The owner UUID is authoritative; names and death causes are display-only.
 * Item payloads are defensively copied so callers cannot mutate a committed
 * record after it has entered the repository.</p>
 */
public final class TombstoneRecord {
    public static final int CURRENT_SCHEMA_VERSION = 1;
    public static final int MAX_ITEMS = 256;
    public static final int MAX_ITEM_BYTES = 2 * 1024 * 1024;

    private final UUID tombstoneId;
    private final UUID ownerId;
    private final String ownerName;
    private final UUID worldId;
    private final String worldKey;
    private final int x;
    private final int y;
    private final int z;
    private final long createdAtEpochMillis;
    private final String deathCause;
    private final byte[] itemPayload;
    private final boolean retrieved;

    public TombstoneRecord(UUID tombstoneId, UUID ownerId, String ownerName,
                           UUID worldId, String worldKey, int x, int y, int z,
                           long createdAtEpochMillis, String deathCause,
                           byte[] itemPayload, boolean retrieved) {
        this.tombstoneId = Objects.requireNonNull(tombstoneId, "tombstoneId");
        this.ownerId = Objects.requireNonNull(ownerId, "ownerId");
        this.ownerName = bounded(ownerName, 64, "ownerName");
        this.worldId = Objects.requireNonNull(worldId, "worldId");
        this.worldKey = bounded(worldKey, 128, "worldKey");
        if (createdAtEpochMillis <= 0L) throw new IllegalArgumentException("createdAtEpochMillis must be positive.");
        this.createdAtEpochMillis = createdAtEpochMillis;
        this.deathCause = bounded(deathCause, 256, "deathCause");
        if (itemPayload == null || itemPayload.length > MAX_ITEM_BYTES) {
            throw new IllegalArgumentException("Tombstone item payload is missing or exceeds the size limit.");
        }
        this.itemPayload = itemPayload.clone();
        this.x = x;
        this.y = y;
        this.z = z;
        this.retrieved = retrieved;
    }

    public static TombstoneRecord fromItems(UUID tombstoneId, UUID ownerId, String ownerName,
                                            UUID worldId, String worldKey, int x, int y, int z,
                                            long createdAtEpochMillis, String deathCause,
                                            List<ItemStack> items) {
        Objects.requireNonNull(items, "items");
        if (items.size() > MAX_ITEMS) throw new IllegalArgumentException("Too many tombstone item stacks.");
        ItemStack[] copy = new ItemStack[items.size()];
        for (int i = 0; i < items.size(); i++) {
            ItemStack item = items.get(i);
            copy[i] = item == null ? null : item.clone();
        }
        byte[] payload = ItemStack.serializeItemsAsBytes(copy);
        return new TombstoneRecord(tombstoneId, ownerId, ownerName, worldId, worldKey,
                x, y, z, createdAtEpochMillis, deathCause, payload, false);
    }

    public List<ItemStack> items() {
        ItemStack[] decoded = ItemStack.deserializeItemsFromBytes(itemPayload.clone());
        List<ItemStack> result = new ArrayList<>(decoded.length);
        for (ItemStack item : decoded) result.add(item == null ? null : item.clone());
        return Collections.unmodifiableList(result);
    }

    public TombstoneRecord withRetrieved(boolean value) {
        return new TombstoneRecord(tombstoneId, ownerId, ownerName, worldId, worldKey,
                x, y, z, createdAtEpochMillis, deathCause, itemPayload, value);
    }

    public boolean mayAccess(UUID playerId, long nowEpochMillis) {
        Objects.requireNonNull(playerId, "playerId");
        if (retrieved) return false;
        long protectionMillis = 10L * 60L * 1000L;
        boolean protectionElapsed = nowEpochMillis >= createdAtEpochMillis
                && nowEpochMillis - createdAtEpochMillis >= protectionMillis;
        return playerId.equals(ownerId) || protectionElapsed;
    }

    public UUID tombstoneId() { return tombstoneId; }
    public UUID ownerId() { return ownerId; }
    public String ownerName() { return ownerName; }
    public UUID worldId() { return worldId; }
    public String worldKey() { return worldKey; }
    public int x() { return x; }
    public int y() { return y; }
    public int z() { return z; }
    public long createdAtEpochMillis() { return createdAtEpochMillis; }
    public String deathCause() { return deathCause; }
    public byte[] itemPayload() { return itemPayload.clone(); }
    public boolean retrieved() { return retrieved; }

    private static String bounded(String value, int maxLength, String field) {
        if (value == null || value.isBlank() || value.length() > maxLength) {
            throw new IllegalArgumentException(field + " is missing or exceeds " + maxLength + " characters.");
        }
        return value;
    }
}
