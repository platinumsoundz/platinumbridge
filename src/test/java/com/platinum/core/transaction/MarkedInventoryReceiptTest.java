package com.platinum.core.transaction;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

import static org.junit.jupiter.api.Assertions.*;

class MarkedInventoryReceiptTest {
    private NamespacedKey markerKey;

    @BeforeEach
    void setUp() {
        MockBukkit.mock();
        markerKey = new NamespacedKey(MockBukkit.createMockPlugin(), "delivery_receipt");
    }

    @AfterEach
    void tearDown() {
        if (MockBukkit.isMocked()) MockBukkit.unmock();
    }

    private ItemStack marked(Material material, int amount, String id) {
        ItemStack item = new ItemStack(material, amount);
        ItemMeta meta = item.getItemMeta();
        meta.getPersistentDataContainer().set(markerKey, PersistentDataType.STRING, id);
        item.setItemMeta(meta);
        return item;
    }

    @Test
    void acceptsOneCompleteMarkedStack() {
        Inventory inventory = Bukkit.createInventory(null, 9);
        inventory.setItem(0, marked(Material.DIAMOND, 3, "order-1"));

        assertEquals(MarkedInventoryReceipt.Status.COMPLETE, MarkedInventoryReceipt.inspect(
                inventory, markerKey, "order-1", new ItemStack(Material.DIAMOND, 3)));
    }

    @Test
    void rejectsPartialMarkedStack() {
        Inventory inventory = Bukkit.createInventory(null, 9);
        inventory.setItem(0, marked(Material.DIAMOND, 2, "order-2"));

        assertEquals(MarkedInventoryReceipt.Status.PARTIAL, MarkedInventoryReceipt.inspect(
                inventory, markerKey, "order-2", new ItemStack(Material.DIAMOND, 3)));
    }

    @Test
    void acceptsExpectedAmountSplitAcrossSeveralMarkedStacks() {
        Inventory inventory = Bukkit.createInventory(null, 9);
        inventory.setItem(0, marked(Material.DIAMOND, 64, "order-3"));
        inventory.setItem(1, marked(Material.DIAMOND, 16, "order-3"));

        assertEquals(MarkedInventoryReceipt.Status.COMPLETE, MarkedInventoryReceipt.inspect(
                inventory, markerKey, "order-3", new ItemStack(Material.DIAMOND, 80)));
    }

    @Test
    void rejectsWrongItemAndExcessDuplicateFragments() {
        Inventory wrongItem = Bukkit.createInventory(null, 9);
        wrongItem.setItem(0, marked(Material.EMERALD, 3, "order-4"));
        assertEquals(MarkedInventoryReceipt.Status.CONFLICT, MarkedInventoryReceipt.inspect(
                wrongItem, markerKey, "order-4", new ItemStack(Material.DIAMOND, 3)));

        Inventory duplicate = Bukkit.createInventory(null, 9);
        duplicate.setItem(0, marked(Material.DIAMOND, 3, "order-5"));
        duplicate.setItem(1, marked(Material.DIAMOND, 1, "order-5"));
        assertEquals(MarkedInventoryReceipt.Status.CONFLICT, MarkedInventoryReceipt.inspect(
                duplicate, markerKey, "order-5", new ItemStack(Material.DIAMOND, 3)));
    }

    @Test
    void reportsNoReceiptWhenNoMarkedItemsExist() {
        Inventory inventory = Bukkit.createInventory(null, 9);
        inventory.setItem(0, new ItemStack(Material.DIAMOND, 3));

        assertEquals(MarkedInventoryReceipt.Status.NONE, MarkedInventoryReceipt.inspect(
                inventory, markerKey, "order-7", new ItemStack(Material.DIAMOND, 3)));
    }

    @Test
    void removesOnlyFragmentsForTheRequestedReceipt() {
        Inventory inventory = Bukkit.createInventory(null, 9);
        inventory.setItem(0, marked(Material.DIAMOND, 2, "order-6"));
        inventory.setItem(1, marked(Material.EMERALD, 1, "other-order"));
        inventory.setItem(2, new ItemStack(Material.GOLD_INGOT, 4));

        MarkedInventoryReceipt.removeMarked(inventory, markerKey, "order-6");

        assertNull(inventory.getItem(0));
        assertEquals(Material.EMERALD, inventory.getItem(1).getType());
        assertEquals(Material.GOLD_INGOT, inventory.getItem(2).getType());
    }
}
