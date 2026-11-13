package com.platinum.core.population;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Transactional in-memory directory for durable Living Population identities.
 * Every mutation is persisted before it becomes visible in the directory.
 */
public final class PopulationNpcDirectory {
    private final PopulationNpcRepository repository;
    private final Map<UUID, PopulationNpcIdentity> identities = new LinkedHashMap<>();
    private boolean loaded;

    public PopulationNpcDirectory(PopulationNpcRepository repository) {
        this.repository = Objects.requireNonNull(repository, "repository");
    }

    public void load() throws IOException {
        Map<UUID, PopulationNpcIdentity> restored = repository.loadAll();
        identities.clear();
        identities.putAll(restored);
        loaded = true;
    }

    public boolean isLoaded() {
        return loaded;
    }

    public int size() {
        requireLoaded();
        return identities.size();
    }

    public Map<UUID, PopulationNpcIdentity> snapshot() {
        requireLoaded();
        return Map.copyOf(identities);
    }

    public Optional<PopulationNpcIdentity> find(UUID npcId) {
        requireLoaded();
        return Optional.ofNullable(identities.get(Objects.requireNonNull(npcId, "npcId")));
    }

    public void register(PopulationNpcIdentity identity) throws IOException {
        requireLoaded();
        Objects.requireNonNull(identity, "identity");
        if (identities.containsKey(identity.npcId())) {
            throw new IllegalStateException("Living Population NPC identity already exists: " + identity.npcId());
        }
        if (identities.size() >= PopulationNpcRepository.MAX_NPCS) {
            throw new IllegalStateException("Living Population NPC capacity reached.");
        }
        Map<UUID, PopulationNpcIdentity> next = new LinkedHashMap<>(identities);
        next.put(identity.npcId(), identity);
        persistThenReplace(next);
    }

    /** Replaces mutable role/faction/name/home data without changing permanent UUID identity. */
    public void update(PopulationNpcIdentity replacement) throws IOException {
        requireLoaded();
        Objects.requireNonNull(replacement, "replacement");
        if (!identities.containsKey(replacement.npcId())) {
            throw new IllegalArgumentException("Cannot update an unknown Living Population NPC.");
        }
        Map<UUID, PopulationNpcIdentity> next = new LinkedHashMap<>(identities);
        next.put(replacement.npcId(), replacement);
        persistThenReplace(next);
    }

    public boolean remove(UUID npcId) throws IOException {
        requireLoaded();
        Objects.requireNonNull(npcId, "npcId");
        if (!identities.containsKey(npcId)) return false;
        Map<UUID, PopulationNpcIdentity> next = new LinkedHashMap<>(identities);
        next.remove(npcId);
        persistThenReplace(next);
        return true;
    }

    private void persistThenReplace(Map<UUID, PopulationNpcIdentity> next) throws IOException {
        repository.saveAll(new ArrayList<>(next.values()));
        identities.clear();
        identities.putAll(next);
    }

    private void requireLoaded() {
        if (!loaded) throw new IllegalStateException("Living Population directory must load before use.");
    }
}
