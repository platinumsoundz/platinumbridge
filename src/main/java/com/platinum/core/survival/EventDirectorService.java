package com.platinum.core.survival;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Bounded, non-world-mutating event lifecycle and participation rules.
 *
 * This domain service deliberately does not edit blocks, load chunks, spawn
 * entities, award items or touch Bukkit state. Runtime adapters must perform
 * those actions only after the event's safety and acceptance gates are met.
 */
public final class EventDirectorService {
    public enum Kind {
        BLOOD_MOON, ACID_RAIN, ZOMBIE_HORDE, SUPPLY_DROP, BLIZZARD,
        HEATWAVE, TOXIC_FOG, DROUGHT, FLOOD, METEOR_SHOWER
    }

    public enum Status { SCHEDULED, WARNING, ACTIVE, PAUSED, RESOLUTION, COMPLETED, CANCELLED }

    public record Region(UUID worldId, int minX, int minY, int minZ,
                         int maxX, int maxY, int maxZ) {
        public Region {
            Objects.requireNonNull(worldId, "worldId");
            if (minX > maxX || minY > maxY || minZ > maxZ) {
                throw new IllegalArgumentException("Region minimum bounds must not exceed maximum bounds.");
            }
            if (Math.abs((long) minX) > 30_000_000L || Math.abs((long) maxX) > 30_000_000L
                    || Math.abs((long) minZ) > 30_000_000L || Math.abs((long) maxZ) > 30_000_000L) {
                throw new IllegalArgumentException("Event region exceeds Minecraft's safe coordinate bounds.");
            }
            long x = (long) maxX - minX + 1L;
            long y = (long) maxY - minY + 1L;
            long z = (long) maxZ - minZ + 1L;
            if (x > 512L || y > 128L || z > 512L || x * y * z > MAX_REGION_BLOCKS) {
                throw new IllegalArgumentException("Event region exceeds the safe volume limit.");
            }
        }

        public boolean overlaps(Region other) {
            if (!worldId.equals(other.worldId)) return false;
            return minX <= other.maxX && maxX >= other.minX
                    && minY <= other.maxY && maxY >= other.minY
                    && minZ <= other.maxZ && maxZ >= other.minZ;
        }

        public long volume() {
            return ((long) maxX - minX + 1L) * ((long) maxY - minY + 1L)
                    * ((long) maxZ - minZ + 1L);
        }
    }

    public record Plan(UUID id, Kind kind, Region region, int intensity,
                       long scheduledAtMillis, long warningMillis,
                       long activeMillis, long resolutionMillis) {
        public Plan {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(kind, "kind");
            Objects.requireNonNull(region, "region");
            if (intensity < 1 || intensity > 5) throw new IllegalArgumentException("Intensity must be 1–5.");
            if (scheduledAtMillis < 0L || warningMillis < 0L || warningMillis > MAX_WARNING_MILLIS
                    || activeMillis < MIN_ACTIVE_MILLIS || activeMillis > MAX_ACTIVE_MILLIS
                    || resolutionMillis < 0L || resolutionMillis > MAX_RESOLUTION_MILLIS) {
                throw new IllegalArgumentException("Event timing is outside the safe limits.");
            }
            Math.addExact(Math.addExact(Math.addExact(scheduledAtMillis, warningMillis), activeMillis),
                    resolutionMillis);
        }
    }

    public record Snapshot(Plan plan, Status status, long phaseStartedAtMillis,
                          long pausedAtMillis, double totalContribution,
                          int participants, int rewardClaims) { }

    public record PersistedEvent(Plan plan, Status status, long phaseStartedAtMillis,
                                 long pausedAtMillis, long timelineOffset,
                                 Map<UUID, Double> contributions,
                                 Map<UUID, Map<String, Long>> lastActions,
                                 Set<UUID> rewardClaims) {
        public PersistedEvent {
            Objects.requireNonNull(plan, "plan");
            Objects.requireNonNull(status, "status");
            contributions = Map.copyOf(Objects.requireNonNull(contributions, "contributions"));
            Map<UUID, Map<String, Long>> actionsCopy = new HashMap<>();
            Objects.requireNonNull(lastActions, "lastActions").forEach((player, actions) ->
                    actionsCopy.put(Objects.requireNonNull(player, "action player"),
                            Map.copyOf(Objects.requireNonNull(actions, "player actions"))));
            lastActions = Map.copyOf(actionsCopy);
            rewardClaims = Set.copyOf(Objects.requireNonNull(rewardClaims, "rewardClaims"));
            if (phaseStartedAtMillis < 0L || pausedAtMillis < 0L
                    || contributions.size() > MAX_PARTICIPANTS
                    || lastActions.size() > MAX_PARTICIPANTS
                    || rewardClaims.size() > MAX_PARTICIPANTS) {
                throw new IllegalArgumentException("Persisted event state exceeds safe bounds.");
            }
            double total = 0.0D;
            for (Map.Entry<UUID, Double> entry : contributions.entrySet()) {
                double value = entry.getValue();
                if (!Double.isFinite(value) || value < 0.0D || value > MAX_PLAYER_CONTRIBUTION) {
                    throw new IllegalArgumentException("Persisted contribution is outside safe bounds.");
                }
                total += value;
            }
            if (!Double.isFinite(total) || total > MAX_PARTICIPANTS * MAX_PLAYER_CONTRIBUTION) {
                throw new IllegalArgumentException("Persisted event total is outside safe bounds.");
            }
            for (Map.Entry<UUID, Map<String, Long>> entry : lastActions.entrySet()) {
                if (!contributions.containsKey(entry.getKey()) || entry.getValue().size() > MAX_ACTIONS_PER_PLAYER
                        || entry.getValue().entrySet().stream().anyMatch(action ->
                                action.getKey() == null || !action.getKey().matches("[a-z0-9._-]{1,48}")
                                        || action.getValue() == null || action.getValue() < 0L)) {
                    throw new IllegalArgumentException("Persisted action history is invalid.");
                }
            }
            if (!contributions.keySet().containsAll(rewardClaims)) {
                throw new IllegalArgumentException("Reward claim has no participant contribution.");
            }
            if ((status == Status.PAUSED) != (pausedAtMillis > 0L)) {
                throw new IllegalArgumentException("Paused timestamp does not match event state.");
            }
            if (safeAdd(plan.scheduledAtMillis(), timelineOffset) < 0L) {
                throw new IllegalArgumentException("Persisted event timeline is negative.");
            }
        }
    }

    private static final long MAX_REGION_BLOCKS = 65_536L;
    private static final long MIN_ACTIVE_MILLIS = 60_000L;
    private static final long MAX_ACTIVE_MILLIS = 6L * 60L * 60L * 1_000L;
    private static final long MAX_WARNING_MILLIS = 30L * 60L * 1_000L;
    private static final long MAX_RESOLUTION_MILLIS = 60L * 60L * 1_000L;
    private static final long ACTION_COOLDOWN_MILLIS = 2_000L;
    private static final long EVENT_REWARD_RETENTION_MILLIS = 7L * 24L * 60L * 60L * 1_000L;
    private static final double MAX_PLAYER_CONTRIBUTION = 10_000.0D;
    private static final int MAX_EVENTS = 32;
    private static final int MAX_PARTICIPANTS = 100;
    private static final int MAX_ACTIONS_PER_PLAYER = 16;

    private static final class RuntimeEvent {
        private final Plan plan;
        private Status status;
        private long phaseStartedAt;
        private long pausedAt;
        private long timelineOffset;
        private double total;
        private final Map<UUID, Double> contributions = new HashMap<>();
        private final Map<UUID, Map<String, Long>> lastActions = new HashMap<>();
        private final Set<UUID> rewardClaims = new HashSet<>();

        private RuntimeEvent(Plan plan) {
            this.plan = plan;
            this.status = Status.SCHEDULED;
            this.phaseStartedAt = plan.scheduledAtMillis();
        }
    }

    private final Map<UUID, RuntimeEvent> events = new HashMap<>();

    /** Adds a scheduled event after checking capacity and overlapping reservations. */
    public synchronized void schedule(Plan plan) {
        validatePlan(plan);
        if (events.size() >= MAX_EVENTS) {
            UUID oldestEvictable = oldestEvictableEvent(System.currentTimeMillis());
            if (oldestEvictable == null) throw new IllegalStateException(
                    "Event schedule is full; unresolved rewards are retained for seven days.");
            events.remove(oldestEvictable);
        }
        events.put(plan.id(), new RuntimeEvent(plan));
    }

    /** Returns a safe preview without reserving a region or changing event state. */
    public synchronized Plan preview(Plan plan) {
        validatePlan(plan);
        return plan;
    }

    private void validatePlan(Plan plan) {
        Objects.requireNonNull(plan, "plan");
        if (events.containsKey(plan.id())) throw new IllegalArgumentException("Event ID already exists.");
        if (events.size() >= MAX_EVENTS && oldestEvictableEvent(System.currentTimeMillis()) == null) {
            throw new IllegalStateException("Event schedule is full; unresolved rewards are retained for seven days.");
        }
        for (RuntimeEvent existing : events.values()) {
            if (!isTerminal(existing.status) && existing.plan.region().overlaps(plan.region())) {
                throw new IllegalStateException("Another non-terminal event already reserves this region.");
            }
        }
    }

    public synchronized boolean startNow(UUID eventId, long nowMillis) {
        RuntimeEvent event = require(eventId);
        if (event.status != Status.SCHEDULED || nowMillis < 0L) return false;
        long warningStart = nowMillis;
        event.status = event.plan.warningMillis() > 0L ? Status.WARNING : Status.ACTIVE;
        event.phaseStartedAt = warningStart;
        event.timelineOffset = Math.subtractExact(nowMillis, event.plan.scheduledAtMillis());
        return true;
    }

    /** Advances warning, active and resolution phases; terminal states never reopen. */
    public synchronized List<Snapshot> tick(long nowMillis) {
        if (nowMillis < 0L) throw new IllegalArgumentException("Time cannot be negative.");
        List<Snapshot> changed = new ArrayList<>();
        for (RuntimeEvent event : events.values()) {
            Status before = event.status;
            long scheduledAt = safeAdd(event.plan.scheduledAtMillis(), event.timelineOffset);
            if (before == Status.SCHEDULED && nowMillis >= scheduledAt) {
                event.status = event.plan.warningMillis() > 0L ? Status.WARNING : Status.ACTIVE;
                event.phaseStartedAt = scheduledAt;
            }
            if (event.status == Status.WARNING
                    && nowMillis >= safeAdd(event.phaseStartedAt, event.plan.warningMillis())) {
                event.status = Status.ACTIVE;
                event.phaseStartedAt = safeAdd(event.phaseStartedAt, event.plan.warningMillis());
            }
            long activeEnd = safeAdd(scheduledAt,
                    safeAdd(event.plan.warningMillis(), event.plan.activeMillis()));
            long resolutionEnd = safeAdd(activeEnd, event.plan.resolutionMillis());
            if (event.status == Status.ACTIVE && nowMillis >= activeEnd) {
                event.status = event.plan.resolutionMillis() > 0L ? Status.RESOLUTION : Status.COMPLETED;
                event.phaseStartedAt = activeEnd;
            }
            if (event.status == Status.RESOLUTION && nowMillis >= resolutionEnd) {
                event.status = Status.COMPLETED;
                event.phaseStartedAt = resolutionEnd;
            }
            if (before != event.status) changed.add(snapshot(event));
        }
        return List.copyOf(changed);
    }

    public synchronized boolean pause(UUID eventId, long nowMillis) {
        RuntimeEvent event = require(eventId);
        if (nowMillis <= 0L) return false;
        tick(nowMillis);
        if (event.status != Status.WARNING && event.status != Status.ACTIVE
                && event.status != Status.RESOLUTION) return false;
        event.status = Status.PAUSED;
        event.pausedAt = nowMillis;
        return true;
    }

    /** Resume shifts the remaining timeline; paused time does not consume event duration. */
    public synchronized boolean resume(UUID eventId, long nowMillis) {
        RuntimeEvent event = require(eventId);
        if (event.status != Status.PAUSED || nowMillis < event.pausedAt) return false;
        long pausedDuration = nowMillis - event.pausedAt;
        // The plan is immutable; shift its effective schedule without rewriting its identity.
        event.timelineOffset = safeAdd(event.timelineOffset, pausedDuration);
        event.phaseStartedAt = safeAdd(event.phaseStartedAt, pausedDuration);
        event.status = statusAt(event, nowMillis);
        event.pausedAt = 0L;
        return true;
    }

    public synchronized boolean cancel(UUID eventId) {
        RuntimeEvent event = require(eventId);
        if (isTerminal(event.status)) return false;
        event.status = Status.CANCELLED;
        return true;
    }

    /**
     * Adds meaningful objective progress. Repeating the same action inside the
     * anti-AFK cooldown is ignored; per-player contribution is capped.
     */
    public synchronized boolean recordContribution(UUID eventId, UUID playerId,
                                                    String actionId, double amount,
                                                    long nowMillis) {
        return recordContribution(eventId, playerId, actionId, amount, nowMillis, ACTION_COOLDOWN_MILLIS);
    }

    public synchronized boolean recordContribution(UUID eventId, UUID playerId,
                                                    String actionId, double amount,
                                                    long nowMillis, long actionCooldownMillis) {
        RuntimeEvent event = require(eventId);
        Objects.requireNonNull(playerId, "playerId");
        if (event.status != Status.ACTIVE || actionId == null
                || !actionId.matches("[a-z0-9._-]{1,48}")
                || !Double.isFinite(amount) || amount <= 0.0D || amount > 100.0D
                || nowMillis < 0L || actionCooldownMillis < 250L || actionCooldownMillis > 60_000L) return false;
        if (!event.contributions.containsKey(playerId)
                && event.contributions.size() >= MAX_PARTICIPANTS) return false;
        Map<String, Long> actions = event.lastActions.computeIfAbsent(playerId, ignored -> new HashMap<>());
        if (!actions.containsKey(actionId) && actions.size() >= MAX_ACTIONS_PER_PLAYER) return false;
        long previous = actions.getOrDefault(actionId, Long.MIN_VALUE);
        if (previous != Long.MIN_VALUE && nowMillis - previous < actionCooldownMillis) return false;
        double before = event.contributions.getOrDefault(playerId, 0.0D);
        double accepted = Math.min(amount, MAX_PLAYER_CONTRIBUTION - before);
        if (accepted <= 0.0D) return false;
        actions.put(actionId, nowMillis);
        event.contributions.put(playerId, before + accepted);
        event.total += accepted;
        return true;
    }

    /** Checks eligibility without consuming the one-time claim. */
    public synchronized boolean canClaimReward(UUID eventId, UUID playerId, double minimumContribution) {
        RuntimeEvent event = require(eventId);
        Objects.requireNonNull(playerId, "playerId");
        return (event.status == Status.RESOLUTION || event.status == Status.COMPLETED)
                && Double.isFinite(minimumContribution) && minimumContribution >= 0.0D
                && event.contributions.containsKey(playerId)
                && event.contributions.getOrDefault(playerId, 0.0D) >= minimumContribution
                && !event.rewardClaims.contains(playerId);
    }

    /** A player may claim once, only after resolution/completion and minimum contribution. */
    public synchronized boolean claimReward(UUID eventId, UUID playerId, double minimumContribution) {
        if (!canClaimReward(eventId, playerId, minimumContribution)) return false;
        return require(eventId).rewardClaims.add(playerId);
    }

    public synchronized List<PersistedEvent> exportState() {
        List<PersistedEvent> result = new ArrayList<>();
        for (RuntimeEvent event : events.values()) {
            Map<UUID, Map<String, Long>> actions = new HashMap<>();
            event.lastActions.forEach((player, values) -> actions.put(player, Map.copyOf(values)));
            result.add(new PersistedEvent(event.plan, event.status, event.phaseStartedAt,
                    event.pausedAt, event.timelineOffset, Map.copyOf(event.contributions),
                    Map.copyOf(actions), Set.copyOf(event.rewardClaims)));
        }
        return List.copyOf(result);
    }

    /** Restores a validated snapshot into an empty director; never merges uncertain state. */
    public synchronized void restoreState(List<PersistedEvent> persisted) {
        Objects.requireNonNull(persisted, "persisted");
        if (!events.isEmpty()) throw new IllegalStateException("Event director state can only be restored once.");
        if (persisted.size() > MAX_EVENTS) throw new IllegalArgumentException("Too many persisted events.");
        Map<UUID, RuntimeEvent> restored = new HashMap<>();
        for (PersistedEvent saved : persisted) {
            Objects.requireNonNull(saved, "persisted event");
            if (restored.containsKey(saved.plan().id())) {
                throw new IllegalArgumentException("Duplicate persisted event ID.");
            }
            RuntimeEvent event = new RuntimeEvent(saved.plan());
            event.status = saved.status();
            event.phaseStartedAt = saved.phaseStartedAtMillis();
            event.pausedAt = saved.pausedAtMillis();
            event.timelineOffset = saved.timelineOffset();
            event.contributions.putAll(saved.contributions());
            saved.lastActions().forEach((player, actions) ->
                    event.lastActions.put(player, new HashMap<>(actions)));
            event.rewardClaims.addAll(saved.rewardClaims());
            event.total = saved.contributions().values().stream().mapToDouble(Double::doubleValue).sum();
            if (!isTerminal(event.status)) {
                for (RuntimeEvent other : restored.values()) {
                    if (!isTerminal(other.status) && other.plan.region().overlaps(event.plan.region())) {
                        throw new IllegalArgumentException("Persisted active event regions overlap.");
                    }
                }
            }
            restored.put(event.plan.id(), event);
        }
        events.putAll(restored);
    }

    public synchronized Snapshot get(UUID eventId) {
        return snapshot(require(eventId));
    }

    public synchronized Set<UUID> participantIds(UUID eventId) {
        return Set.copyOf(require(eventId).contributions.keySet());
    }

    public synchronized double contribution(UUID eventId, UUID playerId) {
        return require(eventId).contributions.getOrDefault(
                Objects.requireNonNull(playerId, "playerId"), 0.0D);
    }

    public synchronized boolean rewardClaimed(UUID eventId, UUID playerId) {
        return require(eventId).rewardClaims.contains(Objects.requireNonNull(playerId, "playerId"));
    }

    public synchronized List<Snapshot> snapshots() {
        return events.values().stream().map(EventDirectorService::snapshot).toList();
    }

    public synchronized boolean hasNonTerminalEvents() {
        return events.values().stream().anyMatch(event -> !isTerminal(event.status));
    }

    public synchronized int nonTerminalCount() {
        return (int) events.values().stream().filter(event -> !isTerminal(event.status)).count();
    }

    private static Snapshot snapshot(RuntimeEvent event) {
        return new Snapshot(event.plan, event.status, event.phaseStartedAt, event.pausedAt,
                event.total, event.contributions.size(), event.rewardClaims.size());
    }

    private UUID oldestEvictableEvent(long nowMillis) {
        return events.values().stream()
                .filter(event -> isEvictable(event, nowMillis))
                .min(java.util.Comparator.comparingLong(event -> event.phaseStartedAt))
                .map(event -> event.plan.id()).orElse(null);
    }

    private static boolean isEvictable(RuntimeEvent event, long nowMillis) {
        if (event.status == Status.CANCELLED) return true;
        if (event.status != Status.COMPLETED) return false;
        if (event.contributions.isEmpty()
                || event.rewardClaims.containsAll(event.contributions.keySet())) return true;
        return nowMillis >= event.phaseStartedAt
                && nowMillis - event.phaseStartedAt >= EVENT_REWARD_RETENTION_MILLIS;
    }

    private RuntimeEvent require(UUID id) {
        RuntimeEvent event = events.get(Objects.requireNonNull(id, "eventId"));
        if (event == null) throw new IllegalArgumentException("Unknown event ID: " + id);
        return event;
    }

    private static boolean isTerminal(Status status) {
        return status == Status.COMPLETED || status == Status.CANCELLED;
    }

    private static long safeAdd(long left, long right) {
        return Math.addExact(left, right);
    }

    private static Status statusAt(RuntimeEvent event, long nowMillis) {
        long scheduledAt = safeAdd(event.plan.scheduledAtMillis(), event.timelineOffset);
        long warningEnd = safeAdd(scheduledAt, event.plan.warningMillis());
        long activeEnd = safeAdd(warningEnd, event.plan.activeMillis());
        long resolutionEnd = safeAdd(activeEnd, event.plan.resolutionMillis());
        if (nowMillis < warningEnd) return Status.WARNING;
        if (nowMillis < activeEnd) return Status.ACTIVE;
        if (nowMillis < resolutionEnd) return Status.RESOLUTION;
        return Status.COMPLETED;
    }
}
