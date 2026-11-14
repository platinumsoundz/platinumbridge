package com.platinum.core.adventure;

import com.platinum.core.content.ContentInstance;
import com.platinum.core.economy.EconomyResult;
import com.platinum.core.economy.EconomyService;
import com.platinum.core.profile.PlayerProfile;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Set;
import java.util.HashSet;
import java.util.UUID;

/**
 * In-game currency marketplace with a durable purchase journal. Profile and
 * economy persistence are separate stores, so uncertain outcomes are retained
 * for reconciliation rather than blindly refunded or charged again.
 */
public final class CompanionMarketplaceService {
    @FunctionalInterface
    public interface ProfileSaver { void save(PlayerProfile profile); }

    @FunctionalInterface
    public interface AuditRecorder {
        void record(UUID ownerId, String action, String target, String result, String details);
    }

    public enum Result {
        PURCHASED, MARKETPLACE_DISABLED, ALREADY_OWNED, OWNERSHIP_LIMIT,
        INSUFFICIENT_FUNDS, ECONOMY_UNAVAILABLE, REVIEW_REQUIRED, STORAGE_ERROR
    }

    private final CompanionPurchaseJournal journal;
    private final ProfileSaver saver;
    private final AuditRecorder audit;
    private final Set<UUID> purchasesThisRuntime = new HashSet<>();

    public CompanionMarketplaceService(CompanionPurchaseJournal journal, ProfileSaver saver) {
        this(journal, saver, (ownerId, action, target, result, details) -> { });
    }

    public CompanionMarketplaceService(CompanionPurchaseJournal journal, ProfileSaver saver,
                                       AuditRecorder audit) {
        this.journal = Objects.requireNonNull(journal, "journal");
        this.saver = Objects.requireNonNull(saver, "saver");
        this.audit = Objects.requireNonNull(audit, "audit");
    }

    private void recordAudit(UUID ownerId, String action, String target, String result, String details) {
        try { audit.record(ownerId, action, target, result, details); }
        catch (RuntimeException ignored) { }
    }

    public Result purchase(PlayerProfile owner, CompanionCatalogueEntry entry, EconomyService economy) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(entry, "entry");
        Objects.requireNonNull(economy, "economy");
        if (!entry.marketplaceEnabled() || !entry.acquisitionSources().contains(CompanionAcquisitionSource.MARKETPLACE)) {
            return Result.MARKETPLACE_DISABLED;
        }
        if (CompanionRoster.findByCatalogueId(owner, entry.catalogueId()).isPresent()) return Result.ALREADY_OWNED;
        boolean pendingPurchase = journal.unresolved().stream().anyMatch(record ->
                record.ownerId().equals(owner.playerId()) && record.catalogueId().equals(entry.catalogueId()));
        if (pendingPurchase) return Result.REVIEW_REQUIRED;
        long owned = owner.contentInstances().values().stream().filter(CompanionRoster::isCompanion).count();
        if (owned >= CompanionRosterRules.MAX_OWNED) return Result.OWNERSHIP_LIMIT;
        String provider = economy.activeProviderId();
        if (provider == null) return Result.ECONOMY_UNAVAILABLE;

        UUID purchaseId = UUID.randomUUID();
        String debitId = "companionbuy:" + purchaseId;
        String refundId = "companionrefund:" + purchaseId;
        long now = System.currentTimeMillis();
        CompanionPurchaseRecord record = new CompanionPurchaseRecord(purchaseId, owner.playerId(),
                entry.catalogueId(), entry.marketplacePrice(), provider, debitId, refundId,
                CompanionPurchaseRecord.Status.PREPARED, now);
        try {
            journal.create(record);
            purchasesThisRuntime.add(purchaseId);
        } catch (Exception failure) {
            return Result.STORAGE_ERROR;
        }

        EconomyResult debit = economy.withdraw(owner.playerId(), BigDecimal.valueOf(entry.marketplacePrice()),
                debitId, "Companion marketplace purchase: " + entry.catalogueId());
        if (!debit.successful()) {
            if (!provider.equals(economy.activeProviderId())) {
                markReview(record);
                return Result.REVIEW_REQUIRED;
            }
            if (economy.hasProcessedTransaction(debitId)) {
                try {
                    journal.transition(purchaseId, CompanionPurchaseRecord.Status.DEBITED, System.currentTimeMillis());
                } catch (Exception failure) {
                    return Result.REVIEW_REQUIRED;
                }
                return reconcileOne(owner, economy, purchaseId);
            }
            if (debit.status() == EconomyResult.Status.INSUFFICIENT_FUNDS
                    || debit.status() == EconomyResult.Status.INVALID_AMOUNT
                    || debit.status() == EconomyResult.Status.INVALID_ACCOUNT) {
                try {
                    journal.transition(purchaseId, CompanionPurchaseRecord.Status.ABORTED, System.currentTimeMillis());
                } catch (Exception failure) {
                    return Result.REVIEW_REQUIRED;
                }
                return debit.status() == EconomyResult.Status.INSUFFICIENT_FUNDS
                        ? Result.INSUFFICIENT_FUNDS : Result.ECONOMY_UNAVAILABLE;
            }
            markReview(record);
            return Result.REVIEW_REQUIRED;
        }

        try {
            journal.transition(purchaseId, CompanionPurchaseRecord.Status.DEBITED, System.currentTimeMillis());
        } catch (Exception failure) {
            return Result.REVIEW_REQUIRED;
        }
        return grantAndCommit(owner, entry, purchaseId);
    }

    /** Read-only, owner-scoped purchase history; newest transactions are returned first. */
    public java.util.List<CompanionPurchaseRecord> history(UUID ownerId, int maximumRecords) {
        Objects.requireNonNull(ownerId, "ownerId");
        if (maximumRecords < 1 || maximumRecords > 21) {
            throw new IllegalArgumentException("Purchase history page size must be 1..21.");
        }
        return journal.snapshot().stream()
                .filter(record -> record.ownerId().equals(ownerId))
                .sorted(java.util.Comparator.comparingLong(CompanionPurchaseRecord::updatedAtMillis).reversed()
                        .thenComparing(record -> record.purchaseId().toString()))
                .limit(maximumRecords)
                .toList();
    }

    /** Reconciles unresolved purchases for a profile after it has been loaded from durable storage. */
    public int reconcile(PlayerProfile owner, EconomyService economy) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(economy, "economy");
        int reconciled = 0;
        for (CompanionPurchaseRecord record : journal.unresolved()) {
            if (!record.ownerId().equals(owner.playerId()) || purchasesThisRuntime.contains(record.purchaseId())) continue;
            if (reconcileOne(owner, economy, record.purchaseId()) == Result.PURCHASED) reconciled++;
        }
        return reconciled;
    }

    private Result grantAndCommit(PlayerProfile owner, CompanionCatalogueEntry entry, UUID purchaseId) {
        try {
            CompanionRoster.registerMarketplaceOwned(owner, entry, purchaseId);
            saver.save(owner);
        } catch (RuntimeException saveOrGrantFailure) {
            // Do not refund here: the profile store may have committed before surfacing
            // an error. Restart reconciliation checks the persisted purchase marker.
            markReview(journal.find(purchaseId).orElse(null));
            return Result.REVIEW_REQUIRED;
        }
        try {
            journal.transition(purchaseId, CompanionPurchaseRecord.Status.GRANTED, System.currentTimeMillis());
            CompanionPurchaseRecord committed = journal.find(purchaseId).orElse(null);
            recordAudit(owner.playerId(), "companion.purchase", purchaseId.toString(), "SUCCESS",
                    "catalogue=" + entry.catalogueId() + ", price=" + entry.marketplacePrice()
                            + ", provider=" + (committed == null ? "unknown" : committed.providerId()));
            return Result.PURCHASED;
        } catch (Exception failure) {
            // Profile ownership is durable. The DEBITED journal state lets restart
            // reconciliation detect the purchase marker and finish this transition.
            return Result.REVIEW_REQUIRED;
        }
    }

    private Result reconcileOne(PlayerProfile owner, EconomyService economy, UUID purchaseId) {
        CompanionPurchaseRecord record = journal.find(purchaseId).orElse(null);
        if (record == null || !record.ownerId().equals(owner.playerId())) return Result.REVIEW_REQUIRED;
        if (record.status() == CompanionPurchaseRecord.Status.GRANTED) return Result.PURCHASED;
        if (record.status() == CompanionPurchaseRecord.Status.REFUNDED
                || record.status() == CompanionPurchaseRecord.Status.ABORTED) return Result.STORAGE_ERROR;
        if (!record.providerId().equals(economy.activeProviderId())) {
            markReview(record);
            return Result.REVIEW_REQUIRED;
        }

        boolean debited = economy.hasProcessedTransaction(record.debitTransactionId());
        if (!debited) {
            if (record.status() == CompanionPurchaseRecord.Status.PREPARED
                    || record.status() == CompanionPurchaseRecord.Status.REVIEW_REQUIRED) {
                try {
                    journal.transition(purchaseId, CompanionPurchaseRecord.Status.ABORTED, System.currentTimeMillis());
                    return Result.STORAGE_ERROR;
                } catch (Exception failure) {
                    return Result.REVIEW_REQUIRED;
                }
            }
            markReview(record);
            return Result.REVIEW_REQUIRED;
        }

        ContentInstance owned = CompanionRoster.findByCatalogueId(owner, record.catalogueId()).orElse(null);
        if (owned != null) {
            if (record.purchaseId().toString().equals(owned.metadata().get("purchase-id"))
                    && "marketplace".equalsIgnoreCase(owned.metadata().get(CompanionRoster.ACQUISITION_SOURCE))) {
                try {
                    journal.transition(purchaseId, CompanionPurchaseRecord.Status.GRANTED, System.currentTimeMillis());
                    recordAudit(owner.playerId(), "companion.purchase.recovered", purchaseId.toString(), "SUCCESS",
                            "catalogue=" + record.catalogueId() + ", price=" + record.price());
                    return Result.PURCHASED;
                } catch (Exception failure) {
                    return Result.REVIEW_REQUIRED;
                }
            }
            markReview(record);
            return Result.REVIEW_REQUIRED;
        }

        EconomyResult refund = economy.deposit(owner.playerId(), BigDecimal.valueOf(record.price()),
                record.refundTransactionId(), "Refund unresolved companion marketplace purchase " + purchaseId);
        if (!refund.successful() && !economy.hasProcessedTransaction(record.refundTransactionId())) {
            markReview(record);
            return Result.REVIEW_REQUIRED;
        }
        try {
            journal.transition(purchaseId, CompanionPurchaseRecord.Status.REFUNDED, System.currentTimeMillis());
            recordAudit(owner.playerId(), "companion.purchase.refund", purchaseId.toString(), "SUCCESS",
                    "catalogue=" + record.catalogueId() + ", amount=" + record.price()
                            + ", refund=" + record.refundTransactionId());
            return Result.STORAGE_ERROR;
        } catch (Exception failure) {
            return Result.REVIEW_REQUIRED;
        }
    }

    private void markReview(CompanionPurchaseRecord record) {
        if (record == null) return;
        try {
            if (record.status() != CompanionPurchaseRecord.Status.REVIEW_REQUIRED) {
                journal.transition(record.purchaseId(), CompanionPurchaseRecord.Status.REVIEW_REQUIRED,
                        Math.max(System.currentTimeMillis(), record.updatedAtMillis()));
                recordAudit(record.ownerId(), "companion.purchase.review", record.purchaseId().toString(),
                        "REVIEW_REQUIRED", "catalogue=" + record.catalogueId()
                                + ", previous=" + record.status());
            }
        } catch (Exception ignored) {
            // The previous durable state remains recoverable on the next restart.
        }
    }

    public CompanionPurchaseJournal journal() { return journal; }
}
