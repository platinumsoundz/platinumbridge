package com.platinum.core.population;

import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.LinkedHashSet;
import java.util.Set;

/** Immutable, bounded inventory snapshot owned by one stable NPC identity. */
public final class PopulationNpcInventoryRecord {
    public static final int MAX_SLOTS = 64;
    public static final int MAX_PAYLOAD_BYTES = 64 * 1024;

    private final UUID npcId;
    private final long updatedAtEpochMillis;
    private final byte[] payload;
    private final Set<UUID> depositReceipts;

    public PopulationNpcInventoryRecord(UUID npcId, long updatedAtEpochMillis, byte[] payload) {
        this(npcId, updatedAtEpochMillis, payload, Set.of());
    }

    public PopulationNpcInventoryRecord(UUID npcId, long updatedAtEpochMillis, byte[] payload,
                                        Set<UUID> depositReceipts) {
        this.npcId = Objects.requireNonNull(npcId, "npcId");
        if (updatedAtEpochMillis <= 0L) throw new IllegalArgumentException("Inventory timestamp must be positive.");
        if (payload == null || payload.length > MAX_PAYLOAD_BYTES) {
            throw new IllegalArgumentException("NPC inventory payload is missing or exceeds 64 KiB.");
        }
        ItemStack[] decoded;
        try {
            decoded = ItemStack.deserializeItemsFromBytes(payload.clone());
        } catch (RuntimeException malformed) {
            throw new IllegalArgumentException("NPC inventory payload is malformed.", malformed);
        }
        if (decoded.length > MAX_SLOTS) throw new IllegalArgumentException("NPC inventory exceeds 64 slots.");
        this.updatedAtEpochMillis = updatedAtEpochMillis;
        this.payload = payload.clone();
        Objects.requireNonNull(depositReceipts, "depositReceipts");
        if (depositReceipts.size() > 128) {
            throw new IllegalArgumentException("NPC inventory receipt history exceeds its bounded limit.");
        }
        for (UUID receipt : depositReceipts) {
            if (receipt == null) {
                throw new IllegalArgumentException("NPC inventory receipt history cannot contain null.");
            }
        }
        this.depositReceipts = Collections.unmodifiableSet(new LinkedHashSet<>(depositReceipts));
    }

    public static PopulationNpcInventoryRecord fromItems(UUID npcId, long updatedAtEpochMillis,
                                                         List<ItemStack> items) {
        Objects.requireNonNull(items, "items");
        if (items.size() > MAX_SLOTS) throw new IllegalArgumentException("NPC inventory exceeds 64 slots.");
        ItemStack[] copy = new ItemStack[items.size()];
        for (int i = 0; i < items.size(); i++) {
            ItemStack item = items.get(i);
            copy[i] = item == null ? null : item.clone();
        }
        return new PopulationNpcInventoryRecord(npcId, updatedAtEpochMillis,
                ItemStack.serializeItemsAsBytes(copy));
    }

    public List<ItemStack> items() {
        ItemStack[] decoded = ItemStack.deserializeItemsFromBytes(payload.clone());
        List<ItemStack> result = new ArrayList<>(decoded.length);
        for (ItemStack item : decoded) {
            result.add(item == null || item.getType().isAir() || item.getAmount() <= 0
                    ? null : item.clone());
        }
        return Collections.unmodifiableList(result);
    }

    public static PopulationNpcInventoryRecord fromItems(UUID npcId, long updatedAtEpochMillis,
                                                         List<ItemStack> items, Set<UUID> receipts) {
        Objects.requireNonNull(items, "items");
        if (items.size() > MAX_SLOTS) throw new IllegalArgumentException("NPC inventory exceeds 64 slots.");
        ItemStack[] copy = new ItemStack[items.size()];
        for (int i = 0; i < items.size(); i++) {
            ItemStack item = items.get(i);
            copy[i] = item == null ? null : item.clone();
        }
        return new PopulationNpcInventoryRecord(npcId, updatedAtEpochMillis,
                ItemStack.serializeItemsAsBytes(copy), receipts);
    }

    public UUID npcId() { return npcId; }
    public long updatedAtEpochMillis() { return updatedAtEpochMillis; }
    public byte[] payload() { return payload.clone(); }
    public Set<UUID> depositReceipts() { return depositReceipts; }
    public boolean hasDepositReceipt(UUID transactionId) { return depositReceipts.contains(transactionId); }
}
