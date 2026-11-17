package com.platinum.core.death;

import org.bukkit.inventory.ItemStack;

import java.util.List;

/**
 * Side-effect-free simulation of adding tombstone items to a player's storage
 * slots. Armour, off-hand and other non-storage slots are intentionally excluded
 * by the caller supplying PlayerInventory#getStorageContents().
 */
final class TombstoneInventoryCapacity {
    private TombstoneInventoryCapacity() { }

    static boolean canFit(ItemStack[] storageContents, List<ItemStack> additions) {
        if (storageContents == null || additions == null) return false;
        ItemStack[] simulated = new ItemStack[storageContents.length];
        for (int i = 0; i < storageContents.length; i++) {
            ItemStack existing = storageContents[i];
            if (existing == null) continue;
            if (existing.getType().isAir()) continue;
            if (existing.getAmount() <= 0) return false;
            simulated[i] = existing.clone();
        }

        for (ItemStack incoming : additions) {
            if (incoming == null || incoming.getType().isAir() || incoming.getAmount() <= 0) {
                return false;
            }
            int remaining = incoming.getAmount();
            for (ItemStack existing : simulated) {
                if (existing == null || !existing.isSimilar(incoming)) continue;
                int capacity = Math.max(0, existing.getMaxStackSize() - existing.getAmount());
                int moved = Math.min(capacity, remaining);
                existing.setAmount(existing.getAmount() + moved);
                remaining -= moved;
                if (remaining == 0) break;
            }
            while (remaining > 0) {
                int empty = -1;
                for (int i = 0; i < simulated.length; i++) {
                    if (simulated[i] == null) {
                        empty = i;
                        break;
                    }
                }
                if (empty < 0) return false;
                ItemStack placed = incoming.clone();
                int moved = Math.min(placed.getMaxStackSize(), remaining);
                if (moved <= 0) return false;
                placed.setAmount(moved);
                simulated[empty] = placed;
                remaining -= moved;
            }
        }
        return true;
    }
}
