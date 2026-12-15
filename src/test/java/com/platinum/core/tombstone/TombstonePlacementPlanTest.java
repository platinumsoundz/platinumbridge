package com.platinum.core.tombstone;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class TombstonePlacementPlanTest {
    @Test
    void storesDistinctChestAndSignCoordinates() {
        UUID world = UUID.randomUUID();
        TombstonePlacementPlan plan = new TombstonePlacementPlan(world, "minecraft:overworld",
                12, 64, -8, 13, 64, -8);

        assertEquals(world, plan.worldId());
        assertEquals("minecraft:overworld", plan.worldKey());
        assertEquals(12, plan.chestX());
        assertEquals(13, plan.signX());
        assertThrows(IllegalArgumentException.class, () ->
                new TombstonePlacementPlan(world, "minecraft:overworld",
                        1, 64, 1, 1, 64, 1));
    }

    @Test
    void rejectsInvalidWorldKey() {
        assertThrows(IllegalArgumentException.class, () ->
                new TombstonePlacementPlan(UUID.randomUUID(), " ",
                        1, 64, 1, 2, 64, 1));
    }
}
