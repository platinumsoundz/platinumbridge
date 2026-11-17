package com.platinum.core.death;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class TombstoneItemDecodingTest {
    @BeforeEach
    void setUp() { MockBukkit.mock(); }

    @AfterEach
    void tearDown() { if (MockBukkit.isMocked()) MockBukkit.unmock(); }

    @Test
    void decodesValidSerializedItemRowsWithoutChangingTheirValues() {
        ItemStack original = new ItemStack(Material.DIAMOND, 7);
        List<ItemStack> decoded = TombstoneService.decodeItems(List.of(original.serialize()));
        assertEquals(1, decoded.size());
        assertEquals(Material.DIAMOND, decoded.get(0).getType());
        assertEquals(7, decoded.get(0).getAmount());
        assertNotSame(original, decoded.get(0));
    }

    @Test
    void rejectsMissingAndMalformedItemRowsInsteadOfSilentlySkippingThem() {
        assertThrows(IllegalArgumentException.class, () -> TombstoneService.decodeItems(null));
        assertThrows(IllegalArgumentException.class, () -> TombstoneService.decodeItems(List.of("not-a-map")));
        assertThrows(IllegalArgumentException.class, () -> TombstoneService.decodeItems(List.of(Map.of())));
    }

    @Test
    void rejectsAirAndNonPositiveItemAmounts() {
        assertThrows(IllegalArgumentException.class, () ->
                TombstoneService.decodeItems(List.of(new ItemStack(Material.AIR).serialize())));
        ItemStack invalid = new ItemStack(Material.DIAMOND, 1);
        invalid.setAmount(0);
        assertThrows(IllegalArgumentException.class, () ->
                TombstoneService.decodeItems(List.of(invalid.serialize())));
    }
}
