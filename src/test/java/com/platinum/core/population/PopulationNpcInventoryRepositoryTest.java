package com.platinum.core.population;

import org.junit.jupiter.api.extension.ExtendWith;
import com.platinum.test.MockBukkitExtension;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockBukkitExtension.class)
class PopulationNpcInventoryRepositoryTest {
    @TempDir Path directory;


    @Test
    void archivesDamagedInventoryPrimaryAfterValidatedBackupRecovery() throws Exception {
        PopulationNpcInventoryRepository repository = new PopulationNpcInventoryRepository(
                directory, Logger.getLogger("population-inventory-test"));
        UUID firstId = UUID.randomUUID(), secondId = UUID.randomUUID();
        PopulationNpcInventoryRecord first = PopulationNpcInventoryRecord.fromItems(firstId,
                1_800_000_000_000L, List.of(new ItemStack(Material.IRON_INGOT, 12)));
        PopulationNpcInventoryRecord second = PopulationNpcInventoryRecord.fromItems(secondId,
                1_800_000_000_100L, List.of(new ItemStack(Material.BREAD, 4)));
        repository.saveAll(List.of(first));
        repository.saveAll(List.of(first, second));
        Path primary = directory.resolve("population/inventories.yml");
        String damaged = "schema-version: [broken\\n";
        java.nio.file.Files.writeString(primary, damaged);

        assertTrue(repository.loadAll().containsKey(firstId));
        repository.saveAll(List.of(first));

        assertTrue(repository.loadAll().containsKey(firstId));
        try (var files = java.nio.file.Files.list(primary.getParent())) {
            Path archive = files.filter(candidate -> candidate.getFileName().toString()
                    .startsWith("inventories.yml.corrupt-")).findFirst().orElseThrow();
            assertEquals(damaged, java.nio.file.Files.readString(archive));
        }
    }

    @Test
    void refusesToOverwriteBackupOnlyInventoryHistoryBeforeLoading() throws Exception {
        PopulationNpcInventoryRepository firstRepository = new PopulationNpcInventoryRepository(
                directory, Logger.getLogger("population-inventory-test"));
        UUID firstId = UUID.randomUUID(), secondId = UUID.randomUUID();
        PopulationNpcInventoryRecord first = PopulationNpcInventoryRecord.fromItems(firstId,
                1_800_000_000_000L, List.of(new ItemStack(Material.IRON_INGOT, 12)));
        PopulationNpcInventoryRecord second = PopulationNpcInventoryRecord.fromItems(secondId,
                1_800_000_000_100L, List.of(new ItemStack(Material.BREAD, 4)));
        firstRepository.saveAll(List.of(first));
        firstRepository.saveAll(List.of(first, second));
        Path primary = directory.resolve("population/inventories.yml");
        Path backup = directory.resolve("population/inventories.yml.bak");
        String originalBackup = java.nio.file.Files.readString(backup);
        java.nio.file.Files.delete(primary);

        PopulationNpcInventoryRepository notLoaded = new PopulationNpcInventoryRepository(
                directory, Logger.getLogger("population-inventory-test"));
        assertThrows(java.io.IOException.class, () -> notLoaded.saveAll(List.of(second)));
        assertEquals(originalBackup, java.nio.file.Files.readString(backup));
        assertFalse(java.nio.file.Files.exists(primary));
    }

    @Test
    void persistsAndReloadsInventorySnapshots() throws Exception {
        PopulationNpcInventoryRepository repository = new PopulationNpcInventoryRepository(
                directory, Logger.getLogger("population-inventory-test"));
        UUID npc = UUID.randomUUID();
        PopulationNpcInventoryRecord record = PopulationNpcInventoryRecord.fromItems(npc,
                1_800_000_000_000L,
                java.util.Arrays.asList(new ItemStack(Material.IRON_INGOT, 12), null,
                        new ItemStack(Material.BREAD, 4)));
        repository.saveAll(List.of(record));

        Map<UUID, PopulationNpcInventoryRecord> restored = repository.loadAll();
        assertEquals(12, restored.get(npc).items().get(0).getAmount());
        assertNull(restored.get(npc).items().get(1));
        assertEquals(4, restored.get(npc).items().get(2).getAmount());
    }
}
