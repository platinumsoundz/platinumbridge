package com.platinum.core.population;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class PopulationPatrolGroupTest {
    @Test
    void acceptsBoundedGroupWithLeaderAndSameWorldRoute() {
        UUID leader = UUID.randomUUID();
        var group = new PopulationPatrolGroup(UUID.randomUUID(), "raiders/north", leader,
                List.of(leader, UUID.randomUUID()),
                List.of(new PopulationPatrolGroup.Waypoint("minecraft:overworld", 0, 64, 0),
                        new PopulationPatrolGroup.Waypoint("minecraft:overworld", 20, 64, 20)));
        assertEquals(2, group.memberNpcIds().size());
        assertTrue(group.memberNpcIds().contains(group.leaderNpcId()));
    }

    @Test
    void rejectsDuplicateMembersMissingLeaderAndOversizedGroups() {
        UUID leader = UUID.randomUUID();
        var route = List.of(new PopulationPatrolGroup.Waypoint("minecraft:overworld", 0, 64, 0),
                new PopulationPatrolGroup.Waypoint("minecraft:overworld", 10, 64, 10));
        assertThrows(IllegalArgumentException.class, () -> new PopulationPatrolGroup(
                UUID.randomUUID(), "raiders", leader, List.of(leader, leader), route));
        assertThrows(IllegalArgumentException.class, () -> new PopulationPatrolGroup(
                UUID.randomUUID(), "raiders", UUID.randomUUID(),
                List.of(leader, UUID.randomUUID()), route));
        var members = java.util.stream.IntStream.range(0, 9).mapToObj(i -> UUID.randomUUID()).toList();
        assertThrows(IllegalArgumentException.class, () -> new PopulationPatrolGroup(
                UUID.randomUUID(), "raiders", members.getFirst(), members, route));
    }

    @Test
    void rejectsCrossWorldRoutesAndUnsafeFactionIds() {
        UUID leader = UUID.randomUUID();
        assertThrows(IllegalArgumentException.class, () -> new PopulationPatrolGroup(
                UUID.randomUUID(), "raiders", leader, List.of(leader, UUID.randomUUID()),
                List.of(new PopulationPatrolGroup.Waypoint("minecraft:overworld", 0, 64, 0),
                        new PopulationPatrolGroup.Waypoint("minecraft:the_nether", 0, 64, 0))));
        assertThrows(IllegalArgumentException.class, () -> new PopulationPatrolGroup(
                UUID.randomUUID(), "../admin", leader, List.of(leader, UUID.randomUUID()),
                List.of(new PopulationPatrolGroup.Waypoint("minecraft:overworld", 0, 64, 0),
                        new PopulationPatrolGroup.Waypoint("minecraft:overworld", 10, 64, 10))));
    }
}
