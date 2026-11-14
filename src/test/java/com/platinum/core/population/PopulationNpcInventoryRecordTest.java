package com.platinum.core.population;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.AfterAll;
import org.mockbukkit.mockbukkit.MockBukkit;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class PopulationNpcInventoryRecordTest {
    @BeforeAll
    static void startMockServer() { MockBukkit.mock(); }

    @AfterAll
    static void stopMockServer() { MockBukkit.unmock(); }

    @Test
    void defensivelyCopiesSerializedInventoryAndPreservesEmptySlots() {
        UUID npc = UUID.randomUUID();
        ItemStack diamond = new ItemStack(Material.DIAMOND, 3);
        PopulationNpcInventoryRecord record = PopulationNpcInventoryRecord.fromItems(
                npc, 1_800_000_000_000L, java.util.Arrays.asList(diamond, null));
        diamond.setAmount(1);

        List<ItemStack> restored = record.items();
        assertEquals(3, restored.get(0).getAmount());
        assertNull(restored.get(1));
        assertThrows(UnsupportedOperationException.class, () -> restored.add(new ItemStack(Material.STONE)));
    }

    @Test
    void rejectsTooManySlotsAndInvalidPayload() {
        List<ItemStack> tooMany = java.util.Collections.nCopies(65, new ItemStack(Material.STONE));
        assertThrows(IllegalArgumentException.class, () -> PopulationNpcInventoryRecord.fromItems(
                UUID.randomUUID(), 1_800_000_000_000L, tooMany));
        assertThrows(IllegalArgumentException.class, () -> new PopulationNpcInventoryRecord(
                UUID.randomUUID(), 1_800_000_000_000L, new byte[]{1, 2, 3}));
    }
}
