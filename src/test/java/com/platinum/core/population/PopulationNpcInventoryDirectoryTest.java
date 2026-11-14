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
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class PopulationNpcInventoryDirectoryTest {
    @BeforeAll
    static void startMockServer() { MockBukkit.mock(); }

    @AfterAll
    static void stopMockServer() { MockBukkit.unmock(); }

    @TempDir Path directory;

    @Test
    void persistsInventoryOnlyForKnownNpcAndReloadsIt() throws Exception {
        PopulationNpcDirectory npcs = new PopulationNpcDirectory(
                new PopulationNpcRepository(directory, Logger.getLogger("population-inventory-directory-test")));
        npcs.load();
        UUID npcId = UUID.randomUUID();
        npcs.register(new PopulationNpcIdentity(npcId, PopulationNpcIdentity.Role.HOSTILE,
                "raiders", "Raider", new PopulationNpcIdentity.Home("minecraft:overworld", 0, 64, 0)));
        PopulationNpcInventoryRepository repository = new PopulationNpcInventoryRepository(
                directory, Logger.getLogger("population-inventory-directory-test"));
        PopulationNpcInventoryDirectory inventory = new PopulationNpcInventoryDirectory(repository, npcs);
        inventory.load();
        java.util.List<ItemStack> initial = new java.util.ArrayList<>(
                java.util.Collections.nCopies(PopulationNpcEquipmentAdapter.TOTAL_SLOTS, null));
        initial.set(0, new ItemStack(Material.GOLD_INGOT, 2));
        inventory.replace(npcId, initial, 1_800_000_000_000L);

        PopulationNpcInventoryDirectory restored = new PopulationNpcInventoryDirectory(repository, npcs);
        restored.load();
        assertEquals(2, restored.items(npcId).get(0).getAmount());
        assertThrows(IllegalArgumentException.class, () -> inventory.replace(UUID.randomUUID(),
                java.util.Collections.nCopies(PopulationNpcEquipmentAdapter.TOTAL_SLOTS, null),
                1_800_000_000_001L));
    }

    @Test
    void depositMergesStacksAndPreservesEquipmentSlots() throws Exception {
        PopulationNpcDirectory npcs = new PopulationNpcDirectory(
                new PopulationNpcRepository(directory, Logger.getLogger("population-inventory-directory-test")));
        npcs.load();
        UUID npcId = UUID.randomUUID();
        npcs.register(new PopulationNpcIdentity(npcId, PopulationNpcIdentity.Role.FRIENDLY,
                "town", "Gatherer", new PopulationNpcIdentity.Home("minecraft:overworld", 0, 64, 0)));
        PopulationNpcInventoryDirectory inventory = new PopulationNpcInventoryDirectory(
                new PopulationNpcInventoryRepository(directory, Logger.getLogger("population-inventory-directory-test")), npcs);
        inventory.load();

        java.util.List<ItemStack> initial = new java.util.ArrayList<>(
                java.util.Collections.nCopies(PopulationNpcEquipmentAdapter.TOTAL_SLOTS, null));
        initial.set(0, new ItemStack(Material.DIAMOND, 60));
        initial.set(PopulationNpcEquipmentAdapter.ARMOUR_START, new ItemStack(Material.IRON_HELMET));
        inventory.replace(npcId, initial, 1_800_000_000_000L);

        PopulationNpcInventoryDirectory.DepositResult result = inventory.deposit(npcId,
                List.of(new ItemStack(Material.DIAMOND, 10), new ItemStack(Material.STONE, 5)),
                1_800_000_000_001L);

        assertEquals(15, result.acceptedItems());
        assertTrue(result.leftovers().isEmpty());
        assertEquals(64, inventory.items(npcId).get(0).getAmount());
        assertEquals(6, inventory.items(npcId).get(1).getAmount());
        assertEquals(Material.STONE, inventory.items(npcId).get(2).getType());
        assertEquals(Material.IRON_HELMET,
                inventory.items(npcId).get(PopulationNpcEquipmentAdapter.ARMOUR_START).getType());
    }

    @Test
    void depositReturnsItemsWhenCarriedSlotsAreFull() throws Exception {
        PopulationNpcDirectory npcs = new PopulationNpcDirectory(
                new PopulationNpcRepository(directory, Logger.getLogger("population-inventory-directory-test")));
        npcs.load();
        UUID npcId = UUID.randomUUID();
        npcs.register(new PopulationNpcIdentity(npcId, PopulationNpcIdentity.Role.HOSTILE,
                "raiders", "Raider", new PopulationNpcIdentity.Home("minecraft:overworld", 0, 64, 0)));
        PopulationNpcInventoryDirectory inventory = new PopulationNpcInventoryDirectory(
                new PopulationNpcInventoryRepository(directory, Logger.getLogger("population-inventory-directory-test")), npcs);
        inventory.load();

        java.util.List<ItemStack> full = new java.util.ArrayList<>(
                java.util.Collections.nCopies(PopulationNpcEquipmentAdapter.TOTAL_SLOTS, null));
        for (int i = 0; i < PopulationNpcEquipmentAdapter.CARRIED_SLOTS; i++) {
            full.set(i, new ItemStack(Material.STONE, 64));
        }
        inventory.replace(npcId, full, 1_800_000_000_000L);

        PopulationNpcInventoryDirectory.DepositResult result = inventory.deposit(npcId,
                List.of(new ItemStack(Material.DIAMOND, 3)), 1_800_000_000_001L);

        assertEquals(0, result.acceptedItems());
        assertEquals(1, result.leftovers().size());
        assertEquals(3, result.leftovers().get(0).getAmount());
    }


    @Test
    void refusesToDeleteNonEmptyInventory() throws Exception {
        PopulationNpcDirectory npcs = new PopulationNpcDirectory(
                new PopulationNpcRepository(directory, Logger.getLogger("population-inventory-directory-test")));
        npcs.load();
        UUID npcId = UUID.randomUUID();
        npcs.register(new PopulationNpcIdentity(npcId, PopulationNpcIdentity.Role.NEUTRAL,
                "town", "Resident", new PopulationNpcIdentity.Home("minecraft:overworld", 0, 64, 0)));
        PopulationNpcInventoryDirectory inventory = new PopulationNpcInventoryDirectory(
                new PopulationNpcInventoryRepository(directory, Logger.getLogger("population-inventory-directory-test")), npcs);
        inventory.load();
        java.util.List<ItemStack> slots = new java.util.ArrayList<>(
                java.util.Collections.nCopies(PopulationNpcEquipmentAdapter.TOTAL_SLOTS, null));
        slots.set(0, new ItemStack(Material.EMERALD, 1));
        inventory.replace(npcId, slots, 1_800_000_000_000L);

        assertThrows(IllegalStateException.class, () -> inventory.remove(npcId));
        assertTrue(inventory.find(npcId).isPresent());
    }


    @Test
    void receiptBackedDepositSurvivesReloadAndRejectsReplay() throws Exception {
        PopulationNpcDirectory npcs = new PopulationNpcDirectory(
                new PopulationNpcRepository(directory, Logger.getLogger("population-inventory-directory-test")));
        npcs.load();
        UUID npcId = UUID.randomUUID();
        npcs.register(new PopulationNpcIdentity(npcId, PopulationNpcIdentity.Role.FRIENDLY,
                "town", "Gatherer", new PopulationNpcIdentity.Home("minecraft:overworld", 0, 64, 0)));
        PopulationNpcInventoryRepository repository = new PopulationNpcInventoryRepository(
                directory, Logger.getLogger("population-inventory-directory-test"));
        PopulationNpcInventoryDirectory inventory = new PopulationNpcInventoryDirectory(repository, npcs);
        inventory.load();
        UUID transactionId = UUID.randomUUID();

        var first = inventory.depositOnce(npcId, transactionId,
                List.of(new ItemStack(Material.DIAMOND, 3)), 1_800_000_000_000L);
        assertTrue(first.committed());
        assertFalse(first.alreadyApplied());
        assertEquals(3, first.acceptedItems());

        PopulationNpcInventoryDirectory restored = new PopulationNpcInventoryDirectory(repository, npcs);
        restored.load();
        assertTrue(restored.hasDepositReceipt(npcId, transactionId));
        var replay = restored.depositOnce(npcId, transactionId,
                List.of(new ItemStack(Material.DIAMOND, 3)), 1_800_000_000_001L);
        assertTrue(replay.committed());
        assertTrue(replay.alreadyApplied());
        assertEquals(3, restored.items(npcId).get(0).getAmount());
    }

    @Test
    void receiptBackedDepositIsAllOrNothingWhenInventoryCannotFitEverything() throws Exception {
        PopulationNpcDirectory npcs = new PopulationNpcDirectory(
                new PopulationNpcRepository(directory, Logger.getLogger("population-inventory-directory-test")));
        npcs.load();
        UUID npcId = UUID.randomUUID();
        npcs.register(new PopulationNpcIdentity(npcId, PopulationNpcIdentity.Role.HOSTILE,
                "raiders", "Raider", new PopulationNpcIdentity.Home("minecraft:overworld", 0, 64, 0)));
        PopulationNpcInventoryDirectory inventory = new PopulationNpcInventoryDirectory(
                new PopulationNpcInventoryRepository(directory, Logger.getLogger("population-inventory-directory-test")), npcs);
        inventory.load();
        java.util.List<ItemStack> full = new java.util.ArrayList<>(
                java.util.Collections.nCopies(PopulationNpcEquipmentAdapter.TOTAL_SLOTS, null));
        for (int i = 0; i < PopulationNpcEquipmentAdapter.CARRIED_SLOTS; i++) {
            full.set(i, new ItemStack(Material.STONE, 64));
        }
        inventory.replace(npcId, full, 1_800_000_000_000L);
        UUID transactionId = UUID.randomUUID();

        var result = inventory.depositOnce(npcId, transactionId,
                List.of(new ItemStack(Material.DIAMOND, 3)), 1_800_000_000_001L);
        assertFalse(result.committed());
        assertFalse(inventory.hasDepositReceipt(npcId, transactionId));
        assertEquals(3, result.leftovers().getFirst().getAmount());
    }

    @Test
    void inventoryReplacementPreservesExistingDepositReceipts() throws Exception {
        PopulationNpcDirectory npcs = new PopulationNpcDirectory(
                new PopulationNpcRepository(directory, Logger.getLogger("population-inventory-directory-test")));
        npcs.load();
        UUID npcId = UUID.randomUUID();
        npcs.register(new PopulationNpcIdentity(npcId, PopulationNpcIdentity.Role.NEUTRAL,
                "town", "Resident", new PopulationNpcIdentity.Home("minecraft:overworld", 0, 64, 0)));
        PopulationNpcInventoryDirectory inventory = new PopulationNpcInventoryDirectory(
                new PopulationNpcInventoryRepository(directory, Logger.getLogger("population-inventory-directory-test")), npcs);
        inventory.load();
        UUID transactionId = UUID.randomUUID();
        inventory.depositOnce(npcId, transactionId, List.of(new ItemStack(Material.EMERALD, 1)),
                1_800_000_000_000L);
        inventory.replace(npcId, inventory.items(npcId), 1_800_000_000_001L);

        assertTrue(inventory.hasDepositReceipt(npcId, transactionId));
        assertThrows(IllegalStateException.class, () -> inventory.remove(npcId));
    }

}
