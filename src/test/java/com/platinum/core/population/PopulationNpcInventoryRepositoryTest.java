package com.platinum.core.population;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.AfterAll;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class PopulationNpcInventoryRepositoryTest {
    @BeforeAll
    static void startMockServer() { MockBukkit.mock(); }

    @AfterAll
    static void stopMockServer() { MockBukkit.unmock(); }

    @TempDir Path directory;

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
