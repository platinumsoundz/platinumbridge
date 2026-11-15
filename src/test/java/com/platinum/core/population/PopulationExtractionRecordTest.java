package com.platinum.core.population;

import org.junit.jupiter.api.extension.ExtendWith;
import com.platinum.test.MockBukkitExtension;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockBukkitExtension.class)
class PopulationExtractionRecordTest {
    @Test
    void extractionPayloadIsDefensivelyCopiedAndRoundTrips() {
        byte[] source = org.bukkit.inventory.ItemStack.serializeItemsAsBytes(
                new ItemStack[]{new ItemStack(Material.OAK_LOG, 4)});
        PopulationExtractionRecord record = new PopulationExtractionRecord(
                UUID.randomUUID(), UUID.randomUUID(), "minecraft:overworld",
                10, 64, -5, "minecraft:oak_log[axis=y]", source,
                PopulationExtractionRecord.Status.PREPARED, 1_800_000_000_000L);
        source[0] ^= 0x7f;
        assertEquals(4, record.drops().getFirst().getAmount());
        byte[] returned = record.dropsPayload();
        returned[0] ^= 0x7f;
        assertEquals(4, record.drops().getFirst().getAmount());
    }

    @Test
    void extractionTransitionsCannotSkipDurableStages() {
        PopulationExtractionRecord record = PopulationExtractionRecord.prepared(
                UUID.randomUUID(), UUID.randomUUID(), "minecraft:overworld",
                0, 64, 0, "minecraft:stone",
                List.of(new ItemStack(Material.COBBLESTONE, 1)), 1_800_000_000_000L);
        assertThrows(IllegalStateException.class, () -> record.transition(
                PopulationExtractionRecord.Status.COMPLETE, 1_800_000_000_001L));
        var removed = record.transition(PopulationExtractionRecord.Status.BLOCK_REMOVED,
                1_800_000_000_001L);
        var review = removed.transition(PopulationExtractionRecord.Status.REVIEW_REQUIRED,
                1_800_000_000_002L);
        assertThrows(IllegalStateException.class, () -> review.transition(
                PopulationExtractionRecord.Status.BLOCK_REMOVED, 1_800_000_000_003L));
    }

    @Test
    void invalidWorldAndBlockDataAreRejected() {
        byte[] payload = org.bukkit.inventory.ItemStack.serializeItemsAsBytes(
                new ItemStack[]{new ItemStack(Material.STONE)});
        assertThrows(IllegalArgumentException.class, () -> new PopulationExtractionRecord(
                UUID.randomUUID(), UUID.randomUUID(), "../overworld", 0, 64, 0,
                "minecraft:stone", payload, PopulationExtractionRecord.Status.PREPARED, 1L));
        assertThrows(IllegalArgumentException.class, () -> new PopulationExtractionRecord(
                UUID.randomUUID(), UUID.randomUUID(), "minecraft:overworld", 0, 64, 0,
                "minecraft:stone;evil", payload, PopulationExtractionRecord.Status.PREPARED, 1L));
    }
}
