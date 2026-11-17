package com.platinum.core.population;

import org.bukkit.Location;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Bounded hostile-NPC combat loop. It only considers already-loaded NPCs and
 * nearby online players, respects protection regions and never loads chunks.
 */
public final class PopulationNpcCombatCoordinator {
    private static final double TARGET_RANGE = 12.0D;
    private static final double ATTACK_RANGE_SQUARED = 2.25D;
    private static final double ATTACK_DAMAGE = 2.0D;
    private static final long ATTACK_COOLDOWN_TICKS = 20L;

    private final PopulationNpcDirectory npcs;
    private final MannequinPopulationEntityAdapter entities;
    private final PopulationMannequinMovementAdapter movement;
    private final PopulationTickBudget budget;
    private final PopulationRuntimeLimits limits;
    private final Map<UUID, Long> lastAttackTick = new HashMap<>();
    private final java.util.Set<UUID> pursuing = new java.util.HashSet<>();
    private int cursor;

    public record TickResult(int inspected, int pursuing, int attacks,
                             int blocked, int skipped) { }

    public PopulationNpcCombatCoordinator(PopulationNpcDirectory npcs,
                                           MannequinPopulationEntityAdapter entities,
                                           PopulationMannequinMovementAdapter movement,
                                           PopulationTickBudget budget,
                                           PopulationRuntimeLimits limits) {
        this.npcs = Objects.requireNonNull(npcs, "npcs");
        this.entities = Objects.requireNonNull(entities, "entities");
        this.movement = Objects.requireNonNull(movement, "movement");
        this.budget = Objects.requireNonNull(budget, "budget");
        this.limits = Objects.requireNonNull(limits, "limits");
    }

    public synchronized TickResult tick(Collection<Mannequin> alreadyLoaded,
                                        long currentTick,
                                        Predicate<Location> regionAllows) {
        Objects.requireNonNull(alreadyLoaded, "alreadyLoaded");
        Objects.requireNonNull(regionAllows, "regionAllows");
        List<Mannequin> snapshot = alreadyLoaded.stream().filter(Objects::nonNull).toList();
        if (snapshot.isEmpty()) {
            cursor = 0;
            lastAttackTick.clear();
            pursuing.clear();
            return new TickResult(0, 0, 0, 0, 0);
        }
        int start = Math.floorMod(cursor, snapshot.size());
        int inspected = 0, pursuingCount = 0, attacks = 0, blocked = 0, skipped = 0;
        int visited = 0;
        for (; visited < snapshot.size(); visited++) {
            Mannequin npc = snapshot.get((start + visited) % snapshot.size());
            if (!npc.isValid() || npc.isDead() || !entities.isPopulationNpc(npc)) continue;
            UUID npcId = entities.identityId(npc).orElse(null);
            PopulationNpcIdentity identity = npcId == null ? null : npcs.find(npcId).orElse(null);
            if (identity == null || identity.role() != PopulationNpcIdentity.Role.HOSTILE
                    || entities.role(npc).filter(identity.role()::equals).isEmpty()
                    || !identity.factionId().equals(entities.factionId(npc).orElse(""))) {
                movement.stop(npc);
                blocked++;
                continue;
            }
            if (!budget.tryAcquire(currentTick)) {
                skipped = 1;
                break;
            }
            inspected++;
            if (!safeRegion(regionAllows, npc.getLocation())) {
                movement.stop(npc);
                blocked++;
                continue;
            }

            Player target = nearestEligiblePlayer(npc, regionAllows);
            if (target == null) {
                if (pursuing.remove(npcId)) movement.stop(npc);
                lastAttackTick.remove(npcId);
                continue;
            }
            pursuing.add(npcId);
            double distance = npc.getLocation().distanceSquared(target.getLocation());
            if (distance <= ATTACK_RANGE_SQUARED && npc.hasLineOfSight(target)) {
                movement.stop(npc);
                long previous = lastAttackTick.getOrDefault(npcId, Long.MIN_VALUE);
                if (previous == Long.MIN_VALUE || currentTick - previous >= ATTACK_COOLDOWN_TICKS) {
                    target.damage(ATTACK_DAMAGE, npc);
                    lastAttackTick.put(npcId, currentTick);
                    attacks++;
                }
            } else {
                PopulationMannequinMovementAdapter.Result result = movement.tick(
                        npc, target.getLocation(), limits.movementSpeed(), regionAllows);
                if (result == PopulationMannequinMovementAdapter.Result.MOVING) pursuingCount++;
                else if (result == PopulationMannequinMovementAdapter.Result.UNSAFE
                        || result == PopulationMannequinMovementAdapter.Result.BLOCKED) blocked++;
            }
        }
        cursor = (start + Math.max(1, visited)) % snapshot.size();
        if (lastAttackTick.size() > PopulationNpcRepository.MAX_NPCS
                || pursuing.size() > PopulationNpcRepository.MAX_NPCS) {
            lastAttackTick.keySet().removeIf(id -> npcs.find(id).isEmpty());
            pursuing.removeIf(id -> npcs.find(id).isEmpty());
        }
        return new TickResult(inspected, pursuingCount, attacks, blocked, skipped);
    }

    private static Player nearestEligiblePlayer(Mannequin npc, Predicate<Location> regionAllows) {
        Player nearest = null;
        double nearestDistance = TARGET_RANGE * TARGET_RANGE;
        for (var entity : npc.getWorld().getNearbyEntities(npc.getLocation(),
                TARGET_RANGE, 6.0D, TARGET_RANGE,
                candidate -> candidate instanceof Player)) {
            if (!(entity instanceof Player player)
                    || !PopulationNpcCombatListener.mayBeTargetedByHostileNpc(player)
                    || !safeRegion(regionAllows, player.getLocation())) continue;
            double distance = npc.getLocation().distanceSquared(player.getLocation());
            if (distance < nearestDistance) {
                nearest = player;
                nearestDistance = distance;
            }
        }
        return nearest;
    }

    private static boolean safeRegion(Predicate<Location> regionAllows, Location location) {
        try {
            return location != null && location.getWorld() != null && regionAllows.test(location.clone());
        } catch (RuntimeException unavailable) {
            return false;
        }
    }

    public synchronized void clear() {
        lastAttackTick.clear();
        pursuing.clear();
        cursor = 0;
    }
}
