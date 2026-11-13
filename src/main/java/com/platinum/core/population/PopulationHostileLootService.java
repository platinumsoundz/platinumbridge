package com.platinum.core.population;

import org.bukkit.inventory.ItemStack;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Receipt-backed transfer of hostile population death loot into the defeated
 * NPC's durable inventory. World drops are suppressed only after the durable
 * inventory receipt confirms the complete transfer.
 */
public final class PopulationHostileLootService {
    public enum Status { STORED, EMPTY, INVENTORY_FULL, STORAGE_ERROR }

    public record Result(Status status, UUID transactionId, int storedItems) {
        public Result {
            Objects.requireNonNull(status, "status");
            if (storedItems < 0) throw new IllegalArgumentException("Stored item count cannot be negative.");
        }

        public boolean suppressWorldDrops() {
            return status == Status.STORED || status == Status.EMPTY;
        }
    }

    private final PopulationNpcInventoryDirectory inventories;

    public PopulationHostileLootService(PopulationNpcInventoryDirectory inventories) {
        this.inventories = Objects.requireNonNull(inventories, "inventories");
    }

    public Result capture(UUID npcId, long defeatTimestamp, List<ItemStack> drops) {
        Objects.requireNonNull(npcId, "npcId");
        Objects.requireNonNull(drops, "drops");
        if (defeatTimestamp < 1L || drops.size() > 64) {
            return new Result(Status.STORAGE_ERROR, null, 0);
        }
        List<ItemStack> safe = new ArrayList<>();
        int total = 0;
        for (ItemStack item : drops) {
            if (item == null || item.getType().isAir() || item.getAmount() <= 0) continue;
            if (item.getAmount() > item.getMaxStackSize()) {
                return new Result(Status.STORAGE_ERROR, null, 0);
            }
            total = Math.addExact(total, item.getAmount());
            if (total > 4_096) return new Result(Status.STORAGE_ERROR, null, 0);
            safe.add(item.clone());
        }
        if (safe.isEmpty()) return new Result(Status.EMPTY, null, 0);

        UUID receipt = UUID.nameUUIDFromBytes(("platinum-hostile-loot:"
                + npcId + ":" + defeatTimestamp).getBytes(StandardCharsets.UTF_8));
        try {
            PopulationNpcInventoryDirectory.IdempotentDepositResult stored =
                    inventories.depositOnce(npcId, receipt, safe, defeatTimestamp);
            if (!stored.committed()) return new Result(Status.INVENTORY_FULL, receipt, 0);
            return new Result(Status.STORED, receipt, total);
        } catch (IOException | RuntimeException failure) {
            return new Result(Status.STORAGE_ERROR, receipt, 0);
        }
    }
}
