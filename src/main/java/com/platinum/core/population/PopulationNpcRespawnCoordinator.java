package com.platinum.core.population;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Mannequin;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Conservative due-respawn coordinator. It only works in already-loaded home
 * areas, reconciles a matching stable NPC identity before spawning, and
 * removes a newly spawned entity if the durable life-state commit fails.
 */
public final class PopulationNpcRespawnCoordinator {
    private final JavaPlugin plugin;
    private final PopulationNpcDirectory npcs;
    private final PopulationNpcLifeDirectory lifeStates;
    private final MannequinPopulationEntityAdapter entities;
    private final PopulationTickBudget budget;
    private final PopulationRuntimeLimits limits;
    private PopulationLoadedEntityIndex loadedEntityIndex;

    public PopulationNpcRespawnCoordinator(JavaPlugin plugin,
                                           PopulationNpcDirectory npcs,
                                           PopulationNpcLifeDirectory lifeStates,
                                           MannequinPopulationEntityAdapter entities,
                                           PopulationTickBudget budget,
                                           PopulationRuntimeLimits limits) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        this.npcs = Objects.requireNonNull(npcs, "npcs");
        this.lifeStates = Objects.requireNonNull(lifeStates, "lifeStates");
        this.entities = Objects.requireNonNull(entities, "entities");
        this.budget = Objects.requireNonNull(budget, "budget");
        this.limits = Objects.requireNonNull(limits, "limits");
    }

    public void setLoadedEntityIndex(PopulationLoadedEntityIndex index) {
        loadedEntityIndex = Objects.requireNonNull(index, "index");
    }

    public PopulationRespawnTickResult tick(long nowEpochMillis, long currentTick,
                                             Predicate<Location> regionAllows) {
        Objects.requireNonNull(regionAllows, "regionAllows");
        int inspected = 0, spawned = 0, reconciled = 0, deferred = 0, review = 0;
        boolean budgetExhausted = false;

        // A spawn attempt is durably moved to RECOVERY_REVIEW before the entity
        // is created. If the server stops between spawn and the ACTIVE commit,
        // the next pass can adopt the already-loaded matching entity. If no
        // entity is visible, it remains for manual review rather than spawning
        // a possible duplicate.
        Map<UUID, PopulationNpcLifeState> uncertain = lifeStates.recoveryReviews(
                limits.maximumUpdatesPerTick());
        for (Map.Entry<UUID, PopulationNpcLifeState> entry : uncertain.entrySet()) {
            if (!budget.tryAcquire(currentTick)) {
                budgetExhausted = true;
                break;
            }
            inspected++;
            UUID npcId = entry.getKey();
            PopulationNpcIdentity identity = npcs.find(npcId).orElse(null);
            if (identity == null) {
                review++;
                continue;
            }
            List<Mannequin> indexedMatches = loadedEntityIndex == null
                    ? List.of() : loadedEntityIndex.entitiesForIdentity(npcId);
            if (indexedMatches.size() > 1) {
                review++;
                continue;
            }
            if (indexedMatches.size() == 1) {
                Mannequin indexed = indexedMatches.getFirst();
                if (matchesIdentity(indexed, identity)) {
                    try {
                        lifeStates.markActive(npcId, nowEpochMillis);
                        reconciled++;
                    } catch (IOException | RuntimeException failure) {
                        deferred++;
                    }
                } else {
                    review++;
                }
                continue;
            }
            World world = Bukkit.getWorlds().stream()
                    .filter(candidate -> candidate.getKey().toString().equals(identity.home().worldKey()))
                    .findFirst().orElse(null);
            if (world == null) {
                deferred++;
                continue;
            }
            Location home = new Location(world, identity.home().x() + 0.5D,
                    identity.home().y(), identity.home().z() + 0.5D);
            if (home.getBlockY() < world.getMinHeight()
                    || home.getBlockY() >= world.getMaxHeight() - 1
                    || !PopulationRespawnPlanner.isSearchAreaLoaded(
                            world, home, limits.spawnSearchRadius() + 1)) {
                deferred++;
                continue;
            }
            List<Entity> existing = new java.util.ArrayList<>(world.getNearbyEntities(home,
                    limits.spawnSearchRadius() + 1.0D, 16.0D,
                    limits.spawnSearchRadius() + 1.0D,
                    entity -> entities.identityId(entity).filter(npcId::equals).isPresent()));
            if (existing.size() == 1 && existing.getFirst() instanceof Mannequin mannequin
                    && entities.isPopulationNpc(mannequin)
                    && entities.role(mannequin).filter(identity.role()::equals).isPresent()
                    && identity.factionId().equals(entities.factionId(mannequin).orElse(""))) {
                try {
                    if (loadedEntityIndex != null) loadedEntityIndex.registerSpawned(mannequin);
                    lifeStates.markActive(npcId, nowEpochMillis);
                    reconciled++;
                } catch (IOException | RuntimeException failure) {
                    deferred++;
                }
            } else if (existing.size() > 1) {
                review++;
            } else {
                deferred++;
            }
        }

        Map<UUID, PopulationNpcLifeState> due = lifeStates.dueRespawns(
                nowEpochMillis, limits.maximumUpdatesPerTick());
        if (!budgetExhausted) for (Map.Entry<UUID, PopulationNpcLifeState> entry : due.entrySet()) {
            if (!budget.tryAcquire(currentTick)) {
                return new PopulationRespawnTickResult(inspected, spawned, reconciled,
                        deferred, review, true);
            }
            inspected++;
            UUID npcId = entry.getKey();
            PopulationNpcIdentity identity = npcs.find(npcId).orElse(null);
            if (identity == null) {
                deferToReview(npcId, nowEpochMillis);
                review++;
                continue;
            }
            List<Mannequin> indexedMatches = loadedEntityIndex == null
                    ? List.of() : loadedEntityIndex.entitiesForIdentity(npcId);
            if (indexedMatches.size() > 1) {
                deferToReview(npcId, nowEpochMillis);
                review++;
                continue;
            }
            if (indexedMatches.size() == 1) {
                Mannequin indexed = indexedMatches.getFirst();
                if (matchesIdentity(indexed, identity)) {
                    try {
                        lifeStates.markActive(npcId, nowEpochMillis);
                        reconciled++;
                    } catch (IOException | RuntimeException failure) {
                        deferred++;
                    }
                } else {
                    deferToReview(npcId, nowEpochMillis);
                    review++;
                }
                continue;
            }
            World world = Bukkit.getWorlds().stream()
                    .filter(candidate -> candidate.getKey().toString().equals(identity.home().worldKey()))
                    .findFirst().orElse(null);
            if (world == null) {
                deferred++;
                continue;
            }
            Location home = new Location(world, identity.home().x() + 0.5D,
                    identity.home().y(), identity.home().z() + 0.5D);
            if (home.getBlockY() < world.getMinHeight()
                    || home.getBlockY() >= world.getMaxHeight() - 1
                    || !PopulationRespawnPlanner.isSearchAreaLoaded(
                            world, home, limits.spawnSearchRadius() + 1)) {
                deferred++;
                continue;
            }

            List<Entity> existing = new java.util.ArrayList<>(world.getNearbyEntities(home,
                    limits.spawnSearchRadius() + 1.0D, 16.0D,
                    limits.spawnSearchRadius() + 1.0D,
                    entity -> entities.identityId(entity).filter(npcId::equals).isPresent()));
            if (existing.size() > 1) {
                deferToReview(npcId, nowEpochMillis);
                review++;
                continue;
            }
            if (existing.size() == 1) {
                Entity entity = existing.getFirst();
                if (!(entity instanceof Mannequin mannequin)
                        || !entities.isPopulationNpc(mannequin)
                        || entities.role(mannequin).filter(identity.role()::equals).isEmpty()
                        || !identity.factionId().equals(entities.factionId(mannequin).orElse(""))) {
                    deferToReview(npcId, nowEpochMillis);
                    review++;
                    continue;
                }
                try {
                    if (loadedEntityIndex != null) {
                        loadedEntityIndex.registerSpawned(mannequin);
                    }
                    lifeStates.markActive(npcId, nowEpochMillis);
                    reconciled++;
                } catch (IOException | RuntimeException failure) {
                    deferred++;
                }
                continue;
            }

            Location destination = PopulationRespawnPlanner.findHomeSpawn(
                    world, identity.home(), limits.spawnSearchRadius(), regionAllows).orElse(null);
            if (destination == null) {
                deferred++;
                continue;
            }

            if (loadedEntityIndex == null || !loadedEntityIndex.hasCapacity(destination)) {
                deferred++;
                continue;
            }

            try {
                // Persist uncertainty before creating the world entity. This
                // closes the dangerous unjournalled spawn/commit crash window.
                lifeStates.requireReview(npcId, nowEpochMillis);
            } catch (IOException | RuntimeException failure) {
                deferred++;
                continue;
            }
            Mannequin created = null;
            try {
                created = entities.spawn(identity, destination, null);
                loadedEntityIndex.registerSpawned(created);
                lifeStates.markActive(npcId, nowEpochMillis);
                spawned++;
            } catch (IOException | RuntimeException failure) {
                if (created != null && created.isValid()) {
                    try {
                        created.remove();
                        if (loadedEntityIndex != null) loadedEntityIndex.remove(created.getUniqueId());
                    } catch (RuntimeException cleanupFailure) {
                        plugin.getLogger().severe("Could not remove uncertain NPC respawn entity "
                                + created.getUniqueId() + "; recovery review is required.");
                    }
                }
                deferred++;
                plugin.getLogger().warning("Population NPC respawn deferred for " + npcId
                        + ": " + failure.getMessage());
            }
        }
        return new PopulationRespawnTickResult(inspected, spawned, reconciled,
                deferred, review, budgetExhausted);
    }

    private boolean matchesIdentity(Mannequin mannequin, PopulationNpcIdentity identity) {
        return mannequin != null && mannequin.isValid() && !mannequin.isDead()
                && entities.isPopulationNpc(mannequin)
                && entities.identityId(mannequin).filter(identity.npcId()::equals).isPresent()
                && entities.role(mannequin).filter(identity.role()::equals).isPresent()
                && identity.factionId().equals(entities.factionId(mannequin).orElse(""));
    }

    private void deferToReview(UUID npcId, long nowEpochMillis) {
        try {
            lifeStates.requireReview(npcId, nowEpochMillis);
        } catch (IOException | RuntimeException failure) {
            plugin.getLogger().severe("Could not mark population NPC " + npcId
                    + " for manual respawn review: " + failure.getMessage());
        }
    }
}
