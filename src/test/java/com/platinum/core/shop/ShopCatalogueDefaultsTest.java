package com.platinum.core.shop;

import org.bukkit.Material;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import com.platinum.test.MockBukkitExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

@ExtendWith(MockBukkitExtension.class)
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
    @Test
    void metadataVariantsDoNotSuppressGeneratedPlainVanillaProducts() {
        var potionVariant = new ShopService.ShopProduct("swiftness_potion", "magic",
                Material.POTION, 1, new BigDecimal("100.00"), new BigDecimal("20.00"),
                "Potion of Swiftness", "", new org.bukkit.inventory.ItemStack(Material.POTION),
                true, true, "");
        var plainPotion = new ShopService.ShopProduct("plain_potion", "magic",
                Material.POTION, 1, new BigDecimal("10.00"), new BigDecimal("2.00"),
                "Potion", "", null, true, true, "");

        assertFalse(ShopCatalogueDefaults.genericProductMaterials(List.of(potionVariant))
                .contains(Material.POTION));
        assertTrue(ShopCatalogueDefaults.genericProductMaterials(List.of(potionVariant, plainPotion))
                .contains(Material.POTION));
    }

    @Test
    void typedSpawnerDoesNotCountAsAGenericVanillaProduct() {
        var zombieSpawner = new ShopService.ShopProduct("zombie_spawner", "spawners",
                Material.SPAWNER, 1, new BigDecimal("100.00"), new BigDecimal("25.00"),
                "Zombie Spawner", "ZOMBIE", null, true, true, "");

        assertFalse(ShopCatalogueDefaults.genericProductMaterials(List.of(zombieSpawner))
                .contains(Material.SPAWNER));
    }

}
