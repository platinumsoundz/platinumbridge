package com.platinum.core.dungeon;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Bounded, server-authoritative objective and checkpoint ledger for one dungeon run.
 * This tracker is intentionally in-memory; durable restart recovery is a separate
 * feature and must not be inferred from a checkpoint marker.
 */
public final class DungeonObjectiveTracker {
    public enum Type { DEFEAT_ENEMIES, DEFEAT_BOSS, COLLECT_ITEMS, ACTIVATE, SURVIVE }
    public enum State { ACTIVE, COMPLETE, FAILED }

    public record Definition(String id, Type type, int target) { }
    public record ObjectiveSnapshot(String id, Type type, int target, int progress, State state) { }
    public record Snapshot(String runId, Set<UUID> participants, List<ObjectiveSnapshot> objectives,
                           String checkpointId, State state, long createdAt, long updatedAt) {
        public Snapshot {
            participants = Set.copyOf(participants);
            objectives = List.copyOf(objectives);
        }
    }

    public static final int MAXIMUM_RUNS = 64;
    public static final int MAXIMUM_PARTICIPANTS = 5;
    public static final int MAXIMUM_OBJECTIVES = 12;
    public static final int MAXIMUM_TARGET = 10_000;
    public static final int MAXIMUM_INCREMENT = 1_000;

    private final Map<String, MutableRun> runs = new LinkedHashMap<>();

    public synchronized Snapshot create(String runId, Set<UUID> participants,
                                         List<Definition> definitions, long now) {
        String id = normalize(runId);
        if (id == null || participants == null || participants.isEmpty()
                || participants.size() > MAXIMUM_PARTICIPANTS
                || participants.stream().anyMatch(java.util.Objects::isNull)
                || definitions == null || definitions.isEmpty()
                || definitions.size() > MAXIMUM_OBJECTIVES || now < 0L
                || runs.containsKey(id)) return null;
        pruneTerminalRuns();
        if (runs.size() >= MAXIMUM_RUNS) return null;
        LinkedHashMap<String, MutableObjective> objectives = new LinkedHashMap<>();
        for (Definition definition : definitions) {
            if (definition == null || definition.type() == null
                    || definition.target() < 1 || definition.target() > MAXIMUM_TARGET) return null;
            String objectiveId = normalize(definition.id());
            if (objectiveId == null || objectives.containsKey(objectiveId)) return null;
            objectives.put(objectiveId, new MutableObjective(objectiveId, definition.type(), definition.target()));
        }
        MutableRun run = new MutableRun(id, participants, objectives, now);
        runs.put(id, run);
        return run.snapshot();
    }

    public synchronized boolean contribute(String runId, String objectiveId, UUID player,
                                             int amount, long now) {
        MutableRun run = find(runId);
        String key = normalize(objectiveId);
        if (run == null || key == null || player == null || !run.participants.contains(player)
                || run.state != State.ACTIVE || amount < 1 || amount > MAXIMUM_INCREMENT
                || now < run.updatedAt) return false;
        MutableObjective objective = run.objectives.get(key);
        if (objective == null || objective.state != State.ACTIVE) return false;
        objective.progress = Math.min(objective.target, objective.progress + amount);
        if (objective.progress >= objective.target) objective.state = State.COMPLETE;
        run.updatedAt = now;
        return true;
    }

    /** Records a named checkpoint only after its required objective is complete. */
    public synchronized boolean recordCheckpoint(String runId, String checkpointId,
                                                    String requiredObjectiveId, UUID player, long now) {
        MutableRun run = find(runId);
        String checkpoint = normalize(checkpointId);
        String required = normalize(requiredObjectiveId);
        if (run == null || checkpoint == null || required == null || player == null
                || !run.participants.contains(player) || run.state != State.ACTIVE
                || now < run.updatedAt) return false;
        MutableObjective objective = run.objectives.get(required);
        if (objective == null || objective.state != State.COMPLETE) return false;
        run.checkpointId = checkpoint;
        run.updatedAt = now;
        return true;
    }

    public synchronized boolean complete(String runId, long now) {
        MutableRun run = find(runId);
        if (run == null || run.state != State.ACTIVE || now < run.updatedAt
                || run.objectives.values().stream().anyMatch(objective -> objective.state != State.COMPLETE)) return false;
        run.state = State.COMPLETE;
        run.updatedAt = now;
        return true;
    }

    public synchronized boolean fail(String runId, long now) {
        MutableRun run = find(runId);
        if (run == null || run.state != State.ACTIVE || now < run.updatedAt) return false;
        run.state = State.FAILED;
        run.updatedAt = now;
        return true;
    }

    public synchronized Snapshot snapshot(String runId) {
        MutableRun run = find(runId);
        return run == null ? null : run.snapshot();
    }

    public synchronized void interruptAll(long now) {
        for (MutableRun run : runs.values()) {
            if (run.state == State.ACTIVE) {
                run.state = State.FAILED;
                run.updatedAt = Math.max(run.updatedAt, now);
            }
        }
    }

    private void pruneTerminalRuns() {
        if (runs.size() < MAXIMUM_RUNS) return;
        var iterator = runs.entrySet().iterator();
        while (iterator.hasNext() && runs.size() >= MAXIMUM_RUNS) {
            MutableRun run = iterator.next().getValue();
            if (run.state != State.ACTIVE) iterator.remove();
        }
    }

    private MutableRun find(String runId) {
        String id = normalize(runId);
        return id == null ? null : runs.get(id);
    }

    private static String normalize(String value) {
        if (value == null) return null;
        String id = value.trim().toLowerCase(java.util.Locale.ROOT);
        return id.matches("[a-z0-9][a-z0-9._-]{0,63}") ? id : null;
    }

    private static final class MutableObjective {
        final String id;
        final Type type;
        final int target;
        int progress;
        State state = State.ACTIVE;
        MutableObjective(String id, Type type, int target) {
            this.id = id; this.type = type; this.target = target;
        }
        ObjectiveSnapshot snapshot() {
            return new ObjectiveSnapshot(id, type, target, progress, state);
        }
    }

    private static final class MutableRun {
        final String id;
        final Set<UUID> participants = new LinkedHashSet<>();
        final Map<String, MutableObjective> objectives;
        final long createdAt;
        long updatedAt;
        String checkpointId = "";
        State state = State.ACTIVE;
        MutableRun(String id, Set<UUID> participants,
                   Map<String, MutableObjective> objectives, long now) {
            this.id = id; this.participants.addAll(participants);
            this.objectives = new LinkedHashMap<>(objectives);
            this.createdAt = now; this.updatedAt = now;
        }
        Snapshot snapshot() {
            List<ObjectiveSnapshot> values = new ArrayList<>();
            objectives.values().forEach(objective -> values.add(objective.snapshot()));
            return new Snapshot(id, participants, values, checkpointId, state, createdAt, updatedAt);
        }
    }
}
