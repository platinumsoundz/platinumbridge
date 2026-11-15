package com.platinum.core.population;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class PopulationNpcLifeRepositoryTest {
    @TempDir Path directory;


    @Test
    void archivesDamagedLifeStatePrimaryAfterValidatedBackupRecovery() throws Exception {
        PopulationNpcLifeRepository repository = new PopulationNpcLifeRepository(
                directory, Logger.getLogger("population-life-test"));
        UUID firstId = UUID.randomUUID();
        UUID secondId = UUID.randomUUID();
        long now = 1_800_000_000_000L;
        PopulationNpcLifeState first = PopulationNpcLifeState.defeated(firstId, now, 60_000L,
                "minecraft:overworld", 1, 64, 2, "Killed by Zombie");
        PopulationNpcLifeState second = PopulationNpcLifeState.defeated(secondId, now, 60_000L,
                "minecraft:overworld", 3, 64, 4, "Killed by Skeleton");
        repository.saveAll(java.util.List.of(first));
        repository.saveAll(java.util.List.of(first, second));
        Path primary = directory.resolve("population/life-states.yml");
        String damaged = "schema-version: [broken\\n";
        java.nio.file.Files.writeString(primary, damaged);

        assertEquals(first, repository.loadAll().get(firstId));
        repository.saveAll(java.util.List.of(first));

        assertEquals(first, repository.loadAll().get(firstId));
        try (var files = java.nio.file.Files.list(primary.getParent())) {
            Path archive = files.filter(candidate -> candidate.getFileName().toString()
                    .startsWith("life-states.yml.corrupt-")).findFirst().orElseThrow();
            assertEquals(damaged, java.nio.file.Files.readString(archive));
        }
    }


    @Test
    void refusesToOverwriteBackupOnlyLifeStateBeforeLoading() throws Exception {
        PopulationNpcLifeRepository firstRepository = new PopulationNpcLifeRepository(
                directory, Logger.getLogger("population-life-test"));
        UUID firstId = UUID.randomUUID();
        UUID secondId = UUID.randomUUID();
        long now = 1_800_000_000_000L;
        PopulationNpcLifeState first = PopulationNpcLifeState.defeated(firstId, now, 60_000L,
                "minecraft:overworld", 1, 64, 2, "Killed by Zombie");
        PopulationNpcLifeState second = PopulationNpcLifeState.defeated(secondId, now, 60_000L,
                "minecraft:overworld", 3, 64, 4, "Killed by Skeleton");
        firstRepository.saveAll(java.util.List.of(first));
        firstRepository.saveAll(java.util.List.of(first, second));
        Path primary = directory.resolve("population/life-states.yml");
        Path backup = directory.resolve("population/life-states.yml.bak");
        String originalBackup = java.nio.file.Files.readString(backup);
        java.nio.file.Files.delete(primary);

        PopulationNpcLifeRepository notLoaded = new PopulationNpcLifeRepository(
                directory, Logger.getLogger("population-life-test"));
        assertThrows(java.io.IOException.class, () -> notLoaded.saveAll(java.util.List.of(second)));
        assertEquals(originalBackup, java.nio.file.Files.readString(backup));
        assertFalse(java.nio.file.Files.exists(primary));
    }

    @Test
    void persistsAndReloadsPendingAndReviewStates() throws Exception {
        PopulationNpcLifeRepository repository = new PopulationNpcLifeRepository(
                directory, Logger.getLogger("population-life-test"));
        UUID pendingId = UUID.randomUUID();
        UUID reviewId = UUID.randomUUID();
        long now = 1_800_000_000_000L;
        PopulationNpcLifeState pending = PopulationNpcLifeState.defeated(pendingId, now, 60_000L,
                "minecraft:overworld", 1, 64, 2, "Killed by Zombie");
        PopulationNpcLifeState review = PopulationNpcLifeState.defeated(reviewId, now, 60_000L,
                "minecraft:overworld", 3, 64, 4, "Unknown").requireReview(now + 120_000L);

        repository.saveAll(java.util.List.of(pending, review));
        Map<UUID, PopulationNpcLifeState> restored = repository.loadAll();

        assertEquals(pending, restored.get(pendingId));
        assertEquals(review, restored.get(reviewId));
    }
}
