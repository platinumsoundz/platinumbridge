package com.platinum.core.tombstone;

import com.platinum.test.MockBukkitExtension;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockBukkitExtension.class)
class TombstoneRepositoryTest {
    @TempDir Path directory;

    @Test
    void savesAndReloadsPermanentRecords() throws Exception {
        TombstoneRepository repository = new TombstoneRepository(directory, Logger.getLogger("tombstone-test"));
        UUID id = UUID.randomUUID();
        TombstoneRecord record = TombstoneRecord.fromItems(id, UUID.randomUUID(), "Player",
                UUID.randomUUID(), "minecraft:overworld", 12, 65, -8,
                1_800_000_000_000L, "Killed by Zombie", List.of(new ItemStack(Material.STONE)));

        repository.saveAll(List.of(record));
        Map<UUID, TombstoneRecord> loaded = repository.loadAll();

        assertEquals(1, loaded.size());
        TombstoneRecord restored = loaded.get(id);
        assertNotNull(restored);
        assertEquals(record.ownerId(), restored.ownerId());
        assertEquals(record.worldKey(), restored.worldKey());
        assertArrayEquals(record.itemPayload(), restored.itemPayload());
        assertFalse(restored.retrieved());
    }

    @Test
    void refusesDuplicateTombstoneIdentities() {
        TombstoneRepository repository = new TombstoneRepository(directory, Logger.getLogger("tombstone-test"));
        UUID id = UUID.randomUUID();
        TombstoneRecord first = new TombstoneRecord(id, UUID.randomUUID(), "One",
                UUID.randomUUID(), "minecraft:overworld", 0, 64, 0,
                1_800_000_000_000L, "Unknown", new byte[]{1}, false);
        TombstoneRecord second = new TombstoneRecord(id, UUID.randomUUID(), "Two",
                UUID.randomUUID(), "minecraft:overworld", 1, 64, 1,
                1_800_000_000_001L, "Unknown", new byte[]{2}, false);

        assertThrows(java.io.IOException.class, () -> repository.saveAll(List.of(first, second)));
    }
}
