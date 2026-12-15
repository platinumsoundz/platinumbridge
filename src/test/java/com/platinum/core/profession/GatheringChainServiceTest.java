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
    void mapsOverworldTreeSpeciesToTheirRegrowthItem() {
        assertEquals(Material.OAK_SAPLING, GatheringChainService.saplingForLog(Material.OAK_LOG));
        assertEquals(Material.SPRUCE_SAPLING, GatheringChainService.saplingForLog(Material.STRIPPED_SPRUCE_WOOD));
        assertEquals(Material.BIRCH_SAPLING, GatheringChainService.saplingForLog(Material.BIRCH_LOG));
        assertEquals(Material.JUNGLE_SAPLING, GatheringChainService.saplingForLog(Material.JUNGLE_WOOD));
        assertEquals(Material.ACACIA_SAPLING, GatheringChainService.saplingForLog(Material.ACACIA_LOG));
        assertEquals(Material.DARK_OAK_SAPLING, GatheringChainService.saplingForLog(Material.DARK_OAK_LOG));
        assertEquals(Material.CHERRY_SAPLING, GatheringChainService.saplingForLog(Material.CHERRY_LOG));
        assertEquals(Material.MANGROVE_PROPAGULE, GatheringChainService.saplingForLog(Material.MANGROVE_LOG));
    }

    @Test
    void doesNotInventSaplingsForNetherFungiOrMushrooms() {
        assertNull(GatheringChainService.saplingForLog(Material.CRIMSON_STEM));
        assertNull(GatheringChainService.saplingForLog(Material.WARPED_HYPHAE));
    }

    @Test
    void groupsDeepslateAndRegularOreVariantsTogether() {
        assertEquals(GatheringChainService.oreFamily(Material.DIAMOND_ORE),
                GatheringChainService.oreFamily(Material.DEEPSLATE_DIAMOND_ORE));
        assertEquals(GatheringChainService.oreFamily(Material.IRON_ORE),
                GatheringChainService.oreFamily(Material.DEEPSLATE_IRON_ORE));
    }
}
