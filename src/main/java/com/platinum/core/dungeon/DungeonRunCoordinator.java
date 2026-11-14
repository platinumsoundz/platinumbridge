package com.platinum.core.dungeon;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Bounded, server-authoritative lifecycle for cooperative dungeon runs.
 * The coordinator owns no world blocks or entities; encounter adapters attach
 * their spawned mobs to the shared Encounter Director. Active runs are never
 * resumed after a restart and therefore cannot replay a reward.
 */
public final class DungeonRunCoordinator {
    public enum State { LOBBY, ACTIVE, COMPLETED, FAILED, CANCELLED, INTERRUPTED }
    public enum Access { PUBLIC, PRIVATE }
    public record Snapshot(String id, String dungeonId, UUID leader, Set<UUID> participants,
                           int wave, int totalWaves, State state, Access access, long createdAt,
                           long updatedAt, long expiresAt) {
        public Snapshot { participants = Set.copyOf(participants); }
    }

    public static final int MAXIMUM_ACTIVE_RUNS = 64;
    public static final int MAXIMUM_PARTICIPANTS = 5;
    public static final int MAXIMUM_WAVES = 12;
    public static final long MINIMUM_TIMEOUT_MILLIS = 60_000L;
    public static final long MAXIMUM_TIMEOUT_MILLIS = 7_200_000L;

    private final Map<String, MutableRun> runs = new LinkedHashMap<>();

    public synchronized Snapshot create(String id, String dungeonId, UUID leader,
                                         int totalWaves, long now, long timeoutMillis) {
        return create(id, dungeonId, leader, totalWaves, now, timeoutMillis, Access.PUBLIC);
    }

    public synchronized Snapshot create(String id, String dungeonId, UUID leader,
                                         int totalWaves, long now, long timeoutMillis, Access access) {
        final String safeId;
        final String safeDungeon;
        try {
            safeId = normalize(id);
            safeDungeon = normalize(dungeonId);
        } catch (IllegalArgumentException invalidId) {
            return null;
        }
        if (leader == null || access == null || totalWaves < 1 || totalWaves > MAXIMUM_WAVES
                || now < 0L || timeoutMillis < MINIMUM_TIMEOUT_MILLIS
                || timeoutMillis > MAXIMUM_TIMEOUT_MILLIS || runs.containsKey(safeId)) return null;
        prune();
        if (activeCount() >= MAXIMUM_ACTIVE_RUNS || runs.size() >= MAXIMUM_ACTIVE_RUNS * 4) return null;
        long expiresAt;
        try { expiresAt = Math.addExact(now, timeoutMillis); }
        catch (ArithmeticException overflow) { return null; }
        MutableRun run = new MutableRun(safeId, safeDungeon, leader, totalWaves, now, expiresAt, access);
        run.participants.add(leader);
        runs.put(safeId, run);
        return run.snapshot();
    }

    public synchronized boolean invite(String id, UUID actor, UUID player, long now) {
        MutableRun run = find(id);
        if (run == null || actor == null || player == null || actor.equals(player)
                || !actor.equals(run.leader) || run.access != Access.PRIVATE
                || run.state != State.LOBBY || now < run.updatedAt || now >= run.expiresAt
                || run.participants.size() >= MAXIMUM_PARTICIPANTS
                || run.participants.contains(player)) return false;
        return run.invited.add(player);
    }

    public synchronized boolean join(String id, UUID player, long now) {
        MutableRun run = find(id);
        if (run == null || player == null || now < run.updatedAt || now >= run.expiresAt
                || run.state != State.LOBBY || run.participants.size() >= MAXIMUM_PARTICIPANTS
                || (run.access == Access.PRIVATE && !run.invited.contains(player))) return false;
        if (!run.participants.add(player)) return false;
        run.invited.remove(player);
        run.updatedAt = now;
        return true;
    }

    public synchronized boolean leave(String id, UUID player, long now) {
        MutableRun run = find(id);
        if (run == null || player == null || now < run.updatedAt || now >= run.expiresAt
                || run.state == State.COMPLETED || run.state == State.FAILED
                || run.state == State.CANCELLED || run.state == State.INTERRUPTED
                || !run.participants.contains(player)) return false;
        if (player.equals(run.leader)) {
            run.state = State.CANCELLED;
            run.updatedAt = now;
            return true;
        }
        run.participants.remove(player);
        run.updatedAt = now;
        return true;
    }

    public synchronized boolean start(String id, UUID actor, long now) {
        MutableRun run = find(id);
        if (run == null || actor == null || !actor.equals(run.leader)
                || run.state != State.LOBBY || now < run.updatedAt || now >= run.expiresAt) return false;
        run.state = State.ACTIVE;
        run.updatedAt = now;
        return true;
    }

    public synchronized boolean advanceWave(String id, long remainingHostiles, long now) {
        MutableRun run = find(id);
        if (run == null || run.state != State.ACTIVE || remainingHostiles != 0L
                || now < run.updatedAt || now >= run.expiresAt || run.wave >= run.totalWaves) return false;
        run.wave++;
        run.updatedAt = now;
        if (run.wave >= run.totalWaves) run.state = State.COMPLETED;
        return true;
    }

    public synchronized boolean fail(String id, long now) {
        MutableRun run = find(id);
        if (run == null || run.state != State.ACTIVE || now < run.updatedAt || now >= run.expiresAt) return false;
        run.state = State.FAILED;
        run.updatedAt = now;
        return true;
    }

    public synchronized List<Snapshot> expire(long now) {
        if (now < 0L) return List.of();
        List<Snapshot> expired = new ArrayList<>();
        for (MutableRun run : runs.values()) {
            if ((run.state == State.LOBBY || run.state == State.ACTIVE)
                    && now >= run.updatedAt && now >= run.expiresAt) {
                run.state = State.INTERRUPTED;
                run.updatedAt = now;
                expired.add(run.snapshot());
            }
        }
        prune();
        return List.copyOf(expired);
    }

    public synchronized Snapshot snapshot(String id) {
        MutableRun run = find(id);
        return run == null ? null : run.snapshot();
    }

    /** Private lobbies that have an outstanding invitation for this player. */
    public synchronized List<Snapshot> invitedRuns(UUID player) {
        if (player == null) return List.of();
        return runs.values().stream()
                .filter(run -> run.state == State.LOBBY && run.access == Access.PRIVATE
                        && run.invited.contains(player))
                .map(MutableRun::snapshot).toList();
    }

    public synchronized List<Snapshot> allRuns() {
        return runs.values().stream().map(MutableRun::snapshot).toList();
    }

    /**
     * Restores bounded history after a restart. Any previously active lobby/run is
     * converted to INTERRUPTED so it can never silently resume or replay a reward.
     */
    public synchronized boolean restoreInterrupted(List<Snapshot> snapshots) {
        if (snapshots == null || snapshots.size() > MAXIMUM_ACTIVE_RUNS * 4) return false;
        Map<String, MutableRun> restored = new LinkedHashMap<>();
        for (Snapshot snapshot : snapshots) {
            if (snapshot == null || snapshot.leader() == null || snapshot.access() == null
                    || snapshot.participants() == null || snapshot.participants().isEmpty()
                    || snapshot.participants().size() > MAXIMUM_PARTICIPANTS
                    || snapshot.participants().stream().anyMatch(java.util.Objects::isNull)
                    || snapshot.totalWaves() < 1 || snapshot.totalWaves() > MAXIMUM_WAVES
                    || snapshot.wave() < 0 || snapshot.wave() > snapshot.totalWaves()
                    || snapshot.createdAt() < 0L || snapshot.updatedAt() < snapshot.createdAt()
                    || snapshot.expiresAt() <= snapshot.createdAt()) return false;
            final String id;
            final String dungeonId;
            try {
                id = normalize(snapshot.id());
                dungeonId = normalize(snapshot.dungeonId());
            } catch (IllegalArgumentException invalid) {
                return false;
            }
            if (!snapshot.participants().contains(snapshot.leader())
                    || restored.containsKey(id) || snapshot.state() == null) return false;
            State restoredState = snapshot.state() == State.LOBBY || snapshot.state() == State.ACTIVE
                    ? State.INTERRUPTED : snapshot.state();
            MutableRun run = new MutableRun(id, dungeonId, snapshot.leader(),
                    snapshot.totalWaves(), snapshot.createdAt(), snapshot.expiresAt(), snapshot.access());
            run.participants.clear();
            run.participants.addAll(snapshot.participants());
            run.wave = snapshot.wave();
            run.state = restoredState;
            run.updatedAt = snapshot.updatedAt();
            restored.put(id, run);
        }
        runs.clear();
        runs.putAll(restored);
        return true;
    }

    public synchronized List<Snapshot> activeRuns() {
        return runs.values().stream()
                .filter(run -> run.state == State.LOBBY || run.state == State.ACTIVE)
                .map(MutableRun::snapshot).toList();
    }

    public synchronized int activeCount() {
        return (int) runs.values().stream()
                .filter(run -> run.state == State.LOBBY || run.state == State.ACTIVE).count();
    }

    /** Clean shutdown interrupts active runs; terminal states remain available for audit. */
    public synchronized void interruptAll(long now) {
        for (MutableRun run : runs.values()) {
            if (run.state == State.LOBBY || run.state == State.ACTIVE) {
                run.state = State.INTERRUPTED;
                run.updatedAt = Math.max(run.updatedAt, now);
            }
        }
        prune();
    }

    private MutableRun find(String id) {
        try { return runs.get(normalize(id)); }
        catch (IllegalArgumentException invalid) { return null; }
    }

    private void prune() {
        if (runs.size() < MAXIMUM_ACTIVE_RUNS * 4) return;
        runs.entrySet().removeIf(entry -> {
            State state = entry.getValue().state;
            return state != State.LOBBY && state != State.ACTIVE
                    && runs.size() > MAXIMUM_ACTIVE_RUNS * 3;
        });
    }

    private static String normalize(String value) {
        if (value == null) throw new IllegalArgumentException("ID is required.");
        String normalized = value.trim().toLowerCase(java.util.Locale.ROOT);
        if (!normalized.matches("[a-z0-9][a-z0-9._-]{0,63}")) {
            throw new IllegalArgumentException("Invalid ID.");
        }
        return normalized;
    }

    private static final class MutableRun {
        final String id;
        final String dungeonId;
        final UUID leader;
        final int totalWaves;
        final long createdAt;
        final long expiresAt;
        final Set<UUID> participants = new LinkedHashSet<>();
        final Set<UUID> invited = new LinkedHashSet<>();
        final Access access;
        int wave;
        State state = State.LOBBY;
        long updatedAt;

        MutableRun(String id, String dungeonId, UUID leader, int totalWaves, long createdAt, long expiresAt, Access access) {
            this.id = id; this.dungeonId = dungeonId; this.leader = leader;
            this.totalWaves = totalWaves; this.createdAt = createdAt;
            this.updatedAt = createdAt; this.expiresAt = expiresAt; this.access = access;
        }
        Snapshot snapshot() {
            return new Snapshot(id, dungeonId, leader, participants, wave, totalWaves,
                    state, access, createdAt, updatedAt, expiresAt);
        }
    }
}
