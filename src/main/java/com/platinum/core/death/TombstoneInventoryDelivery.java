package com.platinum.core.death;

import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Narrow inventory-transfer boundary for tombstone claims.
 *
 * The durable pending payload is never handed directly to Bukkit: every
 * attempted insertion receives its own clone. Any leftover means the transfer
 * is uncertain and must remain locked for manual reconciliation.
 */
final class TombstoneInventoryDelivery {
    @FunctionalInterface
    interface InventoryAdder {
        Map<Integer, ItemStack> add(ItemStack... items);
    }

    private TombstoneInventoryDelivery() { }

    static boolean deliver(InventoryAdder adder, List<ItemStack> items) {
        Objects.requireNonNull(adder, "adder");
        Objects.requireNonNull(items, "items");
        if (items.isEmpty()) return true;

        ItemStack[] copies = items.stream()
                .map(item -> Objects.requireNonNull(item, "item").clone())
                .toArray(ItemStack[]::new);
        Map<Integer, ItemStack> leftovers = adder.add(copies);
        return leftovers != null && leftovers.isEmpty();
    }
}
