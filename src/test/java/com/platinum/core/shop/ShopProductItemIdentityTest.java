package com.platinum.core.shop;

import com.platinum.core.persistence.PersistentDataKeys;
import com.platinum.test.MockBukkitExtension;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockBukkitExtension.class)
class ShopProductItemIdentityTest {

    @Test
    void spawnerPurchaseAndSaleUseTheSameCanonicalItemIdentity() {
        var zombie = spawner("ZOMBIE");
        var skeleton = spawner("SKELETON");
        ItemStack purchased = ShopProductItemIdentity.create(zombie);

        assertEquals("ZOMBIE", purchased.getItemMeta().getPersistentDataContainer().get(
                PersistentDataKeys.key("spawner_type"), PersistentDataType.STRING));
        assertTrue(ShopProductItemIdentity.matches(purchased, zombie));
        assertFalse(ShopProductItemIdentity.matches(purchased, skeleton));
    }

    @Test
    void ordinaryProductsRetainTheirConfiguredStackIdentity() {
        var product = new ShopService.ShopProduct("oak_logs", "blocks", Material.OAK_LOG, 8,
                new BigDecimal("24.00"), new BigDecimal("6.00"), "Oak Logs x8", "",
                null, true, true, "");
        ItemStack canonical = ShopProductItemIdentity.create(product);

        assertTrue(ShopProductItemIdentity.matches(canonical, product));
        assertFalse(ShopProductItemIdentity.matches(new ItemStack(Material.BIRCH_LOG, 8), product));
    }

    private static ShopService.ShopProduct spawner(String entityType) {
        return new ShopService.ShopProduct("spawner_" + entityType.toLowerCase(), "spawners",
                Material.SPAWNER, 1, new BigDecimal("100.00"), new BigDecimal("25.00"),
                entityType + " Spawner", entityType, null, true, true, "");
    }
}
