package com.platinum.core.population;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Validated, persist-before-publish directory for routines and patrol groups. */
public final class PopulationBehaviourDirectory {
    private final PopulationBehaviourRepository repository;
    private final PopulationNpcDirectory npcs;
    private final Map<UUID, PopulationSchedule> schedules = new LinkedHashMap<>();
    private final Map<UUID, PopulationPatrolGroup> patrols = new LinkedHashMap<>();
    private boolean loaded;

    public PopulationBehaviourDirectory(PopulationBehaviourRepository repository,
                                        PopulationNpcDirectory npcs) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.npcs = Objects.requireNonNull(npcs, "npcs");
    }

    public synchronized void load() throws IOException {
        if (!npcs.isLoaded()) throw new IllegalStateException("NPC identities must load before behaviour data.");
        PopulationBehaviourRepository.Snapshot restored = repository.load();
        for (Map.Entry<UUID, PopulationSchedule> entry : restored.schedules().entrySet()) {
            PopulationNpcIdentity npc = npcs.find(entry.getKey())
                    .orElseThrow(() -> new IOException("Schedule references an unknown NPC: " + entry.getKey()));
            validateSchedule(npc, entry.getValue());
        }
        for (PopulationPatrolGroup group : restored.patrolGroups().values()) {
            try {
                group.validateMembers(npcs);
            } catch (RuntimeException invalid) {
                throw new IOException("Patrol group references invalid NPC membership: " + group.groupId(), invalid);
            }
        }
        schedules.clear();
        schedules.putAll(restored.schedules());
        patrols.clear();
        patrols.putAll(restored.patrolGroups());
        loaded = true;
    }

    public synchronized boolean isLoaded() { return loaded; }

    public synchronized Map<UUID, PopulationSchedule> schedules() {
        requireLoaded();
        return Map.copyOf(schedules);
    }

    public synchronized Map<UUID, PopulationPatrolGroup> patrolGroups() {
        requireLoaded();
        return Map.copyOf(patrols);
    }

    public synchronized Optional<PopulationSchedule> schedule(UUID npcId) {
        requireLoaded();
        return Optional.ofNullable(schedules.get(Objects.requireNonNull(npcId, "npcId")));
    }

    public synchronized Optional<PopulationPatrolGroup> patrol(UUID groupId) {
        requireLoaded();
        return Optional.ofNullable(patrols.get(Objects.requireNonNull(groupId, "groupId")));
    }

    public synchronized List<PopulationPatrolGroup> patrolsFor(UUID npcId) {
        requireLoaded();
        Objects.requireNonNull(npcId, "npcId");
        return patrols.values().stream()
                .filter(group -> group.memberNpcIds().contains(npcId))
                .toList();
    }

    public synchronized void putSchedule(UUID npcId, PopulationSchedule schedule) throws IOException {
        requireLoaded();
        Objects.requireNonNull(npcId, "npcId");
        Objects.requireNonNull(schedule, "schedule");
        PopulationNpcIdentity npc = npcs.find(npcId)
                .orElseThrow(() -> new IllegalArgumentException("Cannot schedule an unknown NPC."));
        validateSchedule(npc, schedule);
        Map<UUID, PopulationSchedule> nextSchedules = new LinkedHashMap<>(schedules);
        nextSchedules.put(npcId, schedule);
        persist(nextSchedules, patrols);
    }

    public synchronized boolean removeSchedule(UUID npcId) throws IOException {
        requireLoaded();
        if (!schedules.containsKey(Objects.requireNonNull(npcId, "npcId"))) return false;
        Map<UUID, PopulationSchedule> nextSchedules = new LinkedHashMap<>(schedules);
        nextSchedules.remove(npcId);
        persist(nextSchedules, patrols);
        return true;
    }

    public synchronized void registerPatrol(PopulationPatrolGroup group) throws IOException {
        requireLoaded();
        Objects.requireNonNull(group, "group");
        if (patrols.containsKey(group.groupId())) throw new IllegalStateException("Patrol group already exists.");
        group.validateMembers(npcs);
        Map<UUID, PopulationPatrolGroup> nextPatrols = new LinkedHashMap<>(patrols);
        nextPatrols.put(group.groupId(), group);
        persist(schedules, nextPatrols);
    }

    public synchronized void updatePatrol(PopulationPatrolGroup group) throws IOException {
        requireLoaded();
        Objects.requireNonNull(group, "group");
        if (!patrols.containsKey(group.groupId())) throw new IllegalArgumentException("Unknown patrol group.");
        group.validateMembers(npcs);
        Map<UUID, PopulationPatrolGroup> nextPatrols = new LinkedHashMap<>(patrols);
        nextPatrols.put(group.groupId(), group);
        persist(schedules, nextPatrols);
    }

    public synchronized boolean removePatrol(UUID groupId) throws IOException {
        requireLoaded();
        if (!patrols.containsKey(Objects.requireNonNull(groupId, "groupId"))) return false;
        Map<UUID, PopulationPatrolGroup> nextPatrols = new LinkedHashMap<>(patrols);
        nextPatrols.remove(groupId);
        persist(schedules, nextPatrols);
        return true;
    }

    private void persist(Map<UUID, PopulationSchedule> nextSchedules,
                         Map<UUID, PopulationPatrolGroup> nextPatrols) throws IOException {
        // Callers may pass the live map for the dimension that is not changing.
        // Snapshot both maps before clearing the published state to avoid erasing
        // that dimension when the argument aliases the backing map.
        Map<UUID, PopulationSchedule> scheduleSnapshot = new LinkedHashMap<>(nextSchedules);
        Map<UUID, PopulationPatrolGroup> patrolSnapshot = new LinkedHashMap<>(nextPatrols);
        repository.save(new PopulationBehaviourRepository.Snapshot(scheduleSnapshot, patrolSnapshot));
        schedules.clear();
        schedules.putAll(scheduleSnapshot);
        patrols.clear();
        patrols.putAll(patrolSnapshot);
    }

    private static void validateSchedule(PopulationNpcIdentity npc, PopulationSchedule schedule) {
        if (!PopulationBehaviourRules.mayRunRoutine(npc.role(), schedule.defaultAction())) {
            throw new IllegalArgumentException("NPC role cannot perform its default routine action.");
        }
        for (PopulationSchedule.Window window : schedule.windows()) {
            if (!PopulationBehaviourRules.mayRunRoutine(npc.role(), window.action())) {
                throw new IllegalArgumentException("NPC role cannot perform scheduled action " + window.action() + ".");
            }
        }
    }

    private void requireLoaded() {
        if (!loaded) throw new IllegalStateException("Population behaviour directory must load before use.");
    }
}
