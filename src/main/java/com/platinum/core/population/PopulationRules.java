package com.platinum.core.population;

import java.util.Objects;
import java.util.UUID;

/**
 * Living Population lifecycle rules (LP-03/04/05 prep) and companion
 * recoverable-defeat rules (CP-01 prep).
 *
 * <p>Invariants from the owner-approved specification: population and group
 * caps are hard bounds, respawn never force-loads chunks and never spawns
 * into unsafe/claimed/in-view/in-combat spots, gathering is real (only
 * resources actually obtained, tool-gated, budget- and capacity-bounded),
 * hostile defeat may drop eligible carried loot while friendly/neutral
 * inventory is preserved in the record, and the same stacks are never both
 * dropped and preserved. Companions are recoverable: defeat starts a
 * recovery delay, it never permanently destroys the companion.
 *
 * <p>Pure decisions; entity spawning/AI belongs to the Paper adapter after
 * the LP-01 feasibility gate passes. no 5 Sleeves coupling.
 */
public final class PopulationRules {

    /** Default hostile group bound; configuration may lower it, not remove it. */
    public static final int DEFAULT_MAX_GROUP_SIZE = 8;
    /** One active companion per player initially (spec section 2). */
    public static final int DEFAULT_MAX_ACTIVE_COMPANIONS = 1;

    public enum SpawnDecision {
        SPAWN,
        WAIT_RESPAWN_DELAY,
        HIBERNATE_OVER_POPULATION_CAP,
        REJECT_GROUP_TOO_LARGE,
        REJECT_UNSAFE_LOCATION,
        WAIT_IN_VIEW_OR_COMBAT
    }

    public enum DefeatLootDecision {
        /** Hostile: eligible carried stacks drop once and leave the record. */
        DROP_ELIGIBLE_CARRIED,
        /** Friendly/neutral: stacks stay in the persistent record. */
        PRESERVE_IN_RECORD
    }

    private PopulationRules() { }

    /**
     * Decide whether an NPC may (re)spawn now. Caps and location safety are
     * supplied by the adapter from live world state; this rule owns the
     * ordering so a capped or unsafe spawn can never slip through as SPAWN.
     */
    public static SpawnDecision decideSpawn(PopulationNpc npc, long nowMillis,
                                            int worldPopulation, int worldCap,
                                            int groupSize, int groupCap,
                                            boolean locationSafeAndLoaded,
                                            boolean inPlayerView, boolean inCombat) {
        if (npc == null || nowMillis < 0L || worldPopulation < 0 || worldCap < 0
                || groupSize < 0 || groupCap < 0) {
            return SpawnDecision.REJECT_UNSAFE_LOCATION;
        }
        if (npc.state() == PopulationNpc.State.RESPAWN_PENDING
                && nowMillis < npc.respawnAtMillis()) {
            return SpawnDecision.WAIT_RESPAWN_DELAY;
        }
        if (npc.isHostile() && groupSize > Math.min(groupCap, DEFAULT_MAX_GROUP_SIZE)) {
            return SpawnDecision.REJECT_GROUP_TOO_LARGE;
        }
        if (worldPopulation >= worldCap) {
            return SpawnDecision.HIBERNATE_OVER_POPULATION_CAP;
        }
        if (!locationSafeAndLoaded) {
            return SpawnDecision.REJECT_UNSAFE_LOCATION;
        }
        if (inPlayerView || inCombat) {
            return SpawnDecision.WAIT_IN_VIEW_OR_COMBAT;
        }
        return SpawnDecision.SPAWN;
    }

    public static DefeatLootDecision lootOnDefeat(PopulationNpc npc) {
        Objects.requireNonNull(npc, "npc");
        return npc.isHostile()
                ? DefeatLootDecision.DROP_ELIGIBLE_CARRIED
                : DefeatLootDecision.PRESERVE_IN_RECORD;
    }

    /**
     * Apply a defeat: respawn is scheduled at home/camp after the delay.
     * Hostile carried stacks are cleared from the record because they drop
     * into the world exactly once; friendly/neutral stacks are preserved.
     * Either way the stacks exist in exactly one place afterwards.
     */
    public static PopulationNpc defeated(PopulationNpc npc, long nowMillis,
                                         long respawnDelayMillis) {
        Objects.requireNonNull(npc, "npc");
        if (nowMillis < 0L || respawnDelayMillis < 0L) {
            throw new IllegalArgumentException("defeat timestamps out of bounds");
        }
        long respawnAt = Math.addExact(nowMillis, respawnDelayMillis);
        if (respawnAt == 0L) {
            respawnAt = 1L;
        }
        int stacks = lootOnDefeat(npc) == DefeatLootDecision.DROP_ELIGIBLE_CARRIED
                ? 0 : npc.inventoryStacks();
        return npc.copy(PopulationNpc.State.RESPAWN_PENDING, stacks, respawnAt);
    }

    /** Mark a due respawn active again; identity and inventory are retained. */
    public static PopulationNpc respawned(PopulationNpc npc, long nowMillis) {
        Objects.requireNonNull(npc, "npc");
        if (npc.state() != PopulationNpc.State.RESPAWN_PENDING
                || nowMillis < npc.respawnAtMillis()) {
            throw new IllegalStateException("NPC is not due to respawn");
        }
        return npc.copy(PopulationNpc.State.ACTIVE, npc.inventoryStacks(), 0L);
    }

    /**
     * Real gathering only: the resource must actually have been obtained
     * through a permitted interaction, a tool is required, the per-window
     * budget and inventory capacity both bound the action. No arbitrary loot
     * generation is modelled here.
     */
    public static boolean mayGather(PopulationNpc npc, int gatheredThisWindow,
                                    int windowBudget, boolean hasRequiredTool,
                                    boolean resourceActuallyObtained) {
        return npc != null
                && npc.state() == PopulationNpc.State.ACTIVE
                && hasRequiredTool
                && resourceActuallyObtained
                && gatheredThisWindow >= 0
                && windowBudget > 0
                && gatheredThisWindow < windowBudget
                && npc.inventoryStacks() < npc.inventoryCapacity();
    }

    /** Companion kinds in the initial testable set (spec section 2). */
    public enum CompanionKind { WOLF, CAT, HORSE, PARROT }

    public enum CompanionState { ACTIVE, STABLED, RECOVERING }

    /**
     * Owner-bound companion record. Defeat is recoverable by construction:
     * there is no deceased/permanent-loss state to transition into.
     */
    public record Companion(UUID companionId, UUID ownerId, CompanionKind kind,
                            CompanionState state, long recoverAtMillis) {
        public Companion {
            Objects.requireNonNull(companionId, "companionId");
            Objects.requireNonNull(ownerId, "ownerId");
            Objects.requireNonNull(kind, "kind");
            Objects.requireNonNull(state, "state");
            if (state == CompanionState.RECOVERING && recoverAtMillis <= 0L) {
                throw new IllegalArgumentException("recovering companion needs a recovery time");
            }
            if (state != CompanionState.RECOVERING && recoverAtMillis != 0L) {
                throw new IllegalArgumentException("only recovering companions carry a time");
            }
        }
    }

    /** Defeat starts recovery; the companion and its ownership survive. */
    public static Companion companionDefeated(Companion companion, long nowMillis,
                                              long recoveryDelayMillis) {
        Objects.requireNonNull(companion, "companion");
        if (nowMillis < 0L || recoveryDelayMillis < 0L) {
            throw new IllegalArgumentException("recovery timestamps out of bounds");
        }
        long recoverAt = Math.max(1L, Math.addExact(nowMillis, recoveryDelayMillis));
        return new Companion(companion.companionId(), companion.ownerId(), companion.kind(),
                CompanionState.RECOVERING, recoverAt);
    }

    /**
     * Summon gate: owner only, recovery finished, active-companion cap and a
     * safe loaded location (summoning never force-loads chunks).
     */
    public static boolean maySummonCompanion(Companion companion, UUID actorId,
                                             long nowMillis, int activeCompanions,
                                             int activeCap, boolean locationSafeAndLoaded) {
        if (companion == null || actorId == null || !companion.ownerId().equals(actorId)
                || activeCompanions < 0 || activeCap < 0 || !locationSafeAndLoaded) {
            return false;
        }
        if (companion.state() == CompanionState.RECOVERING
                && nowMillis < companion.recoverAtMillis()) {
            return false;
        }
        return companion.state() == CompanionState.ACTIVE
                || activeCompanions < Math.min(activeCap, DEFAULT_MAX_ACTIVE_COMPANIONS);
    }
}
