package com.platinum.core.profession;

import org.bukkit.Material;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GatheringChainServiceTest {
    @Test
    void recognisesAxesAndPickaxesSeparately() {
        assertTrue(GatheringChainService.isAxe(Material.NETHERITE_AXE));
        assertFalse(GatheringChainService.isAxe(Material.NETHERITE_PICKAXE));
        assertTrue(GatheringChainService.isPickaxe(Material.DIAMOND_PICKAXE));
        assertFalse(GatheringChainService.isPickaxe(Material.DIAMOND_AXE));
    }

    @Test
    void groupsStrippedAndUnstrippedLogsByWoodFamily() {
        assertEquals(GatheringChainService.logFamily(Material.OAK_LOG),
                GatheringChainService.logFamily(Material.STRIPPED_OAK_WOOD));
        assertEquals(GatheringChainService.logFamily(Material.CRIMSON_STEM),
                GatheringChainService.logFamily(Material.STRIPPED_CRIMSON_HYPHAE));
    }

    @Test
    void groupsDeepslateAndRegularOreVariantsTogether() {
        assertEquals(GatheringChainService.oreFamily(Material.DIAMOND_ORE),
                GatheringChainService.oreFamily(Material.DEEPSLATE_DIAMOND_ORE));
        assertEquals(GatheringChainService.oreFamily(Material.IRON_ORE),
                GatheringChainService.oreFamily(Material.DEEPSLATE_IRON_ORE));
    }
}
