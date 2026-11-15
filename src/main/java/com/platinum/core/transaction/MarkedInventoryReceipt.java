package com.platinum.core.transaction;

import org.bukkit.NamespacedKey;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.Objects;

/**
 * Validates and cleans receipt-marked inventory deliveries.
 *
 * A marker is only proof of delivery when all marked fragments together
 * contain the complete expected stack. Partial Bukkit addItem results must
 * never be mistaken for a completed durable delivery.
 */
public final class MarkedInventoryReceipt {
    public enum Status { NONE, COMPLETE, PARTIAL, CONFLICT }

    private MarkedInventoryReceipt() { }

    public static boolean containsComplete(Inventory inventory, NamespacedKey markerKey,
                                           String receiptId, ItemStack expected) {
        return inspect(inventory, markerKey, receiptId, expected) == Status.COMPLETE;
    }

    public static Status inspect(Inventory inventory, NamespacedKey markerKey,
                                 String receiptId, ItemStack expected) {
        Objects.requireNonNull(inventory, "inventory");
        Objects.requireNonNull(markerKey, "markerKey");
        if (receiptId == null || receiptId.isBlank() || expected == null
                || expected.getType().isAir() || expected.getAmount() <= 0) return Status.CONFLICT;

        ItemStack expectedItem = expected.clone();
        ItemMeta expectedMeta = expectedItem.getItemMeta();
        if (expectedMeta != null) {
            expectedMeta.getPersistentDataContainer().remove(markerKey);
            expectedItem.setItemMeta(expectedMeta);
        }

        long markedAmount = 0L;
        boolean found = false;
        for (ItemStack current : inventory.getContents()) {
            if (current == null || !current.hasItemMeta()) continue;
            String marker = current.getItemMeta().getPersistentDataContainer()
                    .get(markerKey, PersistentDataType.STRING);
            if (!receiptId.equals(marker)) continue;
            found = true;

            ItemStack unmarked = current.clone();
            ItemMeta meta = unmarked.getItemMeta();
            meta.getPersistentDataContainer().remove(markerKey);
            unmarked.setItemMeta(meta);
            if (!unmarked.isSimilar(expectedItem)) return Status.CONFLICT;

            markedAmount += current.getAmount();
            if (markedAmount > expected.getAmount()) return Status.CONFLICT;
        }
        if (!found) return Status.NONE;
        return markedAmount == expected.getAmount() ? Status.COMPLETE : Status.PARTIAL;
    }

    /** Removes only fragments bearing this exact receipt marker. */
    public static void removeMarked(Inventory inventory, NamespacedKey markerKey, String receiptId) {
        Objects.requireNonNull(inventory, "inventory");
        Objects.requireNonNull(markerKey, "markerKey");
        if (receiptId == null || receiptId.isBlank()) return;
        ItemStack[] contents = inventory.getContents();
        for (int slot = 0; slot < contents.length; slot++) {
            ItemStack item = contents[slot];
            if (item == null || !item.hasItemMeta()) continue;
            String marker = item.getItemMeta().getPersistentDataContainer()
                    .get(markerKey, PersistentDataType.STRING);
            if (receiptId.equals(marker)) inventory.setItem(slot, null);
        }
    }
}
