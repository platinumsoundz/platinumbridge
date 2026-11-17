package com.platinum.core.population;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Mannequin;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Bounded patrol movement coordinator. The caller supplies only already-loaded
 * Mannequins; this class never searches or loads chunks on its own.
 */
public final class PopulationPatrolMovementCoordinator {
    private final PopulationNpcDirectory npcs;
    private final PopulationBehaviourDirectory behaviours;
    private final MannequinPopulationEntityAdapter entities;
    private final PopulationMannequinMovementAdapter movement;
    private final PopulationTickBudget budget;
    private final PopulationRuntimeLimits limits;
    private final Map<UUID, PopulationRouteProgress> progress = new HashMap<>();
    private int cursor;

    public PopulationPatrolMovementCoordinator(
            PopulationNpcDirectory npcs,
            PopulationBehaviourDirectory behaviours,
            MannequinPopulationEntityAdapter entities,
            PopulationMannequinMovementAdapter movement,
            PopulationTickBudget budget,
            PopulationRuntimeLimits limits
    ) {
        this.npcs = Objects.requireNonNull(npcs, "npcs");
        this.behaviours = Objects.requireNonNull(behaviours, "behaviours");
        this.entities = Objects.requireNonNull(entities, "entities");
        this.movement = Objects.requireNonNull(movement, "movement");
        this.budget = Objects.requireNonNull(budget, "budget");
        this.limits = Objects.requireNonNull(limits, "limits");
    }

    public PopulationMovementTickResult tick(Collection<Mannequin> alreadyLoaded,
                                               long currentTick,
                                               Predicate<Location> regionAllows) {
        Objects.requireNonNull(alreadyLoaded, "alreadyLoaded");
        Objects.requireNonNull(regionAllows, "regionAllows");
        List<Mannequin> snapshot = alreadyLoaded.stream().filter(Objects::nonNull).toList();
        if (snapshot.isEmpty()) {
            cursor = 0;
            return new PopulationMovementTickResult(0, 0, 0, 0, 0, 0);
        }
        int start = Math.floorMod(cursor, snapshot.size());
        int inspected = 0, moving = 0, arrived = 0, blocked = 0, unsafe = 0, skipped = 0;
        int visited = 0;
        for (; visited < snapshot.size(); visited++) {
            Mannequin mannequin = snapshot.get((start + visited) % snapshot.size());
            if (mannequin == null || !mannequin.isValid() || !entities.isPopulationNpc(mannequin)) continue;
            UUID npcId = entities.identityId(mannequin).orElse(null);
            if (npcId == null) {
                movement.stop(mannequin);
                unsafe++;
                continue;
            }
            if (!budget.tryAcquire(currentTick)) {
                skipped = 1; // Signals that the shared budget stopped this pass; later entries are not scanned.
                break;
            }
            inspected++;
            PopulationNpcIdentity identity = npcs.find(npcId).orElse(null);
            if (identity == null || identity.role() != PopulationNpcIdentity.Role.HOSTILE
                    || entities.role(mannequin).filter(identity.role()::equals).isEmpty()
                    || !identity.factionId().equals(entities.factionId(mannequin).orElse(""))) {
                movement.stop(mannequin);
                unsafe++;
                continue;
            }
            int worldTime = (int) Math.floorMod(mannequin.getWorld().getTime(),
                    (long) PopulationSchedule.TICKS_PER_DAY);
            PopulationSchedule schedule = behaviours.schedule(npcId).orElse(null);
            if (schedule == null || schedule.actionAt(worldTime)
                    != PopulationSchedule.Action.PATROL) {
                movement.stop(mannequin);
                continue;
            }
            List<PopulationPatrolGroup> groups = behaviours.patrolsFor(npcId);
            if (groups.size() != 1) {
                movement.stop(mannequin);
                unsafe++;
                continue;
            }
            PopulationPatrolGroup group = groups.getFirst();
            List<PopulationPatrolGroup.Waypoint> route = group.route();
            if (!group.factionId().equals(identity.factionId())
                    || !group.memberNpcIds().contains(npcId)
                    || !route.getFirst().worldKey().equals(mannequin.getWorld().getKey().toString())) {
                movement.stop(mannequin);
                unsafe++;
                continue;
            }
            int configuredIndex = schedule.routeIndexAt(worldTime).orElse(0);
            PopulationRouteProgress cursor = progress.get(npcId);
            if (cursor == null || !cursor.groupId().equals(group.groupId())
                    || cursor.routeSize() != route.size()) {
                cursor = PopulationRouteProgress.start(group.groupId(), route.size(), configuredIndex);
                progress.put(npcId, cursor);
            }
            Location destination = PopulationRoamingPlanner.nextWaypoint(
                    mannequin.getWorld(), mannequin.getLocation(), route, cursor.routeIndex(),
                    limits.spawnSearchRadius(), regionAllows).orElse(null);
            if (destination == null) {
                movement.stop(mannequin);
                unsafe++;
                continue;
            }
            switch (movement.tick(mannequin, destination, limits.movementSpeed(), regionAllows)) {
                case MOVING -> moving++;
                case ARRIVED -> {
                    arrived++;
                    progress.put(npcId, cursor.advance());
                    movement.stop(mannequin);
                }
                case BLOCKED -> blocked++;
                case UNSAFE -> {
                    unsafe++;
                    movement.stop(mannequin);
                }
            }
        }
        if (progress.size() > PopulationNpcRepository.MAX_NPCS) {
            progress.keySet().removeIf(id -> npcs.find(id).isEmpty());
        }
        cursor = (start + Math.max(1, visited)) % snapshot.size();
        return new PopulationMovementTickResult(inspected, moving, arrived, blocked, unsafe, skipped);
    }

    public void forget(UUID npcId) {
        if (npcId != null) progress.remove(npcId);
    }

    public void clear() { progress.clear(); cursor = 0; }
}
