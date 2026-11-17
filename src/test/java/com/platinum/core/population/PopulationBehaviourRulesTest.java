package com.platinum.core.population;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class PopulationBehaviourRulesTest {
    @Test
    void onlyHostileInhabitantsJoinPatrolsAndFriendlyNeutralRemainSolo() {
        assertTrue(PopulationBehaviourRules.mayJoinPatrol(PopulationNpcIdentity.Role.HOSTILE));
        assertFalse(PopulationBehaviourRules.mayJoinPatrol(PopulationNpcIdentity.Role.FRIENDLY));
        assertFalse(PopulationBehaviourRules.mayJoinPatrol(PopulationNpcIdentity.Role.NEUTRAL));
        assertTrue(PopulationBehaviourRules.shouldRoamAlone(PopulationNpcIdentity.Role.FRIENDLY));
        assertTrue(PopulationBehaviourRules.shouldRoamAlone(PopulationNpcIdentity.Role.NEUTRAL));
        assertFalse(PopulationBehaviourRules.shouldRoamAlone(PopulationNpcIdentity.Role.HOSTILE));
    }

    @Test
    void routineActionsAreRoleBounded() {
        assertTrue(PopulationBehaviourRules.mayRunRoutine(
                PopulationNpcIdentity.Role.HOSTILE, PopulationSchedule.Action.PATROL));
        assertFalse(PopulationBehaviourRules.mayRunRoutine(
                PopulationNpcIdentity.Role.NEUTRAL, PopulationSchedule.Action.PATROL));
        assertTrue(PopulationBehaviourRules.mayRunRoutine(
                PopulationNpcIdentity.Role.FRIENDLY, PopulationSchedule.Action.TRADE));
        assertFalse(PopulationBehaviourRules.mayRunRoutine(
                PopulationNpcIdentity.Role.HOSTILE, PopulationSchedule.Action.TRADE));
        assertTrue(PopulationBehaviourRules.mayRunRoutine(
                PopulationNpcIdentity.Role.NEUTRAL, PopulationSchedule.Action.GATHER));
    }

    @Test
    void hostilityNeverOverridesSafeZonesOrProtection() {
        var relations = new PopulationFactionRelations(Set.of(),
                Set.of(PopulationFactionRelations.Pair.of("raiders", "town")));
        assertTrue(PopulationBehaviourRules.mayAttack(PopulationNpcIdentity.Role.HOSTILE,
                "raiders", "town", relations, false, false));
        assertFalse(PopulationBehaviourRules.mayAttack(PopulationNpcIdentity.Role.HOSTILE,
                "raiders", "town", relations, true, false));
        assertFalse(PopulationBehaviourRules.mayAttack(PopulationNpcIdentity.Role.HOSTILE,
                "raiders", "town", relations, false, true));
        assertFalse(PopulationBehaviourRules.mayAttack(PopulationNpcIdentity.Role.NEUTRAL,
                "raiders", "town", relations, false, false));
    }

    @Test
    void onlyFriendlyHelpersAssistTheirFactionAllies() {
        var relations = new PopulationFactionRelations(
                Set.of(PopulationFactionRelations.Pair.of("town", "traders")), Set.of());
        assertTrue(PopulationBehaviourRules.mayAssist(PopulationNpcIdentity.Role.FRIENDLY,
                "town", "traders", relations, false, false));
        assertFalse(PopulationBehaviourRules.mayAssist(PopulationNpcIdentity.Role.NEUTRAL,
                "town", "traders", relations, false, false));
        assertFalse(PopulationBehaviourRules.mayAssist(PopulationNpcIdentity.Role.FRIENDLY,
                "town", "raiders", relations, false, false));
    }
}
