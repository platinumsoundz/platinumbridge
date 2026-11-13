package com.platinum.core.population;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class PopulationBehaviourRepositoryTest {
    @TempDir Path directory;

    @Test
    void persistsAndReloadsDailySchedulesAndPatrolRoutes() throws Exception {
        PopulationBehaviourRepository repository = new PopulationBehaviourRepository(
                directory, Logger.getLogger("population-behaviour-test"));
        UUID npc = UUID.randomUUID();
        UUID leader = UUID.randomUUID();
        UUID member = UUID.randomUUID();
        UUID groupId = UUID.randomUUID();
        PopulationSchedule schedule = new PopulationSchedule(PopulationSchedule.Action.REST,
                List.of(new PopulationSchedule.Window(0, 6_000, PopulationSchedule.Action.PATROL, 1)));
        PopulationPatrolGroup group = new PopulationPatrolGroup(groupId, "raiders/north", leader,
                List.of(leader, member),
                List.of(new PopulationPatrolGroup.Waypoint("minecraft:overworld", 1, 64, 2),
                        new PopulationPatrolGroup.Waypoint("minecraft:overworld", 10, 64, 12)));

        repository.save(new PopulationBehaviourRepository.Snapshot(
                Map.of(npc, schedule), Map.of(groupId, group)));
        PopulationBehaviourRepository.Snapshot restored = repository.load();

        assertEquals(schedule.actionAt(1_000), restored.schedules().get(npc).actionAt(1_000));
        assertEquals(group, restored.patrolGroups().get(groupId));
    }

    @Test
    void emptySnapshotIsAValidInitialState() throws Exception {
        PopulationBehaviourRepository repository = new PopulationBehaviourRepository(
                directory, Logger.getLogger("population-behaviour-test"));
        assertTrue(repository.load().schedules().isEmpty());
        assertTrue(repository.load().patrolGroups().isEmpty());
    }
}
