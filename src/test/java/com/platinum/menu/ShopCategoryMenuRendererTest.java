package com.platinum.menu;

import org.bukkit.Material;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ShopCategoryMenuRendererTest {
    @Test
    void categoryLabelsAndIconsAreStable() {
        assertEquals("Blocks & Building", ShopCategoryMenuRenderer.categoryName("blocks"));
        assertEquals("Mob Spawners", ShopCategoryMenuRenderer.categoryName("spawners"));
        assertEquals(Material.GRASS_BLOCK, ShopCategoryMenuRenderer.categoryIcon("blocks"));
        assertEquals(Material.BARREL, ShopCategoryMenuRenderer.categoryIcon("custom"));
    }

    @Test
    void knownCategoriesSortBeforeCustomCategories() {
        assertTrue(ShopCategoryMenuRenderer.categoryOrder("blocks")
                < ShopCategoryMenuRenderer.categoryOrder("custom"));
        assertEquals(10, ShopCategoryMenuRenderer.categoryOrder("custom"));
    }

    @Test
    void snapshotCopiesSlotsAndCategories() {
        int[] slots = {10, 12};
        var categories = new java.util.ArrayList<>(List.of(
                new ShopCategoryMenuRenderer.CategoryEntry("blocks", 4)));
        var snapshot = new ShopCategoryMenuRenderer.Snapshot(categories, slots, 45);
        slots[0] = 1;
        categories.clear();
        assertArrayEquals(new int[]{10, 12}, snapshot.slots());
        assertEquals(1, snapshot.categories().size());
    }

    @Test
    void rejectsInvalidCategoryData() {
        assertThrows(IllegalArgumentException.class,
                () -> new ShopCategoryMenuRenderer.CategoryEntry(" ", 0));
        assertThrows(IllegalArgumentException.class,
                () -> new ShopCategoryMenuRenderer.CategoryEntry("blocks", -1));
        assertThrows(IllegalArgumentException.class,
                () -> new ShopCategoryMenuRenderer.Snapshot(List.of(), new int[0], 45));
        assertThrows(IllegalArgumentException.class,
                () -> new ShopCategoryMenuRenderer.Snapshot(
                        List.of(new ShopCategoryMenuRenderer.CategoryEntry("blocks", 1),
                                new ShopCategoryMenuRenderer.CategoryEntry("food", 2)),
                        new int[]{10}, 45));
    }
}
