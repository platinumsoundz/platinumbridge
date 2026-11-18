package com.platinum.menu;

import org.bukkit.Material;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ShopProductListMenuRendererTest {
    private ShopProductListMenuRenderer.ProductEntry product() {
        return new ShopProductListMenuRenderer.ProductEntry(
                Material.DIAMOND, "Diamond", "Ores & Minerals", "10", "5", 1, true, false);
    }

    @Test
    void snapshotCopiesProductsAndSlots() {
        int[] slots = {10, 12};
        var products = new java.util.ArrayList<>(List.of(product()));
        var snapshot = new ShopProductListMenuRenderer.Snapshot(
                "Ores", false, 0, 1, 1, products, slots, 45, 53, 49, "Categories");
        slots[0] = 1;
        products.clear();
        assertArrayEquals(new int[]{10, 12}, snapshot.slots());
        assertEquals(1, snapshot.products().size());
    }

    @Test
    void validatesPagingAndProductDetails() {
        assertThrows(IllegalArgumentException.class, () -> new ShopProductListMenuRenderer.Snapshot(
                "Search", true, 2, 2, 0, List.of(), new int[]{10}, 45, 53, 49, "Back"));
        assertThrows(IllegalArgumentException.class, () -> new ShopProductListMenuRenderer.Snapshot(
                "Search", true, 0, 1, 0, List.of(product()), new int[0], 45, 53, 49, "Back"));
        assertThrows(IllegalArgumentException.class, () -> new ShopProductListMenuRenderer.ProductEntry(
                Material.AIR, " ", "Category", "1", "1", 1, true, true));
        assertThrows(IllegalArgumentException.class, () -> new ShopProductListMenuRenderer.ProductEntry(
                Material.AIR, "Name", "Category", "1", "1", 0, true, true));
    }
}
