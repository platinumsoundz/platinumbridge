package com.platinum.core.population;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.TileState;
import org.bukkit.entity.Mannequin;
import org.bukkit.inventory.ItemStack;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Conservative natural-resource extraction transaction. The natural-resource
 * classifier and protection predicate are supplied by trusted server code;
 * the service never drops items into the world or grants player rewards.
 */
public final class PopulationResourceExtractionService {
    public enum Result {
        EXTRACTED, NOT_ALLOWED, NO_DROPS, INVENTORY_FULL, REVIEW_REQUIRED, STORAGE_ERROR
    }

    private final PopulationNpcDirectory npcs;
    private final PopulationBehaviourDirectory behaviours;
    private final PopulationNpcInventoryDirectory inventories;
    private final PopulationExtractionJournal journal;
    private final MannequinPopulationEntityAdapter entities;

    public PopulationResourceExtractionService(PopulationNpcDirectory npcs,
                                               PopulationBehaviourDirectory behaviours,
                                               PopulationNpcInventoryDirectory inventories,
                                               PopulationExtractionJournal journal,
                                               MannequinPopulationEntityAdapter entities) {
        this.npcs = Objects.requireNonNull(npcs, "npcs");
        this.behaviours = Objects.requireNonNull(behaviours, "behaviours");
        this.inventories = Objects.requireNonNull(inventories, "inventories");
        this.journal = Objects.requireNonNull(journal, "journal");
        this.entities = Objects.requireNonNull(entities, "entities");
    }

    public Result extract(UUID npcId, Mannequin mannequin, Block block,
                          boolean naturalResource, boolean safeZone,
                          boolean protectedRegion, boolean cooldownReady,
                          long nowEpochMillis, Predicate<Location> regionAllows) {
        Objects.requireNonNull(npcId, "npcId");
        Objects.requireNonNull(mannequin, "mannequin");
        Objects.requireNonNull(block, "block");
        Objects.requireNonNull(regionAllows, "regionAllows");
        PopulationNpcIdentity identity = npcs.find(npcId).orElse(null);
        if (identity == null || !mannequin.isValid() || mannequin.isDead()
                || !entities.isPopulationNpc(mannequin)
                || entities.identityId(mannequin).filter(npcId::equals).isEmpty()
                || entities.role(mannequin).filter(identity.role()::equals).isEmpty()
                || !identity.factionId().equals(entities.factionId(mannequin).orElse(""))
                || mannequin.getWorld() != block.getWorld()
                || !block.getWorld().isChunkLoaded(block.getX() >> 4, block.getZ() >> 4)
                || mannequin.getLocation().distanceSquared(block.getLocation()) > 25.0D
                || block.getType().isAir() || block.getState() instanceof TileState
                || nowEpochMillis < 1L) return Result.NOT_ALLOWED;

        int worldTime = (int) Math.floorMod(block.getWorld().getTime(),
                (long) PopulationSchedule.TICKS_PER_DAY);
        PopulationSchedule schedule = behaviours.schedule(npcId).orElse(null);
        if (schedule == null || schedule.actionAt(worldTime) != PopulationSchedule.Action.GATHER) {
            return Result.NOT_ALLOWED;
        }
        Location location = block.getLocation();
        boolean regionAllowed;
        try {
            regionAllowed = regionAllows.test(location.clone());
        } catch (RuntimeException unavailable) {
            regionAllowed = false;
        }
        if (!regionAllowed) return Result.NOT_ALLOWED;

        List<ItemStack> drops = new ArrayList<>();
        try {
            for (ItemStack item : block.getDrops()) {
                if (item != null && !item.getType().isAir() && item.getAmount() > 0) {
                    drops.add(item.clone());
                }
            }
        } catch (RuntimeException dropFailure) {
            return Result.NOT_ALLOWED;
        }
        if (drops.isEmpty() || drops.size() > PopulationExtractionRecord.MAX_DROP_STACKS) {
            return Result.NO_DROPS;
        }
        if (!PopulationGatheringRules.mayGather(identity.role(), PopulationSchedule.Action.GATHER,
                block.getType(), naturalResource, protectedRegion, safeZone, false,
                inventories.canFitAll(npcId, drops), cooldownReady)) {
            return Result.NOT_ALLOWED;
        }

        UUID transactionId = UUID.randomUUID();
        String originalData = block.getBlockData().getAsString();
        PopulationExtractionRecord prepared;
        try {
            prepared = PopulationExtractionRecord.prepared(transactionId, npcId,
                    block.getWorld().getKey().toString(), block.getX(), block.getY(), block.getZ(),
                    originalData, drops, nowEpochMillis);
            journal.create(prepared);
        } catch (IOException | RuntimeException failure) {
            return Result.STORAGE_ERROR;
        }

        try {
            block.setType(Material.AIR, false);
            if (!block.getType().isAir()) {
                journal.transition(transactionId, PopulationExtractionRecord.Status.REVIEW_REQUIRED,
                        System.currentTimeMillis());
                return Result.REVIEW_REQUIRED;
            }
            journal.transition(transactionId, PopulationExtractionRecord.Status.BLOCK_REMOVED,
                    System.currentTimeMillis());
        } catch (IOException | RuntimeException failure) {
            markReview(transactionId);
            return Result.REVIEW_REQUIRED;
        }

        try {
            PopulationNpcInventoryDirectory.IdempotentDepositResult deposited =
                    inventories.depositOnce(npcId, transactionId, drops, System.currentTimeMillis());
            if (!deposited.committed()) {
                return restoreBlockAndAbort(block, prepared, transactionId);
            }
            journal.transition(transactionId, PopulationExtractionRecord.Status.INVENTORY_COMMITTED,
                    System.currentTimeMillis());
            journal.transition(transactionId, PopulationExtractionRecord.Status.COMPLETE,
                    System.currentTimeMillis());
            return Result.EXTRACTED;
        } catch (IOException | RuntimeException failure) {
            if (inventories.hasDepositReceipt(npcId, transactionId)) {
                try {
                    journal.transition(transactionId, PopulationExtractionRecord.Status.INVENTORY_COMMITTED,
                            System.currentTimeMillis());
                    journal.transition(transactionId, PopulationExtractionRecord.Status.COMPLETE,
                            System.currentTimeMillis());
                    return Result.EXTRACTED;
                } catch (IOException | RuntimeException journalFailure) {
                    markReview(transactionId);
                    return Result.REVIEW_REQUIRED;
                }
            }
            markReview(transactionId);
            return Result.REVIEW_REQUIRED;
        }
    }

    /** Reconciles transactions for a chunk before players can interact with newly loaded blocks. */
    public int reconcileChunk(org.bukkit.Chunk chunk, long nowEpochMillis) {
        Objects.requireNonNull(chunk, "chunk");
        int reconciled = 0;
        String worldKey = chunk.getWorld().getKey().toString();
        for (PopulationExtractionRecord record : journal.unresolvedForChunk(
                worldKey, chunk.getX(), chunk.getZ())) {
            Block block = chunk.getBlock(record.x() & 15, record.y(), record.z() & 15);
            try {
                switch (record.status()) {
                    case PREPARED -> {
                        if (block.getBlockData().getAsString().equals(record.originalBlockData())) {
                            journal.transition(record.transactionId(), PopulationExtractionRecord.Status.ABORTED,
                                    Math.max(nowEpochMillis, record.updatedAtMillis()));
                            reconciled++;
                        } else if (block.getType().isAir()) {
                            restoreDuringRecovery(block, record, nowEpochMillis);
                            reconciled++;
                        } else {
                            journal.transition(record.transactionId(), PopulationExtractionRecord.Status.REVIEW_REQUIRED,
                                    Math.max(nowEpochMillis, record.updatedAtMillis()));
                        }
                    }
                    case BLOCK_REMOVED -> {
                        if (inventories.hasDepositReceipt(record.npcId(), record.transactionId())) {
                            completeCommitted(record, nowEpochMillis);
                            reconciled++;
                        } else if (block.getType().isAir()) {
                            var deposit = inventories.depositOnce(record.npcId(), record.transactionId(),
                                    record.drops(), Math.max(nowEpochMillis, record.updatedAtMillis()));
                            if (deposit.committed()) {
                                completeCommitted(record, nowEpochMillis);
                                reconciled++;
                            } else {
                                restoreDuringRecovery(block, record, nowEpochMillis);
                                reconciled++;
                            }
                        } else if (block.getBlockData().getAsString().equals(record.originalBlockData())) {
                            journal.transition(record.transactionId(), PopulationExtractionRecord.Status.ABORTED,
                                    Math.max(nowEpochMillis, record.updatedAtMillis()));
                            reconciled++;
                        } else {
                            journal.transition(record.transactionId(),
                                    PopulationExtractionRecord.Status.REVIEW_REQUIRED,
                                    Math.max(nowEpochMillis, record.updatedAtMillis()));
                        }
                    }
                    case INVENTORY_COMMITTED -> {
                        if (inventories.hasDepositReceipt(record.npcId(), record.transactionId())) {
                            journal.transition(record.transactionId(), PopulationExtractionRecord.Status.COMPLETE,
                                    Math.max(nowEpochMillis, record.updatedAtMillis()));
                            reconciled++;
                        } else {
                            journal.transition(record.transactionId(),
                                    PopulationExtractionRecord.Status.REVIEW_REQUIRED,
                                    Math.max(nowEpochMillis, record.updatedAtMillis()));
                        }
                    }
                    case REVIEW_REQUIRED, COMPLETE, ABORTED -> { }
                }
            } catch (IOException | RuntimeException failure) {
                markReview(record.transactionId());
            }
        }
        return reconciled;
    }


    private void restoreDuringRecovery(Block block, PopulationExtractionRecord record,
                                       long nowEpochMillis) throws IOException {
        if (!block.getType().isAir()) {
            journal.transition(record.transactionId(), PopulationExtractionRecord.Status.REVIEW_REQUIRED,
                    Math.max(nowEpochMillis, record.updatedAtMillis()));
            return;
        }
        block.setBlockData(Bukkit.createBlockData(record.originalBlockData()), false);
        if (!block.getBlockData().getAsString().equals(record.originalBlockData())) {
            journal.transition(record.transactionId(), PopulationExtractionRecord.Status.REVIEW_REQUIRED,
                    Math.max(nowEpochMillis, record.updatedAtMillis()));
            return;
        }
        journal.transition(record.transactionId(), PopulationExtractionRecord.Status.ABORTED,
                Math.max(nowEpochMillis, record.updatedAtMillis()));
    }

    private Result restoreBlockAndAbort(Block block, PopulationExtractionRecord record, UUID transactionId) {
        try {
            if (!block.getType().isAir()) {
                markReview(transactionId);
                return Result.REVIEW_REQUIRED;
            }
            block.setBlockData(Bukkit.createBlockData(record.originalBlockData()), false);
            if (!block.getBlockData().getAsString().equals(record.originalBlockData())) {
                markReview(transactionId);
                return Result.REVIEW_REQUIRED;
            }
            journal.transition(transactionId, PopulationExtractionRecord.Status.ABORTED,
                    System.currentTimeMillis());
            return Result.INVENTORY_FULL;
        } catch (IOException | RuntimeException failure) {
            markReview(transactionId);
            return Result.REVIEW_REQUIRED;
        }
    }

    private void completeCommitted(PopulationExtractionRecord record, long nowEpochMillis) throws IOException {
        journal.transition(record.transactionId(), PopulationExtractionRecord.Status.INVENTORY_COMMITTED,
                Math.max(nowEpochMillis, record.updatedAtMillis()));
        journal.transition(record.transactionId(), PopulationExtractionRecord.Status.COMPLETE,
                Math.max(nowEpochMillis, record.updatedAtMillis()));
    }

    private void markReview(UUID transactionId) {
        PopulationExtractionRecord current = journal.find(transactionId).orElse(null);
        if (current == null || current.terminal()
                || current.status() == PopulationExtractionRecord.Status.REVIEW_REQUIRED) return;
        try {
            journal.transition(transactionId, PopulationExtractionRecord.Status.REVIEW_REQUIRED,
                    Math.max(System.currentTimeMillis(), current.updatedAtMillis()));
        } catch (IOException | RuntimeException ignored) {
            // The last durable state remains unresolved for startup reconciliation.
        }
    }

    public PopulationExtractionJournal journal() { return journal; }
}
