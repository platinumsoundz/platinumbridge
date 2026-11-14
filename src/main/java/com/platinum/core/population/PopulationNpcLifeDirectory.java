package com.platinum.core.population;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Persist-before-publish lifecycle state for NPC defeat and safe respawn. */
public final class PopulationNpcLifeDirectory {
    private static final long MAX_RESPAWN_DELAY_MILLIS = 7L * 24L * 60L * 60L * 1000L;

    private final PopulationNpcLifeRepository repository;
    private final PopulationNpcDirectory npcs;
    private final Map<UUID, PopulationNpcLifeState> states = new LinkedHashMap<>();
    private final java.util.PriorityQueue<DueEntry> dueRespawns =
            new java.util.PriorityQueue<>(java.util.Comparator.comparingLong(DueEntry::dueAtEpochMillis)
                    .thenComparingLong(DueEntry::sequence));
    private final java.util.ArrayDeque<UUID> recoveryReviews = new java.util.ArrayDeque<>();
    private long queueSequence;
    private boolean loaded;

    private record DueEntry(long dueAtEpochMillis, long sequence, UUID npcId) { }

    public PopulationNpcLifeDirectory(PopulationNpcLifeRepository repository,
                                     PopulationNpcDirectory npcs) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.npcs = Objects.requireNonNull(npcs, "npcs");
    }

    public synchronized void load() throws IOException {
        if (!npcs.isLoaded()) throw new IllegalStateException("NPC identities must load before life states.");
        Map<UUID, PopulationNpcLifeState> restored = repository.loadAll();
        for (UUID npcId : restored.keySet()) {
            if (npcs.find(npcId).isEmpty()) {
                throw new IOException("NPC life-state references an unknown identity: " + npcId);
            }
        }
        states.clear();
        states.putAll(restored);
        rebuildQueues(restored);
        loaded = true;
    }

    public synchronized boolean isLoaded() { return loaded; }

    public synchronized Optional<PopulationNpcLifeState> find(UUID npcId) {
        requireLoaded();
        return Optional.ofNullable(states.get(Objects.requireNonNull(npcId, "npcId")));
    }

    public synchronized PopulationNpcLifeState.Status status(UUID npcId) {
        requireLoaded();
        if (npcs.find(Objects.requireNonNull(npcId, "npcId")).isEmpty()) {
            throw new IllegalArgumentException("Unknown NPC identity.");
        }
        PopulationNpcLifeState state = states.get(npcId);
        return state == null ? PopulationNpcLifeState.Status.ACTIVE : state.status();
    }

    /** Persists an initial-spawn intent before the runtime entity is created. */
    public synchronized PopulationNpcLifeState beginSpawnAttempt(UUID npcId, long nowEpochMillis,
                                                                  String homeWorldKey,
                                                                  int x, int y, int z) throws IOException {
        requireLoaded();
        if (npcs.find(Objects.requireNonNull(npcId, "npcId")).isEmpty()) {
            throw new IllegalArgumentException("Cannot spawn an unknown NPC identity.");
        }
        if (states.containsKey(npcId)) {
            throw new IllegalStateException("NPC already has a durable life/spawn state.");
        }
        PopulationNpcLifeState intent = PopulationNpcLifeState.spawnReview(
                npcId, nowEpochMillis, homeWorldKey, x, y, z);
        Map<UUID, PopulationNpcLifeState> next = new LinkedHashMap<>(states);
        next.put(npcId, intent);
        persist(next);
        return intent;
    }

    public synchronized PopulationNpcLifeState markDefeated(UUID npcId, long nowEpochMillis,
                                                              long respawnDelayMillis,
                                                              String deathWorldKey, int x, int y, int z,
                                                              String deathCause) throws IOException {
        requireLoaded();
        if (npcs.find(Objects.requireNonNull(npcId, "npcId")).isEmpty()) {
            throw new IllegalArgumentException("Cannot defeat an unknown NPC identity.");
        }
        if (respawnDelayMillis < 0L || respawnDelayMillis > MAX_RESPAWN_DELAY_MILLIS) {
            throw new IllegalArgumentException("NPC respawn delay must be between zero and seven days.");
        }
        PopulationNpcLifeState current = states.get(npcId);
        if (current != null && current.status() != PopulationNpcLifeState.Status.ACTIVE) {
            throw new IllegalStateException("NPC already has an unresolved defeat/respawn state.");
        }
        PopulationNpcLifeState nextState = PopulationNpcLifeState.defeated(npcId, nowEpochMillis,
                respawnDelayMillis, deathWorldKey, x, y, z, deathCause);
        Map<UUID, PopulationNpcLifeState> next = new LinkedHashMap<>(states);
        next.put(npcId, nextState);
        persist(next);
        return nextState;
    }

    public synchronized PopulationNpcLifeState requireReview(UUID npcId, long nowEpochMillis) throws IOException {
        requireLoaded();
        PopulationNpcLifeState current = states.get(Objects.requireNonNull(npcId, "npcId"));
        if (current == null) throw new IllegalArgumentException("NPC has no saved defeat state.");
        PopulationNpcLifeState updated = current.requireReview(nowEpochMillis);
        Map<UUID, PopulationNpcLifeState> next = new LinkedHashMap<>(states);
        next.put(npcId, updated);
        persist(next);
        return updated;
    }

    public synchronized PopulationNpcLifeState markActive(UUID npcId, long nowEpochMillis) throws IOException {
        requireLoaded();
        PopulationNpcLifeState current = states.get(Objects.requireNonNull(npcId, "npcId"));
        if (current == null) throw new IllegalArgumentException("NPC has no saved defeat state.");
        PopulationNpcLifeState updated = current.markActive(nowEpochMillis);
        Map<UUID, PopulationNpcLifeState> next = new LinkedHashMap<>(states);
        next.put(npcId, updated);
        persist(next);
        return updated;
    }

    public synchronized Map<UUID, PopulationNpcLifeState> dueRespawns(long nowEpochMillis) {
        return dueRespawns(nowEpochMillis, PopulationNpcRepository.MAX_NPCS);
    }

    /** Returns only due records from a deadline queue; future records are not scanned. */
    public synchronized Map<UUID, PopulationNpcLifeState> dueRespawns(
            long nowEpochMillis, int maximumRecords) {
        requireLoaded();
        if (maximumRecords < 1 || maximumRecords > PopulationNpcRepository.MAX_NPCS) {
            throw new IllegalArgumentException("Due-respawn page size is outside the supported bound.");
        }
        Map<UUID, PopulationNpcLifeState> due = new LinkedHashMap<>();
        java.util.List<DueEntry> deferred = new ArrayList<>();
        while (due.size() < maximumRecords && !dueRespawns.isEmpty()
                && dueRespawns.peek().dueAtEpochMillis() <= nowEpochMillis) {
            DueEntry entry = dueRespawns.poll();
            PopulationNpcLifeState state = states.get(entry.npcId());
            if (state == null || state.status() != PopulationNpcLifeState.Status.RESPAWN_PENDING
                    || state.respawnAtEpochMillis() != entry.dueAtEpochMillis()) continue;
            due.put(entry.npcId(), state);
            deferred.add(new DueEntry(entry.dueAtEpochMillis(), queueSequence++, entry.npcId()));
        }
        dueRespawns.addAll(deferred);
        return Map.copyOf(due);
    }

    /** Rotates through only the records already marked for recovery review. */
    public synchronized Map<UUID, PopulationNpcLifeState> recoveryReviews(int maximumRecords) {
        requireLoaded();
        if (maximumRecords < 1 || maximumRecords > PopulationNpcRepository.MAX_NPCS) {
            throw new IllegalArgumentException("Recovery-review page size is outside the supported bound.");
        }
        Map<UUID, PopulationNpcLifeState> result = new LinkedHashMap<>();
        int inspected = Math.min(maximumRecords, recoveryReviews.size());
        for (int i = 0; i < inspected; i++) {
            UUID npcId = recoveryReviews.removeFirst();
            PopulationNpcLifeState state = states.get(npcId);
            if (state != null && state.status() == PopulationNpcLifeState.Status.RECOVERY_REVIEW) {
                result.put(npcId, state);
                recoveryReviews.addLast(npcId);
            }
        }
        return Map.copyOf(result);
    }

    public synchronized Map<UUID, PopulationNpcLifeState> snapshot() {
        requireLoaded();
        return Map.copyOf(states);
    }

    private void persist(Map<UUID, PopulationNpcLifeState> next) throws IOException {
        repository.saveAll(new ArrayList<>(next.values()));
        states.clear();
        states.putAll(next);
        rebuildQueues(next);
    }

    private void rebuildQueues(Map<UUID, PopulationNpcLifeState> source) {
        dueRespawns.clear();
        recoveryReviews.clear();
        queueSequence = 0L;
        for (PopulationNpcLifeState state : source.values()) {
            if (state.status() == PopulationNpcLifeState.Status.RESPAWN_PENDING) {
                dueRespawns.add(new DueEntry(state.respawnAtEpochMillis(), queueSequence++, state.npcId()));
            } else if (state.status() == PopulationNpcLifeState.Status.RECOVERY_REVIEW) {
                recoveryReviews.addLast(state.npcId());
            }
        }
    }

    private void requireLoaded() {
        if (!loaded) throw new IllegalStateException("NPC life-state directory must load before use.");
    }
}
