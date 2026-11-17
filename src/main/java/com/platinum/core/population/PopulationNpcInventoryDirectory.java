package com.platinum.core.population;

import org.bukkit.inventory.ItemStack;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.LinkedHashSet;
import java.util.Set;

/** Persist-before-publish inventory directory keyed by permanent NPC identity. */
public final class PopulationNpcInventoryDirectory {
    private final PopulationNpcInventoryRepository repository;
    private final PopulationNpcDirectory npcs;
    private final Map<UUID, PopulationNpcInventoryRecord> inventories = new LinkedHashMap<>();
    private boolean loaded;

    public PopulationNpcInventoryDirectory(PopulationNpcInventoryRepository repository,
                                           PopulationNpcDirectory npcs) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.npcs = Objects.requireNonNull(npcs, "npcs");
    }

    public synchronized void load() throws IOException {
        if (!npcs.isLoaded()) throw new IllegalStateException("NPC identities must load before inventories.");
        Map<UUID, PopulationNpcInventoryRecord> restored = repository.loadAll();
        for (Map.Entry<UUID, PopulationNpcInventoryRecord> entry : restored.entrySet()) {
            if (npcs.find(entry.getKey()).isEmpty()) {
                throw new IOException("NPC inventory references an unknown identity: " + entry.getKey());
            }
            if (entry.getValue().items().size() != PopulationNpcEquipmentAdapter.TOTAL_SLOTS) {
                throw new IOException("NPC inventory does not use the canonical 42-slot layout: " + entry.getKey());
            }
        }
        inventories.clear();
        inventories.putAll(restored);
        loaded = true;
    }

    public synchronized boolean isLoaded() { return loaded; }

    public synchronized Optional<PopulationNpcInventoryRecord> find(UUID npcId) {
        requireLoaded();
        return Optional.ofNullable(inventories.get(Objects.requireNonNull(npcId, "npcId")));
    }

    public synchronized List<ItemStack> items(UUID npcId) {
        requireLoaded();
        PopulationNpcInventoryRecord record = inventories.get(Objects.requireNonNull(npcId, "npcId"));
        return record == null ? List.of() : record.items();
    }

    public synchronized void replace(UUID npcId, List<ItemStack> items, long nowEpochMillis) throws IOException {
        requireLoaded();
        Objects.requireNonNull(npcId, "npcId");
        if (npcs.find(npcId).isEmpty()) throw new IllegalArgumentException("Cannot store inventory for an unknown NPC.");
        if (items.size() != PopulationNpcEquipmentAdapter.TOTAL_SLOTS) {
            throw new IllegalArgumentException("NPC inventory snapshots must contain exactly 42 carried/equipment slots.");
        }
        PopulationNpcInventoryRecord current = inventories.get(npcId);
        Set<UUID> receipts = current == null ? Set.of() : current.depositReceipts();
        PopulationNpcInventoryRecord record = PopulationNpcInventoryRecord.fromItems(
                npcId, nowEpochMillis, Objects.requireNonNull(items, "items"), receipts);
        Map<UUID, PopulationNpcInventoryRecord> next = new LinkedHashMap<>(inventories);
        next.put(npcId, record);
        persist(next);
    }


    /**
     * Adds resources to the 36 carried slots, persisting the complete snapshot
     * before returning which item quantities were accepted. Equipment slots
     * (36..41) are preserved unchanged.
     */
    public synchronized DepositResult deposit(UUID npcId, List<ItemStack> incoming,
                                               long nowEpochMillis) throws IOException {
        requireLoaded();
        Objects.requireNonNull(npcId, "npcId");
        Objects.requireNonNull(incoming, "incoming");
        if (npcs.find(npcId).isEmpty()) throw new IllegalArgumentException("Cannot deposit into an unknown NPC.");
        if (nowEpochMillis <= 0L) throw new IllegalArgumentException("Inventory timestamp must be positive.");

        List<ItemStack> slots = new ArrayList<>(java.util.Collections.nCopies(
                PopulationNpcEquipmentAdapter.TOTAL_SLOTS, null));
        PopulationNpcInventoryRecord current = inventories.get(npcId);
        if (current != null) {
            List<ItemStack> old = current.items();
            for (int i = 0; i < Math.min(old.size(), slots.size()); i++) {
                ItemStack item = old.get(i);
                slots.set(i, item == null ? null : item.clone());
            }
        }

        List<ItemStack> leftovers = new ArrayList<>();
        int accepted = 0;
        for (ItemStack supplied : incoming) {
            if (supplied == null || supplied.getType().isAir() || supplied.getAmount() <= 0) continue;
            ItemStack remaining = supplied.clone();
            for (int slot = 0; slot < PopulationNpcEquipmentAdapter.CARRIED_SLOTS
                    && remaining.getAmount() > 0; slot++) {
                ItemStack existing = slots.get(slot);
                if (existing == null || !existing.isSimilar(remaining)) continue;
                int capacity = Math.max(0, existing.getMaxStackSize() - existing.getAmount());
                int moved = Math.min(capacity, remaining.getAmount());
                if (moved > 0) {
                    existing.setAmount(existing.getAmount() + moved);
                    remaining.setAmount(remaining.getAmount() - moved);
                    accepted = Math.addExact(accepted, moved);
                }
            }
            for (int slot = 0; slot < PopulationNpcEquipmentAdapter.CARRIED_SLOTS
                    && remaining.getAmount() > 0; slot++) {
                if (slots.get(slot) != null) continue;
                int moved = Math.min(remaining.getMaxStackSize(), remaining.getAmount());
                ItemStack placed = remaining.clone();
                placed.setAmount(moved);
                slots.set(slot, placed);
                remaining.setAmount(remaining.getAmount() - moved);
                accepted = Math.addExact(accepted, moved);
            }
            if (remaining.getAmount() > 0) leftovers.add(remaining);
        }

        if (accepted > 0) {
            Set<UUID> receipts = current == null ? Set.of() : current.depositReceipts();
            PopulationNpcInventoryRecord updated = PopulationNpcInventoryRecord.fromItems(
                    npcId, nowEpochMillis, slots, receipts);
            Map<UUID, PopulationNpcInventoryRecord> next = new LinkedHashMap<>(inventories);
            next.put(npcId, updated);
            persist(next);
        }
        return new DepositResult(accepted, leftovers);
    }



    /** Read-only all-or-nothing capacity check for one extraction payload. */
    public synchronized boolean canFitAll(UUID npcId, List<ItemStack> incoming) {
        requireLoaded();
        Objects.requireNonNull(npcId, "npcId");
        Objects.requireNonNull(incoming, "incoming");
        if (npcs.find(npcId).isEmpty()) return false;
        PopulationNpcInventoryRecord current = inventories.get(npcId);
        List<ItemStack> slots = new ArrayList<>(java.util.Collections.nCopies(
                PopulationNpcEquipmentAdapter.TOTAL_SLOTS, null));
        if (current != null) {
            List<ItemStack> old = current.items();
            for (int i = 0; i < Math.min(old.size(), slots.size()); i++) {
                ItemStack item = old.get(i);
                slots.set(i, item == null ? null : item.clone());
            }
        }
        for (ItemStack supplied : incoming) {
            if (supplied == null || supplied.getType().isAir() || supplied.getAmount() <= 0) continue;
            ItemStack remaining = supplied.clone();
            for (int slot = 0; slot < PopulationNpcEquipmentAdapter.CARRIED_SLOTS
                    && remaining.getAmount() > 0; slot++) {
                ItemStack existing = slots.get(slot);
                if (existing == null || !existing.isSimilar(remaining)) continue;
                int moved = Math.min(Math.max(0, existing.getMaxStackSize() - existing.getAmount()),
                        remaining.getAmount());
                if (moved > 0) {
                    existing.setAmount(existing.getAmount() + moved);
                    remaining.setAmount(remaining.getAmount() - moved);
                }
            }
            for (int slot = 0; slot < PopulationNpcEquipmentAdapter.CARRIED_SLOTS
                    && remaining.getAmount() > 0; slot++) {
                if (slots.get(slot) != null) continue;
                int moved = Math.min(remaining.getMaxStackSize(), remaining.getAmount());
                ItemStack placed = remaining.clone();
                placed.setAmount(moved);
                slots.set(slot, placed);
                remaining.setAmount(remaining.getAmount() - moved);
            }
            if (remaining.getAmount() > 0) return false;
        }
        return true;
    }

    /**
     * All-or-nothing, receipt-backed deposit for a single world extraction.
     * A transaction ID is committed in the same durable inventory snapshot as
     * its items, so replay after a crash cannot duplicate the grant.
     */
    public synchronized IdempotentDepositResult depositOnce(UUID npcId, UUID transactionId,
                                                             List<ItemStack> incoming,
                                                             long nowEpochMillis) throws IOException {
        requireLoaded();
        Objects.requireNonNull(npcId, "npcId");
        Objects.requireNonNull(transactionId, "transactionId");
        Objects.requireNonNull(incoming, "incoming");
        if (npcs.find(npcId).isEmpty()) throw new IllegalArgumentException("Cannot deposit into an unknown NPC.");
        if (incoming.isEmpty() || nowEpochMillis <= 0L) {
            throw new IllegalArgumentException("A receipt-backed deposit requires items and a positive timestamp.");
        }
        PopulationNpcInventoryRecord current = inventories.get(npcId);
        if (current != null && current.hasDepositReceipt(transactionId)) {
            return new IdempotentDepositResult(true, true, 0, List.of());
        }
        Set<UUID> receipts = current == null ? new LinkedHashSet<>() : new LinkedHashSet<>(current.depositReceipts());
        if (receipts.size() >= 128) {
            return new IdempotentDepositResult(false, false, 0, cloneItems(incoming));
        }

        List<ItemStack> slots = new ArrayList<>(java.util.Collections.nCopies(
                PopulationNpcEquipmentAdapter.TOTAL_SLOTS, null));
        if (current != null) {
            List<ItemStack> old = current.items();
            for (int i = 0; i < Math.min(old.size(), slots.size()); i++) {
                ItemStack item = old.get(i);
                slots.set(i, item == null ? null : item.clone());
            }
        }
        int accepted = 0;
        List<ItemStack> leftovers = new ArrayList<>();
        for (ItemStack supplied : incoming) {
            if (supplied == null || supplied.getType().isAir() || supplied.getAmount() <= 0) continue;
            ItemStack remaining = supplied.clone();
            for (int slot = 0; slot < PopulationNpcEquipmentAdapter.CARRIED_SLOTS
                    && remaining.getAmount() > 0; slot++) {
                ItemStack existing = slots.get(slot);
                if (existing == null || !existing.isSimilar(remaining)) continue;
                int moved = Math.min(Math.max(0, existing.getMaxStackSize() - existing.getAmount()),
                        remaining.getAmount());
                if (moved > 0) {
                    existing.setAmount(existing.getAmount() + moved);
                    remaining.setAmount(remaining.getAmount() - moved);
                    accepted = Math.addExact(accepted, moved);
                }
            }
            for (int slot = 0; slot < PopulationNpcEquipmentAdapter.CARRIED_SLOTS
                    && remaining.getAmount() > 0; slot++) {
                if (slots.get(slot) != null) continue;
                int moved = Math.min(remaining.getMaxStackSize(), remaining.getAmount());
                ItemStack placed = remaining.clone();
                placed.setAmount(moved);
                slots.set(slot, placed);
                remaining.setAmount(remaining.getAmount() - moved);
                accepted = Math.addExact(accepted, moved);
            }
            if (remaining.getAmount() > 0) leftovers.add(remaining);
        }
        if (!leftovers.isEmpty() || accepted == 0) {
            return new IdempotentDepositResult(false, false, 0, cloneItems(incoming));
        }
        receipts.add(transactionId);
        PopulationNpcInventoryRecord updated = PopulationNpcInventoryRecord.fromItems(
                npcId, nowEpochMillis, slots, receipts);
        Map<UUID, PopulationNpcInventoryRecord> next = new LinkedHashMap<>(inventories);
        next.put(npcId, updated);
        persist(next);
        return new IdempotentDepositResult(false, true, accepted, List.of());
    }

    public synchronized boolean hasDepositReceipt(UUID npcId, UUID transactionId) {
        requireLoaded();
        PopulationNpcInventoryRecord record = inventories.get(Objects.requireNonNull(npcId, "npcId"));
        return record != null && record.hasDepositReceipt(Objects.requireNonNull(transactionId, "transactionId"));
    }

    private static List<ItemStack> cloneItems(List<ItemStack> items) {
        List<ItemStack> copy = new ArrayList<>(items.size());
        for (ItemStack item : items) copy.add(item == null ? null : item.clone());
        return java.util.Collections.unmodifiableList(copy);
    }

    public record IdempotentDepositResult(boolean alreadyApplied, boolean committed,
                                          int acceptedItems, List<ItemStack> leftovers) {
        public IdempotentDepositResult {
            if (acceptedItems < 0) throw new IllegalArgumentException("Accepted item count cannot be negative.");
            Objects.requireNonNull(leftovers, "leftovers");
            leftovers = cloneItems(leftovers);
        }
    }

    public record DepositResult(int acceptedItems, List<ItemStack> leftovers) {
        public DepositResult {
            if (acceptedItems < 0) throw new IllegalArgumentException("Accepted item count cannot be negative.");
            Objects.requireNonNull(leftovers, "leftovers");
            List<ItemStack> copy = new ArrayList<>(leftovers.size());
            for (ItemStack item : leftovers) copy.add(item == null ? null : item.clone());
            leftovers = java.util.Collections.unmodifiableList(copy);
        }
    }

    public synchronized boolean remove(UUID npcId) throws IOException {
        requireLoaded();
        Objects.requireNonNull(npcId, "npcId");
        PopulationNpcInventoryRecord existing = inventories.get(npcId);
        if (existing == null) return false;
        boolean containsItems = existing.items().stream()
                .anyMatch(item -> item != null && !item.getType().isAir() && item.getAmount() > 0);
        if (containsItems || !existing.depositReceipts().isEmpty()) {
            throw new IllegalStateException("Cannot remove an NPC inventory with items or transaction receipts; archive it first.");
        }
        Map<UUID, PopulationNpcInventoryRecord> next = new LinkedHashMap<>(inventories);
        next.remove(npcId);
        persist(next);
        return true;
    }

    public synchronized Map<UUID, PopulationNpcInventoryRecord> snapshot() {
        requireLoaded();
        return Map.copyOf(inventories);
    }

    private void persist(Map<UUID, PopulationNpcInventoryRecord> next) throws IOException {
        repository.saveAll(new ArrayList<>(next.values()));
        inventories.clear();
        inventories.putAll(next);
    }

    private void requireLoaded() {
        if (!loaded) throw new IllegalStateException("NPC inventory directory must load before use.");
    }
}
