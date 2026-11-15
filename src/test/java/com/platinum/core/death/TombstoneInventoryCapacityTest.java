package com.platinum.core.death;

import org.bukkit.Material;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TombstoneInventoryCapacityTest {

    @BeforeEach
    void setUp() {
        MockBukkit.mock();
    }

    @AfterEach
    void tearDown() {
        if (MockBukkit.isMocked()) MockBukkit.unmock();
    }

    @Test
    void fillsExistingSimilarStackThenUsesEmptyStorageSlot() {
        ItemStack existing = new ItemStack(Material.DIAMOND, 60);

        assertTrue(TombstoneInventoryCapacity.canFit(
                new ItemStack[] { existing, null },
                List.of(new ItemStack(Material.DIAMOND, 8))));
    }

    @Test
    void rejectsWhenNoStorageCapacityRemains() {
        assertFalse(TombstoneInventoryCapacity.canFit(
                new ItemStack[] { new ItemStack(Material.DIAMOND, 64) },
                List.of(new ItemStack(Material.DIAMOND, 1))));
    }

    @Test
    void doesNotStackDifferentMaterials() {
        assertFalse(TombstoneInventoryCapacity.canFit(
                new ItemStack[] { new ItemStack(Material.STONE, 64) },
                List.of(new ItemStack(Material.DIAMOND, 1))));
    }

    @Test
    void accountsForMultipleIncomingStacksTogether() {
        assertFalse(TombstoneInventoryCapacity.canFit(
                new ItemStack[] { null },
                List.of(new ItemStack(Material.DIAMOND, 40),
                        new ItemStack(Material.DIAMOND, 30))));
        assertTrue(TombstoneInventoryCapacity.canFit(
                new ItemStack[] { null, null },
                List.of(new ItemStack(Material.DIAMOND, 40),
                        new ItemStack(Material.DIAMOND, 30))));
    }

    @Test
    void simulationDoesNotMutatePlayerStorageOrIncomingItems() {
        ItemStack existing = new ItemStack(Material.DIAMOND, 60);
        ItemStack incoming = new ItemStack(Material.DIAMOND, 8);
        ItemStack[] storage = { existing, null };

        assertTrue(TombstoneInventoryCapacity.canFit(storage, List.of(incoming)));

        assertEquals(60, existing.getAmount());
        assertEquals(8, incoming.getAmount());
        assertNull(storage[1]);
    }

    @Test
    void rejectsNullAirAndNonPositiveIncomingItems() {
        assertFalse(TombstoneInventoryCapacity.canFit(new ItemStack[] { null }, null));
        assertFalse(TombstoneInventoryCapacity.canFit(new ItemStack[] { null }, java.util.Collections.singletonList(null)));
        assertFalse(TombstoneInventoryCapacity.canFit(new ItemStack[] { null },
                List.of(new ItemStack(Material.AIR))));
    }

    @Test
    void rejectsInvalidExistingStorageEntry() {
        ItemStack invalid = new ItemStack(Material.DIAMOND);
        invalid.setAmount(0);

        assertFalse(TombstoneInventoryCapacity.canFit(
                new ItemStack[] { invalid },
                List.of(new ItemStack(Material.STONE))));
    }
}
