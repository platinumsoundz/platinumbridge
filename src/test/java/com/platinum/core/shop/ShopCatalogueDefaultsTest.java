package com.platinum.core.shop;

import org.bukkit.Material;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ShopCatalogueDefaultsTest {

    @Test
    void separatesToolsWeaponsAndArmourIntoDistinctCategories() {
        assertEquals("tools", ShopCatalogueDefaults.category(Material.DIAMOND_PICKAXE));
        assertEquals("tools", ShopCatalogueDefaults.category(Material.IRON_AXE));
        assertEquals("weapons", ShopCatalogueDefaults.category(Material.DIAMOND_SWORD));
        assertEquals("weapons", ShopCatalogueDefaults.category(Material.BOW));
        assertEquals("armor", ShopCatalogueDefaults.category(Material.DIAMOND_CHESTPLATE));
        assertEquals("armor", ShopCatalogueDefaults.category(Material.IRON_BOOTS));
        assertEquals("armor", ShopCatalogueDefaults.category(Material.ELYTRA));
    }
}
