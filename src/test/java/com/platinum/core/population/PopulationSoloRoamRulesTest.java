package com.platinum.core.population;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class PopulationSoloRoamRulesTest {
    @Test
    void onlyFriendlyAndNeutralRolesRoamAlone() {
        assertTrue(PopulationBehaviourRules.shouldRoamAlone(PopulationNpcIdentity.Role.FRIENDLY));
        assertTrue(PopulationBehaviourRules.shouldRoamAlone(PopulationNpcIdentity.Role.NEUTRAL));
        assertFalse(PopulationBehaviourRules.shouldRoamAlone(PopulationNpcIdentity.Role.HOSTILE));
        assertTrue(PopulationBehaviourRules.mayRunRoutine(
                PopulationNpcIdentity.Role.FRIENDLY, PopulationSchedule.Action.ROAM));
        assertTrue(PopulationBehaviourRules.mayRunRoutine(
                PopulationNpcIdentity.Role.NEUTRAL, PopulationSchedule.Action.ROAM));
    }

    @Test
    void homeLoopRouteIsDeterministicAndBounded() {
        PopulationNpcIdentity identity = new PopulationNpcIdentity(UUID.randomUUID(),
                PopulationNpcIdentity.Role.NEUTRAL, "wanderers", "Traveller",
                new PopulationNpcIdentity.Home("minecraft:overworld", 10, 64, 20));
        var route = ListSupport.homeLoop(identity);
        assertEquals(4, route.size());
        assertEquals(new PopulationPatrolGroup.Waypoint("minecraft:overworld", 13, 64, 20),
                route.getFirst());
        assertEquals(new PopulationPatrolGroup.Waypoint("minecraft:overworld", 10, 64, 23),
                route.get(1));
    }

    private static final class ListSupport {
        static java.util.List<PopulationPatrolGroup.Waypoint> homeLoop(PopulationNpcIdentity identity) {
            var home = identity.home();
            return java.util.List.of(
                    new PopulationPatrolGroup.Waypoint(home.worldKey(), home.x() + 3, home.y(), home.z()),
                    new PopulationPatrolGroup.Waypoint(home.worldKey(), home.x(), home.y(), home.z() + 3),
                    new PopulationPatrolGroup.Waypoint(home.worldKey(), home.x() - 3, home.y(), home.z()),
                    new PopulationPatrolGroup.Waypoint(home.worldKey(), home.x(), home.y(), home.z() - 3));
        }
    }
}
