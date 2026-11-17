package com.platinum.core.population;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class PopulationBehaviourDirectoryTest {
    @TempDir Path directory;

    private PopulationNpcDirectory createNpcs() throws Exception {
        PopulationNpcDirectory npcs = new PopulationNpcDirectory(
                new PopulationNpcRepository(directory, Logger.getLogger("population-directory-test")));
        npcs.load();
        npcs.register(new PopulationNpcIdentity(UUID.fromString("00000000-0000-0000-0000-000000000001"),
                PopulationNpcIdentity.Role.HOSTILE, "raiders/north", "Raider One",
                new PopulationNpcIdentity.Home("minecraft:overworld", 0, 64, 0)));
        npcs.register(new PopulationNpcIdentity(UUID.fromString("00000000-0000-0000-0000-000000000002"),
                PopulationNpcIdentity.Role.HOSTILE, "raiders/north", "Raider Two",
                new PopulationNpcIdentity.Home("minecraft:overworld", 1, 64, 0)));
        return npcs;
    }

    @Test
    void persistsOnlyRoleAllowedSchedulesAndValidPatrolMembership() throws Exception {
        PopulationNpcDirectory npcs = createNpcs();
        PopulationBehaviourDirectory behaviours = new PopulationBehaviourDirectory(
                new PopulationBehaviourRepository(directory, Logger.getLogger("population-directory-test")), npcs);
        behaviours.load();
        UUID first = UUID.fromString("00000000-0000-0000-0000-000000000001");
        UUID second = UUID.fromString("00000000-0000-0000-0000-000000000002");
        PopulationSchedule schedule = new PopulationSchedule(PopulationSchedule.Action.REST,
                List.of(new PopulationSchedule.Window(0, 8_000, PopulationSchedule.Action.PATROL, 0)));
        behaviours.putSchedule(first, schedule);
        UUID groupId = UUID.randomUUID();
        PopulationPatrolGroup group = new PopulationPatrolGroup(groupId, "raiders/north", first,
                List.of(first, second),
                List.of(new PopulationPatrolGroup.Waypoint("minecraft:overworld", 0, 64, 0),
                        new PopulationPatrolGroup.Waypoint("minecraft:overworld", 10, 64, 0)));
        behaviours.registerPatrol(group);

        assertEquals(schedule, behaviours.schedule(first).orElseThrow());
        assertEquals(1, behaviours.patrolsFor(second).size());
    }

    @Test
    void rejectsFriendlyNpcPatrolAction() throws Exception {
        PopulationNpcDirectory npcs = new PopulationNpcDirectory(
                new PopulationNpcRepository(directory, Logger.getLogger("population-directory-test")));
        npcs.load();
        UUID friendly = UUID.randomUUID();
        npcs.register(new PopulationNpcIdentity(friendly, PopulationNpcIdentity.Role.FRIENDLY,
                "town", "Villager", new PopulationNpcIdentity.Home("minecraft:overworld", 0, 64, 0)));
        PopulationBehaviourDirectory behaviours = new PopulationBehaviourDirectory(
                new PopulationBehaviourRepository(directory, Logger.getLogger("population-directory-test")), npcs);
        behaviours.load();

        PopulationSchedule schedule = new PopulationSchedule(PopulationSchedule.Action.IDLE,
                List.of(new PopulationSchedule.Window(0, 1_000, PopulationSchedule.Action.PATROL, 0)));
        assertThrows(IllegalArgumentException.class, () -> behaviours.putSchedule(friendly, schedule));
    }
}
