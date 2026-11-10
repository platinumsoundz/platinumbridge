package com.platinum.core.spawn;

import org.bukkit.Material;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SpawnVillageSafetyRulesTest {
    @Test
    void rejectsDangerousArrivalMaterials() {
        for (Material material : new Material[]{
                Material.FIRE, Material.SOUL_FIRE, Material.MAGMA_BLOCK,
                Material.CAMPFIRE, Material.SOUL_CAMPFIRE, Material.CACTUS,
                Material.SWEET_BERRY_BUSH, Material.WITHER_ROSE, Material.POINTED_DRIPSTONE, Material.POWDER_SNOW
        }) {
            assertTrue(SpawnVillageSafetyRules.isHazardous(material), material.name());
        }
        assertTrue(SpawnVillageSafetyRules.isHazardous(null));
    }

    @Test
    void allowsOrdinaryArrivalMaterials() {
        for (Material material : new Material[]{
                Material.AIR, Material.STONE, Material.GRASS_BLOCK, Material.OAK_PLANKS,
                Material.GLASS, Material.SNOW
        }) {
            assertFalse(SpawnVillageSafetyRules.isHazardous(material), material.name());
        }
    }
}
