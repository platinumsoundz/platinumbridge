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
        for (UUID npcId : restored.keySet()) {
            if (npcs.find(npcId).isEmpty()) {
                throw new IOException("NPC inventory references an unknown identity: " + npcId);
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
        PopulationNpcInventoryRecord record = PopulationNpcInventoryRecord.fromItems(
                npcId, nowEpochMillis, Objects.requireNonNull(items, "items"));
        Map<UUID, PopulationNpcInventoryRecord> next = new LinkedHashMap<>(inventories);
        next.put(npcId, record);
        persist(next);
    }

    public synchronized boolean remove(UUID npcId) throws IOException {
        requireLoaded();
        if (!inventories.containsKey(Objects.requireNonNull(npcId, "npcId"))) return false;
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
