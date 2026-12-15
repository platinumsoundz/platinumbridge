package com.platinum.core.population;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * Authored tests for Living Population feasibility and lifecycle rules.
 * Pure Java; evidence level implemented (unverified) until run on Java 25.
 */
class PopulationFeasibilityTest {

    private static final UUID NPC = UUID.fromString("00000000-0000-4000-8000-000000000031");
    private static final UUID GROUP = UUID.fromString("00000000-0000-4000-8000-000000000032");
    private static final UUID OWNER = UUID.fromString("00000000-0000-4000-8000-000000000033");

    private static PopulationNpc npc(PopulationNpc.Role role, UUID groupId, int stacks) {
        return new PopulationNpc(NPC, role, "platinum:villagers", groupId,
                "minecraft:overworld", 0, 64, 0,
                PopulationNpc.State.ACTIVE, stacks, 18, 0L);
    }

    @Test
    void hostileNeedsGroupAndSoloRolesMustNotHaveOne() {
        assertThrows(IllegalArgumentException.class,
                () -> npc(PopulationNpc.Role.HOSTILE, null, 0));
        assertThrows(IllegalArgumentException.class,
                () -> npc(PopulationNpc.Role.FRIENDLY, GROUP, 0));
        assertEquals(PopulationNpc.Role.HOSTILE, npc(PopulationNpc.Role.HOSTILE, GROUP, 0).role());
    }

    @Test
    void spawnDecisionsRespectDelayCapsAndSafety() {
        PopulationNpc friendly = npc(PopulationNpc.Role.FRIENDLY, null, 2);
        assertEquals(PopulationRules.SpawnDecision.SPAWN,
                PopulationRules.decideSpawn(friendly, 1_000L, 3, 50, 0, 8, true, false, false));
        assertEquals(PopulationRules.SpawnDecision.HIBERNATE_OVER_POPULATION_CAP,
                PopulationRules.decideSpawn(friendly, 1_000L, 50, 50, 0, 8, true, false, false));
        assertEquals(PopulationRules.SpawnDecision.REJECT_UNSAFE_LOCATION,
                PopulationRules.decideSpawn(friendly, 1_000L, 3, 50, 0, 8, false, false, false));
        assertEquals(PopulationRules.SpawnDecision.WAIT_IN_VIEW_OR_COMBAT,
                PopulationRules.decideSpawn(friendly, 1_000L, 3, 50, 0, 8, true, true, false));
        PopulationNpc hostile = npc(PopulationNpc.Role.HOSTILE, GROUP, 5);
        assertEquals(PopulationRules.SpawnDecision.REJECT_GROUP_TOO_LARGE,
                PopulationRules.decideSpawn(hostile, 1_000L, 3, 50, 9, 20, true, false, false));
        PopulationNpc defeated = PopulationRules.defeated(friendly, 1_000L, 60_000L);
        assertEquals(PopulationRules.SpawnDecision.WAIT_RESPAWN_DELAY,
                PopulationRules.decideSpawn(defeated, 2_000L, 3, 50, 0, 8, true, false, false));
        assertThrows(IllegalStateException.class,
                () -> PopulationRules.respawned(defeated, 2_000L));
        assertEquals(PopulationNpc.State.ACTIVE,
                PopulationRules.respawned(defeated, 61_000L).state());
    }

    @Test
    void defeatLootExistsInExactlyOnePlace() {
        PopulationNpc hostile = npc(PopulationNpc.Role.HOSTILE, GROUP, 7);
        assertEquals(PopulationRules.DefeatLootDecision.DROP_ELIGIBLE_CARRIED,
                PopulationRules.lootOnDefeat(hostile));
        // Dropped stacks leave the record so respawn cannot duplicate them.
        assertEquals(0, PopulationRules.defeated(hostile, 1_000L, 1_000L).inventoryStacks());
        PopulationNpc neutral = npc(PopulationNpc.Role.NEUTRAL, null, 7);
        assertEquals(PopulationRules.DefeatLootDecision.PRESERVE_IN_RECORD,
                PopulationRules.lootOnDefeat(neutral));
        assertEquals(7, PopulationRules.defeated(neutral, 1_000L, 1_000L).inventoryStacks());
    }

    @Test
    void gatheringIsRealBoundedAndToolGated() {
        PopulationNpc friendly = npc(PopulationNpc.Role.FRIENDLY, null, 2);
        assertTrue(PopulationRules.mayGather(friendly, 0, 10, true, true));
        assertFalse(PopulationRules.mayGather(friendly, 0, 10, false, true));
        assertFalse(PopulationRules.mayGather(friendly, 0, 10, true, false));
        assertFalse(PopulationRules.mayGather(friendly, 10, 10, true, true));
        assertFalse(PopulationRules.mayGather(
                npc(PopulationNpc.Role.FRIENDLY, null, 18), 0, 10, true, true));
    }

    @Test
    void companionDefeatIsRecoverableAndSummonIsOwnerBound() {
        PopulationRules.Companion wolf = new PopulationRules.Companion(
                NPC, OWNER, PopulationRules.CompanionKind.WOLF,
                PopulationRules.CompanionState.ACTIVE, 0L);
        PopulationRules.Companion recovering =
                PopulationRules.companionDefeated(wolf, 1_000L, 30_000L);
        assertEquals(PopulationRules.CompanionState.RECOVERING, recovering.state());
        assertFalse(PopulationRules.maySummonCompanion(
                recovering, OWNER, 2_000L, 0, 1, true));
        assertTrue(PopulationRules.maySummonCompanion(
                recovering, OWNER, 31_000L, 0, 1, true));
        assertFalse(PopulationRules.maySummonCompanion(
                recovering, GROUP, 31_000L, 0, 1, true));
        assertFalse(PopulationRules.maySummonCompanion(
                recovering, OWNER, 31_000L, 1, 3, true));
        assertFalse(PopulationRules.maySummonCompanion(
                recovering, OWNER, 31_000L, 0, 1, false));
    }

    @Test
    void feasibilityGateRejectsIllusionAndRequiresAllEvidence() {
        PopulationFeasibility.Evidence all = new PopulationFeasibility.Evidence(
                true, true, true, true, true, true, true, true, true);
        assertEquals(PopulationFeasibility.Verdict.REJECTED,
                PopulationFeasibility.assess(
                        PopulationFeasibility.Candidate.PACKET_ONLY_ILLUSION, all).verdict());
        PopulationFeasibility.Assessment mannequin = PopulationFeasibility.assess(
                PopulationFeasibility.Candidate.PAPER_MANNEQUIN,
                PopulationFeasibility.Evidence.none());
        assertEquals(PopulationFeasibility.Verdict.PROTOTYPE_ONLY, mannequin.verdict());
        assertEquals(9, mannequin.missingCriteria().size());
        assertTrue(mannequin.missingCriteria()
                .contains(PopulationFeasibility.Criterion.MOB_TARGETING));
        assertEquals(PopulationFeasibility.Verdict.READY_FOR_LP02,
                PopulationFeasibility.assess(
                        PopulationFeasibility.Candidate.PAPER_MANNEQUIN, all).verdict());
        // One missing criterion keeps the gate closed.
        PopulationFeasibility.Evidence noPathfinding = new PopulationFeasibility.Evidence(
                true, true, true, true, false, true, true, true, true);
        assertEquals(PopulationFeasibility.Verdict.PROTOTYPE_ONLY,
                PopulationFeasibility.assess(
                        PopulationFeasibility.Candidate.PAPER_MANNEQUIN,
                        noPathfinding).verdict());
    }
}
