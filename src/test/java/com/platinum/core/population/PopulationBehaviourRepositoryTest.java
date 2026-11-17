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
    void archivesDamagedBehaviourPrimaryAfterValidatedBackupRecovery() throws Exception {
        PopulationBehaviourRepository repository = new PopulationBehaviourRepository(
                directory, Logger.getLogger("population-behaviour-test"));
        UUID firstNpc = UUID.randomUUID(), secondNpc = UUID.randomUUID();
        PopulationSchedule firstSchedule = new PopulationSchedule(PopulationSchedule.Action.REST,
                List.of(new PopulationSchedule.Window(0, 6_000, PopulationSchedule.Action.PATROL, 1)));
        PopulationSchedule secondSchedule = new PopulationSchedule(PopulationSchedule.Action.GATHER, List.of());
        var first = new PopulationBehaviourRepository.Snapshot(Map.of(firstNpc, firstSchedule), Map.of());
        var second = new PopulationBehaviourRepository.Snapshot(
                Map.of(firstNpc, firstSchedule, secondNpc, secondSchedule), Map.of());
        repository.save(first);
        repository.save(second);
        Path primary = directory.resolve("population/behaviours.yml");
        String damaged = "schema-version: [broken\\n";
        java.nio.file.Files.writeString(primary, damaged);

        assertEquals(first, repository.load());
        repository.save(first);

        assertEquals(first, repository.load());
        try (var files = java.nio.file.Files.list(primary.getParent())) {
            Path archive = files.filter(candidate -> candidate.getFileName().toString()
                    .startsWith("behaviours.yml.corrupt-")).findFirst().orElseThrow();
            assertEquals(damaged, java.nio.file.Files.readString(archive));
        }
    }

    @Test
    void refusesToOverwriteBackupOnlyBehaviourHistoryBeforeLoading() throws Exception {
        PopulationBehaviourRepository firstRepository = new PopulationBehaviourRepository(
                directory, Logger.getLogger("population-behaviour-test"));
        UUID firstNpc = UUID.randomUUID(), secondNpc = UUID.randomUUID();
        PopulationSchedule firstSchedule = new PopulationSchedule(PopulationSchedule.Action.REST, List.of());
        PopulationSchedule secondSchedule = new PopulationSchedule(PopulationSchedule.Action.GATHER, List.of());
        var first = new PopulationBehaviourRepository.Snapshot(Map.of(firstNpc, firstSchedule), Map.of());
        var second = new PopulationBehaviourRepository.Snapshot(
                Map.of(firstNpc, firstSchedule, secondNpc, secondSchedule), Map.of());
        firstRepository.save(first);
        firstRepository.save(second);
        Path primary = directory.resolve("population/behaviours.yml");
        Path backup = directory.resolve("population/behaviours.yml.bak");
        String originalBackup = java.nio.file.Files.readString(backup);
        java.nio.file.Files.delete(primary);

        PopulationBehaviourRepository notLoaded = new PopulationBehaviourRepository(
                directory, Logger.getLogger("population-behaviour-test"));
        assertThrows(java.io.IOException.class, () -> notLoaded.save(second));
        assertEquals(originalBackup, java.nio.file.Files.readString(backup));
        assertFalse(java.nio.file.Files.exists(primary));
    }

    @Test
    void emptySnapshotIsAValidInitialState() throws Exception {
        PopulationBehaviourRepository repository = new PopulationBehaviourRepository(
                directory, Logger.getLogger("population-behaviour-test"));
        assertTrue(repository.load().schedules().isEmpty());
        assertTrue(repository.load().patrolGroups().isEmpty());
    }
}
