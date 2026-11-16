package com.platinum.core.forge;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

import com.platinum.Platinum;
import com.platinum.core.economy.EconomyResult;
import com.platinum.core.profile.PlayerProfile;
import com.platinum.core.profile.SkillProgressionService;
import com.platinum.core.transaction.TransactionId;
import com.platinum.core.recovery.RecoveryReceiptPolicy;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Main-thread Forge transaction coordinator.
 *
 * The initial version deliberately upgrades only the item in the player's main
 * hand. It snapshots storage, preflights all costs, withdraws through the native
 * economy gateway, then commits inventory/item metadata. Failed commits restore
 * the inventory and attempt an idempotent economy refund.
 */
public final class ForgeTransactionService {

    private final Platinum plugin;
    private final NamespacedKey pathKey;
    private final NamespacedKey tierKey;
    private final ForgeEquipmentIdentityService equipmentIdentities;
    private final ForgeCompensationJournal compensationJournal;

    public ForgeTransactionService(Platinum plugin) {
        this(plugin, plugin.storageScope());
    }

    public ForgeTransactionService(Platinum plugin,
                                   com.platinum.core.setup.TestModeStorageScope storageScope) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        this.pathKey = com.platinum.core.persistence.PersistentDataKeys.key("forge_path");
        this.tierKey = com.platinum.core.persistence.PersistentDataKeys.key("forge_tier");
        this.equipmentIdentities = new ForgeEquipmentIdentityService(plugin.getItemModule().identities());
        java.nio.file.Path journalPath = com.platinum.core.setup.TestModeStoragePaths.resolve(
                plugin.getDataFolder().toPath(), storageScope, "forge/operations.yml");
        this.compensationJournal = new ForgeCompensationJournal(
                journalPath, plugin.getLogger());
        if (compensationJournal.available() && compensationJournal.hasUnresolved()) {
            for (ForgeCompensationJournal.Entry entry : compensationJournal.unresolved()) {
                plugin.getLogger().severe("[Forge] Unresolved paid operation " + entry.transactionId()
                        + " (" + entry.status() + ") for player " + entry.playerId()
                        + ", upgrade " + entry.upgradeId() + ", amount " + entry.amount()
                        + ". Paid Forge upgrades are blocked pending manual reconciliation.");
            }
        }
    }

    public boolean recoveryAvailable() {
        return compensationJournal.available();
    }

    /** Explicit staff escalation only; this never retries, refunds or changes inventory. */
    public boolean markManualReview(TransactionId transactionId, String reason) {
        requirePrimaryThread();
        if (!compensationJournal.available() || transactionId == null
                || !"forge".equals(transactionId.namespace())
                || reason == null || reason.isBlank() || reason.trim().length() > 256) return false;
        return compensationJournal.markManualReview(transactionId, System.currentTimeMillis(), reason.trim());
    }

    public java.util.List<ForgeCompensationJournal.Entry> recoveryEntries() {
        return compensationJournal.unresolved();
    }

    /**
     * Reconciles a manual-review record only when both the original debit and
     * its deterministic refund have durable receipts. This never issues a refund.
     */
    public boolean confirmRefundReceipt(TransactionId transactionId, String reason) {
        requirePrimaryThread();
        if (!compensationJournal.available() || transactionId == null
                || !"forge".equals(transactionId.namespace())
                || reason == null || reason.isBlank() || reason.trim().length() > 256) return false;
        ForgeCompensationJournal.Entry entry = recoveryEntries().stream()
                .filter(candidate -> candidate.transactionId().equals(transactionId))
                .findFirst().orElse(null);
        if (entry == null || entry.status() != ForgeCompensationJournal.Status.MANUAL_REVIEW) return false;
        var economy = plugin.getEconomyModule().service();
        boolean lookupSupported = economy.supportsDurableTransferReceipts();
        boolean lookupCompleted = false;
        boolean debitReceiptFound = false;
        boolean refundReceiptFound = false;
        if (lookupSupported) {
            try {
                debitReceiptFound = economy.hasProcessedTransaction(entry.transactionId());
                refundReceiptFound = economy.hasProcessedTransaction(entry.refundTransactionId());
                lookupCompleted = true;
            } catch (RuntimeException lookupFailure) {
                plugin.getLogger().warning("[Forge] Could not confirm exact refund receipts for "
                        + transactionId + ": " + lookupFailure.getMessage());
            }
        }
        if (!RecoveryReceiptPolicy.canConfirmForgeRefund(lookupSupported, lookupCompleted,
                debitReceiptFound, refundReceiptFound)) return false;
        return compensationJournal.markRefundedAfterReceiptEvidence(
                transactionId, System.currentTimeMillis(), reason.trim());
    }

    public record RecoveryEvidence(ForgeCompensationJournal.Entry entry,
                                   boolean receiptLookupSupported,
                                   boolean receiptLookupCompleted,
                                   boolean debitReceiptFound,
                                   boolean refundReceiptFound) { }

    /** Read-only exact economy receipt evidence for staff; never retries or refunds. */
    public java.util.List<RecoveryEvidence> recoveryEvidence() {
        requirePrimaryThread();
        var economy = plugin.getEconomyModule().service();
        boolean supported = economy.supportsDurableTransferReceipts();
        java.util.List<RecoveryEvidence> result = new java.util.ArrayList<>();
        for (ForgeCompensationJournal.Entry entry : recoveryEntries()) {
            boolean debit = false;
            boolean refund = false;
            boolean completed = false;
            if (supported) {
                try {
                    debit = economy.hasProcessedTransaction(entry.transactionId());
                    refund = economy.hasProcessedTransaction(entry.refundTransactionId());
                    completed = true;
                } catch (RuntimeException lookupFailure) {
                    plugin.getLogger().warning("[Forge] Could not inspect economy receipts for "
                            + entry.transactionId() + ": " + lookupFailure.getMessage());
                }
            }
            result.add(new RecoveryEvidence(entry, supported, completed, debit, refund));
        }
        return java.util.List.copyOf(result);
    }

    static TransactionId refundTransactionId(TransactionId original) {
        Objects.requireNonNull(original, "original");
        return TransactionId.deterministic("forge-refund", original.toString());
    }

    public Result upgrade(Player player, ForgeUpgradeDefinition definition) {
        requirePrimaryThread();
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(definition, "definition");

        if (!plugin.getForgeModule().enabled() || !definition.enabled()) {
            return Result.failure(Status.DISABLED, "This Forge upgrade is not currently available.");
        }
        if (!compensationJournal.available()) {
            return Result.failure(Status.RECOVERY_UNAVAILABLE,
                    "Forge recovery storage is unavailable; paid upgrades are disabled.");
        }
        if (compensationJournal.hasUnresolved()) {
            return Result.failure(Status.RECOVERY_REQUIRED,
                    "A previous Forge operation needs staff reconciliation before further upgrades.");
        }

        PlayerInventory inventory = player.getInventory();
        ItemStack held = inventory.getItemInMainHand();
        if (held.getType().isAir() || held.getAmount() != 1) {
            return Result.failure(Status.INVALID_ITEM, "Hold one eligible item in your main hand.");
        }

        int currentTier = currentTier(held, definition.pathId());
        if (currentTier != definition.fromTier()) {
            return Result.failure(Status.WRONG_TIER, "This item is not at the required upgrade tier.");
        }
        if (!matchesBaseItem(held, definition.pathId())) {
            return Result.failure(Status.INVALID_ITEM, "The held item does not belong to this upgrade path.");
        }

        PlayerProfile profile = plugin.getPlayerProfileModule().profiles()
                .get(player.getUniqueId()).orElse(null);
        if (profile == null) {
            return Result.failure(Status.PROFILE_UNAVAILABLE, "Your Platinum profile is not loaded.");
        }
        if (!definition.requiredSkill().isBlank()) {
            SkillProgressionService skills = plugin.getSkillProgressionModule().service();
            if (!skills.contains(definition.requiredSkill())
                    || skills.snapshot(profile, definition.requiredSkill()).level()
                    < definition.requiredSkillLevel()) {
                return Result.failure(Status.SKILL_REQUIREMENT,
                        "You do not meet the " + definition.requiredSkill() + " skill requirement.");
            }
        }

        if (profile.experience() < definition.experienceCost()) {
            return Result.failure(Status.INSUFFICIENT_EXPERIENCE,
                    "You need " + definition.experienceCost() + " Platinum XP for this upgrade.");
        }

        long profileExperienceBefore = profile.experience();
        ItemStack[] before = cloneContents(inventory.getStorageContents());
        if (!hasIngredients(before, inventory.getHeldItemSlot(), definition.ingredients())) {
            return Result.failure(Status.MISSING_INGREDIENTS, "You do not have all required materials.");
        }

        TransactionId transactionKey = TransactionId.random("forge");
        TransactionId refundKey = refundTransactionId(transactionKey);
        String transactionId = transactionKey.toString();
        boolean paid = definition.currencyCost().signum() > 0;
        if (paid && !compensationJournal.begin(transactionKey, refundKey, player.getUniqueId(),
                definition.id(), definition.currencyCost(), System.currentTimeMillis())) {
            return Result.failure(Status.RECOVERY_UNAVAILABLE,
                    "Forge could not save a durable transaction intent; no currency was taken.");
        }
        if (paid) {
            EconomyResult debit = plugin.getEconomyModule().service().withdraw(
                    player.getUniqueId(), definition.currencyCost(), transactionKey,
                    "Platinum Forge upgrade " + definition.id());
            if (!debit.successful()) {
                if (!compensationJournal.markAborted(transactionKey, System.currentTimeMillis(),
                        "debit-not-committed")) {
                    plugin.getLogger().severe("[Forge] Could not close failed prepared operation " + transactionId);
                }
                return Result.failure(Status.PAYMENT_FAILED, debit.message());
            }
        }

        try {
            if (paid && (!compensationJournal.markDebited(transactionKey, System.currentTimeMillis())
                    || !compensationJournal.markCommitting(transactionKey, System.currentTimeMillis()))) {
                throw new IllegalStateException("Forge operation journal could not advance after debit.");
            }
            removeIngredients(inventory, inventory.getHeldItemSlot(), definition.ingredients());
            if (definition.experienceCost() > 0L) {
                plugin.getProgressionService().setExperience(profile,
                        profileExperienceBefore - definition.experienceCost());
            }
            applyUpgrade(held, definition);
            if (definition.experienceCost() > 0L) {
                plugin.getPlayerProfileModule().profiles().save(player.getUniqueId());
            }
            inventory.setItemInMainHand(held);
            player.updateInventory();

            boolean audited = plugin.getAuditModule().audit().record(
                    player.getName(), player.getUniqueId(), "forge.upgrade",
                    definition.id(), "SUCCESS",
                    "path=" + definition.pathId() + ", tier=" + definition.fromTier()
                            + "->" + definition.toTier() + ", cost=" + definition.currencyCost()
                            + ", transaction=" + transactionId);
            if (!audited) {
                throw new IllegalStateException("Audit queue rejected the Forge transaction record.");
            }
            if (paid && !compensationJournal.markCommitted(transactionKey, System.currentTimeMillis())) {
                throw new IllegalStateException("Forge operation could not be marked committed in its durable journal.");
            }
            return Result.success(definition);
        } catch (java.io.IOException | RuntimeException failure) {
            inventory.setStorageContents(cloneContents(before));
            boolean profileRollbackPersisted = true;
            if (definition.experienceCost() > 0L) {
                try {
                    plugin.getProgressionService().setExperience(profile, profileExperienceBefore);
                    plugin.getPlayerProfileModule().profiles().save(player.getUniqueId());
                } catch (java.io.IOException | RuntimeException restoreFailure) {
                    profileRollbackPersisted = false;
                    plugin.getLogger().severe("[Forge] Could not persist XP rollback for "
                            + player.getUniqueId() + ": " + restoreFailure.getMessage());
                }
            }
            player.updateInventory();
            boolean refundSuccessful = !paid;
            String refundStatus = "NOT_REQUIRED";
            if (paid) {
                if (!profileRollbackPersisted) {
                    refundStatus = "MANUAL_REVIEW";
                    if (!compensationJournal.markManualReview(transactionKey, System.currentTimeMillis(),
                            "profile-rollback-not-persisted")) {
                        plugin.getLogger().severe("[Forge] Could not persist manual-review state for " + transactionId);
                    }
                } else {
                    if (!compensationJournal.markCompensationPending(transactionKey,
                            System.currentTimeMillis(), failure.getClass().getSimpleName())) {
                        plugin.getLogger().severe("[Forge] Could not persist pending compensation for " + transactionId);
                    }
                    refundStatus = "PENDING_REVIEW";
                    plugin.getLogger().severe("[Forge] Paid Forge operation " + transactionId
                            + " was rolled back in-session; currency compensation is queued for staff review. "
                            + "No automatic refund was issued because Bukkit inventory persistence across a crash "
                            + "cannot be proven here.");
                }
            }
            try {
                boolean rollbackAudited = plugin.getAuditModule().audit().record(
                        "SYSTEM", null, "forge.upgrade", definition.id(), "ROLLED_BACK",
                        "transaction=" + transactionId + ", refund=" + refundStatus
                                + ", error=" + failure.getClass().getSimpleName());
                if (!rollbackAudited) {
                    plugin.getLogger().severe("[Forge] Audit queue rejected rollback record for " + transactionId);
                }
            } catch (RuntimeException auditFailure) {
                plugin.getLogger().severe("[Forge] Could not record rollback audit for "
                        + transactionId + ": " + auditFailure.getMessage());
            }
            plugin.getLogger().severe("[Forge] Upgrade " + definition.id() + " rolled back: "
                    + failure.getMessage());
            return Result.failure(Status.ROLLED_BACK,
                    refundSuccessful
                            ? "The upgrade failed safely; your materials and currency were restored."
                            : "The upgrade failed. Staff must verify the currency refund.");
        }
    }

    private int currentTier(ItemStack item, String pathId) {
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return -1;
        String storedPath = meta.getPersistentDataContainer().get(pathKey, PersistentDataType.STRING);
        if (storedPath == null) {
            return matchesBaseItem(item, pathId) ? 0 : -1;
        }
        if (!storedPath.equals(pathId)) return -1;
        Integer tier = meta.getPersistentDataContainer().get(tierKey, PersistentDataType.INTEGER);
        return tier == null ? -1 : tier;
    }

    private boolean matchesBaseItem(ItemStack item, String pathId) {
        return equipmentIdentities.matchesPath(item, pathId);
    }

    private void applyUpgrade(ItemStack item, ForgeUpgradeDefinition definition) {
        equipmentIdentities.tag(item, definition.pathId());
        ItemMeta meta = item.getItemMeta();
        if (meta == null) throw new IllegalStateException("Item metadata is unavailable.");
        meta.getPersistentDataContainer().set(pathKey, PersistentDataType.STRING, definition.pathId());
        meta.getPersistentDataContainer().set(tierKey, PersistentDataType.INTEGER, definition.toTier());
        LegacyComponentSerializer legacy = LegacyComponentSerializer.legacySection();
        meta.customName(legacy.deserialize("§6" + definition.displayName()));
        List<Component> lore = meta.lore() == null
                ? new ArrayList<>() : new ArrayList<>(meta.lore());
        lore.removeIf(line -> {
            String serialized = legacy.serialize(line);
            return serialized.startsWith("§8Forge Tier:") || serialized.startsWith("§7Rarity:");
        });
        lore.add(legacy.deserialize("§8Forge Tier: " + definition.toTier()));
        lore.add(legacy.deserialize("§7Rarity: §f" + titleCase(definition.rarity().name())));
        meta.lore(lore);
        if (!item.setItemMeta(meta)) {
            throw new IllegalStateException("The upgraded item metadata could not be applied.");
        }
    }

    private boolean hasIngredients(ItemStack[] contents, int heldSlot, Map<String, Integer> costs) {
        for (Map.Entry<String, Integer> cost : costs.entrySet()) {
            Material material = Material.matchMaterial(cost.getKey());
            if (material == null) return false;
            int found = 0;
            for (int slot = 0; slot < contents.length; slot++) {
                if (slot == heldSlot) continue;
                ItemStack stack = contents[slot];
                if (stack != null && stack.getType() == material && !stack.hasItemMeta()) {
                    found += stack.getAmount();
                    if (found >= cost.getValue()) break;
                }
            }
            if (found < cost.getValue()) return false;
        }
        return true;
    }

    private void removeIngredients(PlayerInventory inventory, int heldSlot, Map<String, Integer> costs) {
        for (Map.Entry<String, Integer> cost : costs.entrySet()) {
            Material material = Material.matchMaterial(cost.getKey());
            int remaining = cost.getValue();
            for (int slot = 0; slot < inventory.getStorageContents().length && remaining > 0; slot++) {
                if (slot == heldSlot) continue;
                ItemStack stack = inventory.getItem(slot);
                if (stack == null || stack.getType() != material || stack.hasItemMeta()) continue;
                int removed = Math.min(remaining, stack.getAmount());
                stack.setAmount(stack.getAmount() - removed);
                if (stack.getAmount() <= 0) inventory.setItem(slot, null);
                remaining -= removed;
            }
            if (remaining != 0) throw new IllegalStateException("Ingredient inventory changed during Forge commit.");
        }
    }

    private static ItemStack[] cloneContents(ItemStack[] contents) {
        return Arrays.stream(contents).map(item -> item == null ? null : item.clone()).toArray(ItemStack[]::new);
    }

    private static String titleCase(String value) {
        String lower = value.toLowerCase(Locale.ROOT);
        return Character.toUpperCase(lower.charAt(0)) + lower.substring(1);
    }

    private static void requirePrimaryThread() {
        if (!Bukkit.isPrimaryThread()) {
            throw new IllegalStateException("Forge transactions must run on the server thread.");
        }
    }

    public enum Status {
        SUCCESS, DISABLED, INVALID_ITEM, WRONG_TIER, PROFILE_UNAVAILABLE,
        SKILL_REQUIREMENT, INSUFFICIENT_EXPERIENCE, MISSING_INGREDIENTS, PAYMENT_FAILED,
        RECOVERY_UNAVAILABLE, RECOVERY_REQUIRED, ROLLED_BACK
    }

    public record Result(Status status, String message, String upgradeId) {
        static Result failure(Status status, String message) {
            return new Result(status, message, null);
        }
        static Result success(ForgeUpgradeDefinition definition) {
            return new Result(Status.SUCCESS, "Upgrade complete: " + definition.displayName(),
                    definition.id());
        }
        public boolean successful() { return status == Status.SUCCESS; }
    }
}
