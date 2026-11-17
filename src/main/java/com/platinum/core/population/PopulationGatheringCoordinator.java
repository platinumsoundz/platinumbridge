package com.platinum.core.population;

import org.bukkit.block.Block;
import org.bukkit.block.TileState;
import org.bukkit.entity.Mannequin;

import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.function.BiFunction;
import java.util.function.Predicate;

/**
 * Bounded schedule-driven gathering coordinator.
 *
 * <p>Candidate discovery and natural-resource provenance are injected by trusted
 * server code. This class never scans or loads chunks, and deliberately does
 * not guess whether a block was naturally generated.</p>
 */
public final class PopulationGatheringCoordinator {
    public static final int MAX_CANDIDATES_PER_NPC = 8;
    private static final double MAX_REACH_SQUARED = 25.0D;

    @FunctionalInterface
    public interface CandidateProvider {
        List<Block> candidates(Mannequin npc, int maximumCandidates);
    }

    @FunctionalInterface
    public interface Extractor {
        PopulationResourceExtractionService.Result extract(
                UUID npcId, Mannequin npc, Block block,
                Predicate<Block> naturalResourceClassifier,
                long currentTick, long nowEpochMillis);
    }

    public record TickResult(int consideredNpcs, int examinedCandidates,
                             int extracted, int rejected, boolean budgetExhausted) { }

    private final PopulationNpcDirectory npcs;
    private final PopulationBehaviourDirectory behaviours;
    private final MannequinPopulationEntityAdapter entities;
    private final PopulationTickBudget budget;
    private final int maximumCandidatesPerNpc;
    private int cursor;

    public PopulationGatheringCoordinator(PopulationNpcDirectory npcs,
                                          PopulationBehaviourDirectory behaviours,
                                          MannequinPopulationEntityAdapter entities,
                                          PopulationTickBudget budget,
                                          int maximumCandidatesPerNpc) {
        if (maximumCandidatesPerNpc < 1 || maximumCandidatesPerNpc > MAX_CANDIDATES_PER_NPC) {
            throw new IllegalArgumentException("Gathering candidate limit must be 1..8.");
        }
        this.npcs = Objects.requireNonNull(npcs, "npcs");
        this.behaviours = Objects.requireNonNull(behaviours, "behaviours");
        this.entities = Objects.requireNonNull(entities, "entities");
        this.budget = Objects.requireNonNull(budget, "budget");
        this.maximumCandidatesPerNpc = maximumCandidatesPerNpc;
    }

    /** Processes a rotating, bounded slice of already-loaded inhabitants. */
    public synchronized TickResult tick(Collection<Mannequin> loadedNpcs,
                                        long currentTick, long nowEpochMillis,
                                        CandidateProvider candidates,
                                        Predicate<Block> naturalResourceClassifier,
                                        Extractor extractor) {
        Objects.requireNonNull(loadedNpcs, "loadedNpcs");
        Objects.requireNonNull(candidates, "candidates");
        Objects.requireNonNull(naturalResourceClassifier, "naturalResourceClassifier");
        Objects.requireNonNull(extractor, "extractor");
        if (currentTick < 0L || nowEpochMillis < 1L) {
            throw new IllegalArgumentException("Gathering tick and timestamp must be valid.");
        }
        List<Mannequin> snapshot = loadedNpcs.stream().filter(Objects::nonNull).toList();
        if (snapshot.isEmpty()) {
            cursor = 0;
            return new TickResult(0, 0, 0, 0, false);
        }
        int start = Math.floorMod(cursor, snapshot.size());
        int considered = 0, examined = 0, extracted = 0, rejected = 0;
        boolean exhausted = false;
        int visited = 0;
        for (; visited < snapshot.size(); visited++) {
            if (budget.remaining(currentTick) == 0) {
                exhausted = true;
                break;
            }
            Mannequin npc = snapshot.get((start + visited) % snapshot.size());
            try {
                if (!eligibleScheduledGatherer(npc)) continue;
            } catch (RuntimeException unavailable) {
                rejected++;
                continue;
            }
            if (!budget.tryAcquire(currentTick)) {
                exhausted = true;
                break;
            }
            considered++;
            UUID npcId = entities.identityId(npc).orElse(null);
            if (npcId == null) {
                rejected++;
                continue;
            }
            List<Block> supplied;
            try {
                supplied = candidates.candidates(npc, maximumCandidatesPerNpc);
            } catch (RuntimeException unavailable) {
                rejected++;
                continue;
            }
            if (supplied == null || supplied.isEmpty()) {
                rejected++;
                continue;
            }
            int count = Math.min(maximumCandidatesPerNpc, supplied.size());
            boolean completed = false;
            for (int i = 0; i < count; i++) {
                Block block = supplied.get(i);
                examined++;
                try {
                    if (!validCandidate(npc, block)) continue;
                } catch (RuntimeException unavailable) {
                    continue;
                }
                boolean natural;
                try {
                    natural = naturalResourceClassifier.test(block);
                } catch (RuntimeException unavailable) {
                    natural = false;
                }
                if (!natural) continue;
                PopulationResourceExtractionService.Result result;
                try {
                    result = extractor.extract(npcId, npc, block, naturalResourceClassifier,
                            currentTick, nowEpochMillis);
                } catch (RuntimeException unavailable) {
                    result = PopulationResourceExtractionService.Result.REVIEW_REQUIRED;
                }
                if (result == PopulationResourceExtractionService.Result.EXTRACTED) {
                    extracted++;
                    completed = true;
                    break;
                }
                if (result == PopulationResourceExtractionService.Result.REVIEW_REQUIRED
                        || result == PopulationResourceExtractionService.Result.STORAGE_ERROR) {
                    rejected++;
                    completed = true;
                    break;
                }
            }
            if (!completed) rejected++;
        }
        cursor = (start + Math.max(1, visited)) % snapshot.size();
        return new TickResult(considered, examined, extracted, rejected, exhausted);
    }

    private boolean eligibleScheduledGatherer(Mannequin npc) {
        if (npc == null || !npc.isValid() || npc.isDead() || !entities.isPopulationNpc(npc)) return false;
        UUID npcId = entities.identityId(npc).orElse(null);
        if (npcId == null) return false;
        PopulationNpcIdentity identity = npcs.find(npcId).orElse(null);
        if (identity == null || entities.role(npc).filter(identity.role()::equals).isEmpty()
                || !identity.factionId().equals(entities.factionId(npc).orElse(""))) return false;
        PopulationSchedule schedule = behaviours.schedule(npcId).orElse(null);
        if (schedule == null) return false;
        int worldTime = (int) Math.floorMod(npc.getWorld().getTime(),
                (long) PopulationSchedule.TICKS_PER_DAY);
        return schedule.actionAt(worldTime) == PopulationSchedule.Action.GATHER;
    }

    private static boolean validCandidate(Mannequin npc, Block block) {
        if (block == null || block.getType().isAir() || block.getState() instanceof TileState
                || !PopulationGatheringRules.isEligibleResource(block.getType())) return false;
        if (npc.getWorld() != block.getWorld()
                || !block.getWorld().isChunkLoaded(block.getX() >> 4, block.getZ() >> 4)) return false;
        return npc.getLocation().distanceSquared(block.getLocation()) <= MAX_REACH_SQUARED;
    }

    public synchronized void reset() { cursor = 0; }
}
