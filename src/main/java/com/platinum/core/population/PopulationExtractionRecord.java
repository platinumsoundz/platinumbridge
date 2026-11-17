package com.platinum.core.population;

import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** Durable world-to-NPC resource extraction transaction. */
public final class PopulationExtractionRecord {
    public static final int MAX_DROP_STACKS = 32;
    public static final int MAX_PAYLOAD_BYTES = 64 * 1024;

    public enum Status {
        PREPARED, BLOCK_REMOVED, INVENTORY_COMMITTED, COMPLETE, ABORTED, REVIEW_REQUIRED
    }

    private final UUID transactionId;
    private final UUID npcId;
    private final String worldKey;
    private final int x;
    private final int y;
    private final int z;
    private final String originalBlockData;
    private final byte[] dropsPayload;
    private final Status status;
    private final long updatedAtMillis;

    public PopulationExtractionRecord(UUID transactionId, UUID npcId, String worldKey,
                                      int x, int y, int z, String originalBlockData,
                                      byte[] dropsPayload, Status status, long updatedAtMillis) {
        this.transactionId = Objects.requireNonNull(transactionId, "transactionId");
        this.npcId = Objects.requireNonNull(npcId, "npcId");
        if (worldKey == null || !worldKey.matches("[a-z0-9._-]+:[a-z0-9/._-]+")) {
            throw new IllegalArgumentException("Invalid extraction world key.");
        }
        this.worldKey = worldKey;
        this.x = x;
        this.y = y;
        this.z = z;
        if (originalBlockData == null || originalBlockData.isBlank()
                || originalBlockData.length() > 256
                || !originalBlockData.matches("[a-z0-9._:-]+(?:\\[[a-z0-9_.,=:-]+\\])?")) {
            throw new IllegalArgumentException("Invalid original block data.");
        }
        this.originalBlockData = originalBlockData;
        if (dropsPayload == null || dropsPayload.length < 1 || dropsPayload.length > MAX_PAYLOAD_BYTES) {
            throw new IllegalArgumentException("Extraction drops payload is missing or too large.");
        }
        ItemStack[] decoded;
        try {
            decoded = ItemStack.deserializeItemsFromBytes(dropsPayload.clone());
        } catch (RuntimeException malformed) {
            throw new IllegalArgumentException("Extraction drops payload is malformed.", malformed);
        }
        if (decoded.length < 1 || decoded.length > MAX_DROP_STACKS) {
            throw new IllegalArgumentException("Extraction drop stack count is outside its bounds.");
        }
        for (ItemStack item : decoded) {
            if (item == null || item.getType().isAir() || item.getAmount() < 1) {
                throw new IllegalArgumentException("Extraction drops contain an empty or invalid stack.");
            }
        }
        this.dropsPayload = dropsPayload.clone();
        this.status = Objects.requireNonNull(status, "status");
        if (updatedAtMillis < 1L) throw new IllegalArgumentException("Extraction timestamp must be positive.");
        this.updatedAtMillis = updatedAtMillis;
    }

    public static PopulationExtractionRecord prepared(UUID transactionId, UUID npcId,
            String worldKey, int x, int y, int z, String originalBlockData,
            List<ItemStack> drops, long now) {
        Objects.requireNonNull(drops, "drops");
        if (drops.isEmpty() || drops.size() > MAX_DROP_STACKS) {
            throw new IllegalArgumentException("Extraction requires 1..32 drop stacks.");
        }
        ItemStack[] copy = new ItemStack[drops.size()];
        for (int i = 0; i < drops.size(); i++) {
            ItemStack item = drops.get(i);
            if (item == null || item.getType().isAir() || item.getAmount() < 1) {
                throw new IllegalArgumentException("Extraction drops contain an invalid stack.");
            }
            copy[i] = item.clone();
        }
        return new PopulationExtractionRecord(transactionId, npcId, worldKey, x, y, z,
                originalBlockData, ItemStack.serializeItemsAsBytes(copy), Status.PREPARED, now);
    }

    public PopulationExtractionRecord transition(Status next, long now) {
        Objects.requireNonNull(next, "next");
        if (now < updatedAtMillis) throw new IllegalArgumentException("Extraction time cannot move backwards.");
        boolean allowed = switch (status) {
            case PREPARED -> next == Status.BLOCK_REMOVED || next == Status.ABORTED || next == Status.REVIEW_REQUIRED;
            case BLOCK_REMOVED -> next == Status.INVENTORY_COMMITTED || next == Status.ABORTED || next == Status.REVIEW_REQUIRED;
            case INVENTORY_COMMITTED -> next == Status.COMPLETE || next == Status.REVIEW_REQUIRED;
            case REVIEW_REQUIRED -> next == Status.COMPLETE || next == Status.ABORTED;
            case COMPLETE, ABORTED -> false;
        };
        if (!allowed && next != status) {
            throw new IllegalStateException("Illegal extraction transition: " + status + " -> " + next);
        }
        return new PopulationExtractionRecord(transactionId, npcId, worldKey, x, y, z,
                originalBlockData, dropsPayload, next, now);
    }

    public List<ItemStack> drops() {
        ItemStack[] decoded = ItemStack.deserializeItemsFromBytes(dropsPayload.clone());
        List<ItemStack> result = new ArrayList<>(decoded.length);
        for (ItemStack item : decoded) result.add(item.clone());
        return List.copyOf(result);
    }

    public boolean terminal() { return status == Status.COMPLETE || status == Status.ABORTED; }
    public UUID transactionId() { return transactionId; }
    public UUID npcId() { return npcId; }
    public String worldKey() { return worldKey; }
    public int x() { return x; }
    public int y() { return y; }
    public int z() { return z; }
    public String originalBlockData() { return originalBlockData; }
    public byte[] dropsPayload() { return dropsPayload.clone(); }
    public Status status() { return status; }
    public long updatedAtMillis() { return updatedAtMillis; }
}
