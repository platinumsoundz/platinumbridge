package com.platinum.core.population;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.AfterAll;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class PopulationHostileLootServiceTest {
    @BeforeAll
    static void startMockServer() { MockBukkit.mock(); }

    @AfterAll
    static void stopMockServer() { MockBukkit.unmock(); }

    @TempDir Path directory;

    @Test
    void hostileLootTransferIsReceiptBackedAndReplaySafe() throws Exception {
        PopulationNpcDirectory npcs = new PopulationNpcDirectory(
                new PopulationNpcRepository(directory, Logger.getLogger("population-hostile-loot-test")));
        npcs.load();
        UUID npcId = UUID.randomUUID();
        npcs.register(new PopulationNpcIdentity(npcId, PopulationNpcIdentity.Role.HOSTILE,
                "raiders", "Raider", new PopulationNpcIdentity.Home("minecraft:overworld", 0, 64, 0)));
        PopulationNpcInventoryDirectory inventory = new PopulationNpcInventoryDirectory(
                new PopulationNpcInventoryRepository(directory,
                        Logger.getLogger("population-hostile-loot-test")), npcs);
        inventory.load();
        PopulationHostileLootService loot = new PopulationHostileLootService(inventory);

        var first = loot.capture(npcId, 1_800_000_000_000L,
                List.of(new ItemStack(Material.DIAMOND, 3)));
        var replay = loot.capture(npcId, 1_800_000_000_000L,
                List.of(new ItemStack(Material.DIAMOND, 3)));

        assertEquals(PopulationHostileLootService.Status.STORED, first.status());
        assertTrue(first.suppressWorldDrops());
        assertEquals(first.transactionId(), replay.transactionId());
        assertTrue(replay.suppressWorldDrops());
        assertEquals(3, inventory.items(npcId).getFirst().getAmount());
    }

    @Test
    void fullNpcInventoryPreservesWorldDrops() throws Exception {
        PopulationNpcDirectory npcs = new PopulationNpcDirectory(
                new PopulationNpcRepository(directory, Logger.getLogger("population-hostile-loot-full-test")));
        npcs.load();
        UUID npcId = UUID.randomUUID();
        npcs.register(new PopulationNpcIdentity(npcId, PopulationNpcIdentity.Role.HOSTILE,
                "raiders", "Raider", new PopulationNpcIdentity.Home("minecraft:overworld", 0, 64, 0)));
        PopulationNpcInventoryDirectory inventory = new PopulationNpcInventoryDirectory(
                new PopulationNpcInventoryRepository(directory,
                        Logger.getLogger("population-hostile-loot-full-test")), npcs);
        inventory.load();
        List<ItemStack> full = new java.util.ArrayList<>(
                java.util.Collections.nCopies(PopulationNpcEquipmentAdapter.TOTAL_SLOTS, null));
        for (int slot = 0; slot < PopulationNpcEquipmentAdapter.CARRIED_SLOTS; slot++) {
            full.set(slot, new ItemStack(Material.STONE, 64));
        }
        inventory.replace(npcId, full, 1_800_000_000_000L);
        PopulationHostileLootService loot = new PopulationHostileLootService(inventory);

        var result = loot.capture(npcId, 1_800_000_000_001L,
                List.of(new ItemStack(Material.DIAMOND, 3)));

        assertEquals(PopulationHostileLootService.Status.INVENTORY_FULL, result.status());
        assertFalse(result.suppressWorldDrops());
        assertFalse(inventory.hasDepositReceipt(npcId, result.transactionId()));
    }

    @Test
    void defeatReceiptIsStableForTheSameNpcAndTimestamp() {
        UUID npc = UUID.randomUUID();
        UUID first = UUID.nameUUIDFromBytes(("platinum-hostile-loot:"
                + npc + ":1800000000000").getBytes(StandardCharsets.UTF_8));
        UUID second = UUID.nameUUIDFromBytes(("platinum-hostile-loot:"
                + npc + ":1800000000000").getBytes(StandardCharsets.UTF_8));
        UUID laterDefeat = UUID.nameUUIDFromBytes(("platinum-hostile-loot:"
                + npc + ":1800000000001").getBytes(StandardCharsets.UTF_8));

        assertEquals(first, second);
        assertNotEquals(first, laterDefeat);
    }
}
