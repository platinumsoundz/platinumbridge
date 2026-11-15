package com.platinum.core.population;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class PopulationNpcRepositoryTest {
    @Test
    void savesAndLoadsStableIdentities() throws Exception {
        Path root = Files.createTempDirectory("population-store");
        PopulationNpcRepository repository = new PopulationNpcRepository(root, Logger.getLogger("test"));
        var first = identity(PopulationNpcIdentity.Role.FRIENDLY, "settlement/one");
        var second = identity(PopulationNpcIdentity.Role.HOSTILE, "raiders/north");

        repository.saveAll(List.of(first, second));
        var loaded = repository.loadAll();

        assertEquals(2, loaded.size());
        assertEquals(first, loaded.get(first.npcId()));
        assertEquals(second, loaded.get(second.npcId()));
    }

    @Test
    void rejectsDuplicateIdsAndOversizedPopulationBeforeWriting() throws Exception {
        Path root = Files.createTempDirectory("population-store");
        PopulationNpcRepository repository = new PopulationNpcRepository(root, Logger.getLogger("test"));
        var identity = identity(PopulationNpcIdentity.Role.NEUTRAL, "travellers");

        assertThrows(java.io.IOException.class, () -> repository.saveAll(List.of(identity, identity)));
        assertThrows(java.io.IOException.class, () -> repository.saveAll(
                java.util.Collections.nCopies(PopulationNpcRepository.MAX_NPCS + 1, identity)));
    }

    @Test
    void failsClosedOnCorruptPrimaryWithoutBackup() throws Exception {
        Path root = Files.createTempDirectory("population-store");
        Path directory = Files.createDirectories(root.resolve("population"));
        Files.writeString(directory.resolve("npcs.yml"), "schema-version: [broken");
        PopulationNpcRepository repository = new PopulationNpcRepository(root, Logger.getLogger("test"));

        assertThrows(java.io.IOException.class, repository::loadAll);
    }

    @Test
    void recoversFromCorruptPrimaryUsingValidBackup() throws Exception {
        Path root = Files.createTempDirectory("population-store");
        Path directory = Files.createDirectories(root.resolve("population"));
        PopulationNpcRepository repository = new PopulationNpcRepository(root, Logger.getLogger("test"));
        var identity = identity(PopulationNpcIdentity.Role.HOSTILE, "raiders/east");
        repository.saveAll(List.of(identity));
        Files.copy(directory.resolve("npcs.yml"), directory.resolve("npcs.yml.bak"));
        Files.writeString(directory.resolve("npcs.yml"), "schema-version: [broken");

        assertEquals(identity, repository.loadAll().get(identity.npcId()));
    }


    @Test
    void archivesDamagedIdentityPrimaryWhenSavingRecoveredBackupState() throws Exception {
        Path root = Files.createTempDirectory("population-store");
        Path directory = Files.createDirectories(root.resolve("population"));
        PopulationNpcRepository repository = new PopulationNpcRepository(root, Logger.getLogger("test"));
        var first = identity(PopulationNpcIdentity.Role.FRIENDLY, "settlement/one");
        var second = identity(PopulationNpcIdentity.Role.HOSTILE, "raiders/north");
        var third = identity(PopulationNpcIdentity.Role.NEUTRAL, "travellers");
        repository.saveAll(List.of(first));
        repository.saveAll(List.of(first, second));
        Path primary = directory.resolve("npcs.yml");
        String damaged = "schema-version: [broken\\n";
        Files.writeString(primary, damaged);

        assertEquals(first, repository.loadAll().get(first.npcId()));
        repository.saveAll(List.of(first, third));

        assertEquals(first, repository.loadAll().get(first.npcId()));
        assertEquals(third, repository.loadAll().get(third.npcId()));
        try (var files = Files.list(directory)) {
            Path archive = files.filter(candidate -> candidate.getFileName().toString()
                    .startsWith("npcs.yml.corrupt-")).findFirst().orElseThrow();
            assertEquals(damaged, Files.readString(archive));
        }
    }

    @Test
    void refusesToOverwriteBackupOnlyIdentityHistoryBeforeLoadingIt() throws Exception {
        Path root = Files.createTempDirectory("population-store");
        Path directory = Files.createDirectories(root.resolve("population"));
        PopulationNpcRepository firstRepository = new PopulationNpcRepository(root, Logger.getLogger("test"));
        var first = identity(PopulationNpcIdentity.Role.FRIENDLY, "settlement/one");
        var second = identity(PopulationNpcIdentity.Role.HOSTILE, "raiders/north");
        firstRepository.saveAll(List.of(first));
        firstRepository.saveAll(List.of(first, second));
        Path primary = directory.resolve("npcs.yml");
        Path backup = directory.resolve("npcs.yml.bak");
        String originalBackup = Files.readString(backup);
        Files.delete(primary);

        PopulationNpcRepository notLoaded = new PopulationNpcRepository(root, Logger.getLogger("test"));
        assertThrows(java.io.IOException.class, () -> notLoaded.saveAll(List.of(second)));
        assertEquals(originalBackup, Files.readString(backup));
        assertFalse(Files.exists(primary));
    }

    private static PopulationNpcIdentity identity(PopulationNpcIdentity.Role role, String faction) {
        return new PopulationNpcIdentity(UUID.randomUUID(), role, faction, "Population NPC",
                new PopulationNpcIdentity.Home("minecraft:overworld", 12, 64, -8));
    }
}
