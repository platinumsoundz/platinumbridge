package com.platinum.core.economy;

import com.platinum.core.audit.AuditLogService;
import com.platinum.core.audit.PostCommitAudit;
import com.platinum.core.transaction.TransactionId;
import org.bukkit.Bukkit;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Single transaction gateway for Platinum economy operations.
 *
 * Balance ownership and transaction idempotency are native to Platinum.
 * The native provider commits each balance mutation to a forced, checksummed
 * append-only journal before refreshing its YAML snapshot. Startup reconciles
 * journal records that were committed before an interrupted snapshot write.
 */
public final class EconomyService {

    private static final BigDecimal MAX_TRANSACTION = new BigDecimal("1000000000000.00");

    private final Map<String, EconomyProvider> providers = new HashMap<>();
    private final Map<String, EconomyResult> completedTransactions = new HashMap<>();
    private final AuditLogService audit;
    private final EconomyRiskMonitor riskMonitor;
    private EconomyProvider activeProvider;

    public EconomyService(AuditLogService audit) {
        this(audit, null);
    }

    public EconomyService(AuditLogService audit, EconomyRiskMonitor riskMonitor) {
        this.audit = Objects.requireNonNull(audit, "audit");
        this.riskMonitor = riskMonitor;
    }

    public void registerProvider(EconomyProvider provider) {
        requirePrimaryThread();
        Objects.requireNonNull(provider, "provider");
        String id = normalizeId(provider.id());
        if (providers.putIfAbsent(id, provider) != null) {
            throw new IllegalArgumentException("Duplicate economy provider: " + id);
        }
    }

    public boolean selectProvider(String providerId) {
        requirePrimaryThread();
        activeProvider = providers.get(normalizeId(providerId));
        return activeProvider != null;
    }

    /** Returns a read-only summary when the native transactional provider is active. */
    public NativeEconomyProvider.JournalSummary journalSummary() {
        requirePrimaryThread();
        if (!(activeProvider instanceof NativeEconomyProvider nativeProvider)) {
            throw new IllegalStateException("The active economy provider does not expose native journal reconciliation.");
        }
        return nativeProvider.journalSummary();
    }

    /** Safely compacts duplicate journal records while preserving every unique transaction. */
    public EconomyJournal.CompactionResult compactJournal() throws java.io.IOException {
        requirePrimaryThread();
        if (!(activeProvider instanceof NativeEconomyProvider nativeProvider)) {
            throw new IllegalStateException("The active economy provider does not expose native journal compaction.");
        }
        return nativeProvider.compactJournal();
    }

    public String activeProviderId() {
        requirePrimaryThread();
        return activeProvider == null ? null : normalizeId(activeProvider.id());
    }

    public BigDecimal balance(UUID accountId) {
        requirePrimaryThread();
        if (accountId == null || activeProvider == null) {
            return null;
        }
        BigDecimal value = activeProvider.balance(accountId);
        if (value == null || value.signum() < 0) {
            throw new IllegalStateException("Economy provider returned an invalid balance.");
        }
        return value.setScale(2, RoundingMode.UNNECESSARY);
    }

    /** Typed durable transaction lookup used by restart recovery. */
    public boolean hasProcessedTransaction(TransactionId transactionId) {
        return hasProcessedTransaction(Objects.requireNonNull(transactionId, "transactionId").toString());
    }

    /** Durable transaction lookup used by restart recovery for dependent workflows. */
    public boolean hasProcessedTransaction(String transactionId) {
        requirePrimaryThread();
        if (activeProvider instanceof TransactionalEconomyProvider transactional) {
            return transactional.hasProcessedTransaction(transactionId);
        }
        return false;
    }

    /** Read-only player receipt history from the native immutable journal. */
    public java.util.List<EconomyReceipt> history(UUID accountId, int limit) {
        requirePrimaryThread();
        if (activeProvider instanceof NativeEconomyProvider nativeProvider) {
            return nativeProvider.history(accountId, limit);
        }
        return java.util.List.of();
    }

    /** Typed exact idempotency check used by dependent transfer workflows. */
    public boolean hasProcessedTransfer(UUID sender, UUID recipient, BigDecimal amount,
                                        BigDecimal fee, UUID feeAccount, TransactionId transactionId) {
        return hasProcessedTransfer(sender, recipient, amount, fee, feeAccount,
                Objects.requireNonNull(transactionId, "transactionId").toString());
    }

    /** Whether the active provider can durably prove exact transfer receipts after restart. */
    public boolean supportsDurableTransferReceipts() {
        requirePrimaryThread();
        return activeProvider instanceof TransactionalEconomyProvider;
    }

    /** Exact idempotency check used before completing dependent item-delivery workflows. */
    public boolean hasProcessedTransfer(UUID sender, UUID recipient, BigDecimal amount,
                                        BigDecimal fee, UUID feeAccount, String transactionId) {
        requirePrimaryThread();
        return activeProvider instanceof TransactionalEconomyProvider transactional
                && transactional.hasProcessedTransfer(sender, recipient, amount, fee, feeAccount, transactionId);
    }

    public EconomyResult deposit(UUID accountId, BigDecimal amount,
                                 TransactionId transactionId, String reason) {
        return deposit(accountId, amount, Objects.requireNonNull(transactionId, "transactionId").toString(), reason);
    }

    public EconomyResult deposit(UUID accountId, BigDecimal amount,
                                 String transactionId, String reason) {
        return transact(accountId, amount, transactionId, reason, true);
    }

    public EconomyResult withdraw(UUID accountId, BigDecimal amount,
                                  TransactionId transactionId, String reason) {
        return withdraw(accountId, amount, Objects.requireNonNull(transactionId, "transactionId").toString(), reason);
    }

    public EconomyResult withdraw(UUID accountId, BigDecimal amount,
                                  String transactionId, String reason) {
        return transact(accountId, amount, transactionId, reason, false);
    }

    public EconomyTransferResult transfer(UUID sender, UUID recipient, BigDecimal amount,
                                           BigDecimal fee, UUID feeAccount,
                                           TransactionId transactionId, String reason) {
        return transfer(sender, recipient, amount, fee, feeAccount,
                Objects.requireNonNull(transactionId, "transactionId").toString(), reason);
    }

    public EconomyTransferResult transfer(UUID sender, UUID recipient, BigDecimal amount,
                                           BigDecimal fee, UUID feeAccount,
                                           String transactionId, String reason) {
        requirePrimaryThread();
        String id = transactionId == null ? "" : transactionId.trim();
        if (id.isBlank() || id.length() > 128) {
            return transferResult(EconomyTransferResult.Status.INVALID_ACCOUNT, id, amount, fee,
                    null, null, null, "A unique transfer ID is required.");
        }
        if (sender == null || recipient == null || sender.equals(recipient)) {
            return transferResult(EconomyTransferResult.Status.INVALID_ACCOUNT, id, amount, fee,
                    null, null, null, "Two different account IDs are required.");
        }
        BigDecimal normalized;
        BigDecimal normalizedFee;
        try {
            if (amount == null || amount.signum() <= 0 || amount.compareTo(MAX_TRANSACTION) > 0) {
                return transferResult(EconomyTransferResult.Status.INVALID_AMOUNT, id, amount, fee,
                        null, null, null, "Transfer amount must be positive and within the transaction limit.");
            }
            normalized = amount.setScale(2, RoundingMode.UNNECESSARY);
            normalizedFee = fee == null ? BigDecimal.ZERO.setScale(2) : fee.setScale(2, RoundingMode.UNNECESSARY);
            if (normalizedFee.signum() < 0 || normalizedFee.compareTo(normalized) >= 0) {
                return transferResult(EconomyTransferResult.Status.INVALID_AMOUNT, id, normalized, normalizedFee,
                        null, null, null, "Fee must be zero or less than the transfer amount.");
            }
            if (normalizedFee.signum() > 0 && feeAccount != null
                    && (feeAccount.equals(sender) || feeAccount.equals(recipient))) {
                return transferResult(EconomyTransferResult.Status.INVALID_ACCOUNT, id, normalized, normalizedFee,
                        null, null, null, "A fee account must be separate from both transfer accounts.");
            }
        } catch (ArithmeticException invalidScale) {
            return transferResult(EconomyTransferResult.Status.INVALID_AMOUNT, id, amount, fee,
                    null, null, null, "Amounts may have at most two decimal places.");
        }
        if (activeProvider == null) {
            return transferResult(EconomyTransferResult.Status.NO_PROVIDER, id, normalized, normalizedFee,
                    null, null, null, "No economy provider has been selected.");
        }
        if (!(activeProvider instanceof TransactionalEconomyProvider transactional)) {
            return transferResult(EconomyTransferResult.Status.PROVIDER_ERROR, id, normalized, normalizedFee,
                    null, null, null, "The selected provider does not support atomic multi-account transfers.");
        }
        try {
            EconomyTransferOutcome outcome = transactional.transfer(
                    sender, recipient, normalized, normalizedFee, feeAccount, id);
            EconomyTransferResult.Status status = switch (outcome.status()) {
                case APPLIED -> EconomyTransferResult.Status.SUCCESS;
                case DUPLICATE -> EconomyTransferResult.Status.DUPLICATE_TRANSACTION;
                case INSUFFICIENT_FUNDS -> EconomyTransferResult.Status.INSUFFICIENT_FUNDS;
            };
            if (status == EconomyTransferResult.Status.SUCCESS) {
                String providerId = normalizeId(activeProvider.id());
                PostCommitAudit.record(
                        () -> audit.record("SYSTEM", null, "economy.transfer", recipient.toString(), "SUCCESS",
                                "transaction=" + id + ", from=" + sender + ", amount=" + normalized
                                        + ", fee=" + normalizedFee + ", reason=" + Objects.requireNonNullElse(reason, "")),
                        message -> Bukkit.getLogger().warning("[Economy] " + message));
                monitorSafely(sender, id, normalized, false, "transfer sent: " + reason);
                monitorSafely(recipient, id, normalized.subtract(normalizedFee), true, "transfer received: " + reason);
                if (normalizedFee.signum() > 0 && feeAccount != null) {
                    monitorSafely(feeAccount, id, normalizedFee, true, "transfer fee: " + reason);
                }
                return new EconomyTransferResult(status, id, providerId, normalized, normalizedFee,
                        outcome.senderBalanceAfter(), outcome.recipientBalanceAfter(), outcome.feeBalanceAfter(),
                        "Transfer completed.");
            }
            return new EconomyTransferResult(status, id, normalizeId(activeProvider.id()), normalized, normalizedFee,
                    outcome.senderBalanceAfter(), outcome.recipientBalanceAfter(), outcome.feeBalanceAfter(),
                    status == EconomyTransferResult.Status.DUPLICATE_TRANSACTION
                            ? "Transfer ID has already been processed." : "Insufficient funds.");
        } catch (RuntimeException failure) {
            return transferResult(EconomyTransferResult.Status.PROVIDER_ERROR, id, normalized, normalizedFee,
                    null, null, null, "Economy transfer error: " + failure.getClass().getSimpleName());
        }
    }

    private EconomyTransferResult transferResult(EconomyTransferResult.Status status, String id,
                                                   BigDecimal amount, BigDecimal fee,
                                                   BigDecimal senderAfter, BigDecimal recipientAfter,
                                                   BigDecimal feeAfter, String message) {
        return new EconomyTransferResult(status, id, activeProviderId(), amount, fee,
                senderAfter, recipientAfter, feeAfter, message);
    }

    private EconomyResult transact(UUID accountId, BigDecimal rawAmount,
                                   String rawTransactionId, String reason, boolean deposit) {
        requirePrimaryThread();
        String transactionId = rawTransactionId == null ? "" : rawTransactionId.trim();
        if (transactionId.isBlank() || transactionId.length() > 128) {
            return result(EconomyResult.Status.DUPLICATE_TRANSACTION, transactionId, rawAmount, null,
                    "A unique transaction ID is required.");
        }
        EconomyResult previous = completedTransactions.get(transactionId);
        if (previous != null) {
            return new EconomyResult(EconomyResult.Status.DUPLICATE_TRANSACTION, transactionId,
                    previous.providerId(), previous.amount(), previous.balanceAfter(),
                    "Transaction ID has already been processed.");
        }
        if (accountId == null) {
            return result(EconomyResult.Status.INVALID_ACCOUNT, transactionId, rawAmount, null,
                    "Account ID is required.");
        }
        BigDecimal amount;
        try {
            if (rawAmount == null || rawAmount.signum() <= 0
                    || rawAmount.compareTo(MAX_TRANSACTION) > 0) {
                return result(EconomyResult.Status.INVALID_AMOUNT, transactionId, rawAmount, null,
                        "Amount must be positive and within the transaction limit.");
            }
            amount = rawAmount.setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException exception) {
            return result(EconomyResult.Status.INVALID_AMOUNT, transactionId, rawAmount, null,
                    "Amounts may have at most two decimal places.");
        }
        if (activeProvider == null) {
            return result(EconomyResult.Status.NO_PROVIDER, transactionId, amount, null,
                    "No economy provider has been selected.");
        }

        String providerId = normalizeId(activeProvider.id());
        try {
            if (activeProvider instanceof TransactionalEconomyProvider transactional) {
                EconomyTransactionOutcome outcome = transactional.transact(accountId, amount, transactionId, deposit);
                if (outcome.status() == EconomyTransactionOutcome.Status.DUPLICATE) {
                    return result(EconomyResult.Status.DUPLICATE_TRANSACTION, transactionId, amount,
                            outcome.balanceAfter(), "Transaction ID has already been processed.");
                }
                if (outcome.status() == EconomyTransactionOutcome.Status.INSUFFICIENT_FUNDS) {
                    return result(EconomyResult.Status.INSUFFICIENT_FUNDS, transactionId, amount,
                            outcome.balanceAfter(), "Insufficient funds.");
                }
                EconomyResult success = new EconomyResult(EconomyResult.Status.SUCCESS, transactionId,
                        providerId, amount, outcome.balanceAfter(), "Transaction completed.");
                completedTransactions.put(transactionId, success);
                auditSafely(deposit, accountId, transactionId, amount, providerId, reason);
                monitorSafely(accountId, transactionId, amount, deposit, reason);
                return success;
            }

            if (!deposit && activeProvider.balance(accountId).compareTo(amount) < 0) {
                return result(EconomyResult.Status.INSUFFICIENT_FUNDS, transactionId, amount, null,
                        "Insufficient funds.");
            }
            boolean changed = deposit
                    ? activeProvider.deposit(accountId, amount, Objects.requireNonNullElse(reason, ""))
                    : activeProvider.withdraw(accountId, amount, Objects.requireNonNullElse(reason, ""));
            if (!changed) {
                return result(EconomyResult.Status.PROVIDER_REJECTED, transactionId, amount, null,
                        "The economy provider rejected the transaction.");
            }
            BigDecimal after = activeProvider.balance(accountId).setScale(2, RoundingMode.UNNECESSARY);
            EconomyResult success = new EconomyResult(EconomyResult.Status.SUCCESS, transactionId,
                    providerId, amount, after, "Transaction completed.");
            completedTransactions.put(transactionId, success);
            auditSafely(deposit, accountId, transactionId, amount, providerId, reason);
            monitorSafely(accountId, transactionId, amount, deposit, reason);
            return success;
        } catch (RuntimeException exception) {
            return result(EconomyResult.Status.PROVIDER_ERROR, transactionId, amount, null,
                    "Economy provider error: " + exception.getClass().getSimpleName());
        }
    }

    private void monitorSafely(UUID accountId, String transactionId, BigDecimal amount,
                               boolean deposit, String reason) {
        if (riskMonitor == null) return;
        try {
            for (EconomyRiskMonitor.Signal signal : riskMonitor.observe(
                    accountId, transactionId, amount, deposit, reason)) {
                audit.record("SYSTEM", null, "economy.suspicious." + signal.type(),
                        accountId.toString(), "REVIEW_REQUIRED",
                        "transaction=" + transactionId + ", " + signal.details());
            }
        } catch (RuntimeException monitorFailure) {
            // Monitoring is advisory and must never change a committed payment outcome.
        }
    }

    /**
     * The balance transaction is already durable when this is called. An audit
     * writer failure must not turn a committed payment into a reported failure,
     * because callers could otherwise retry an operation that already happened.
     */
    private void auditSafely(boolean deposit, UUID accountId, String transactionId,
                             BigDecimal amount, String providerId, String reason) {
        PostCommitAudit.record(
                () -> audit.record("SYSTEM", null, deposit ? "economy.deposit" : "economy.withdraw",
                        accountId.toString(), "SUCCESS",
                        "transaction=" + transactionId + ", amount=" + amount + ", provider=" + providerId
                                + ", reason=" + Objects.requireNonNullElse(reason, "")),
                message -> Bukkit.getLogger().warning("[Economy] " + message));
    }

    private EconomyResult result(EconomyResult.Status status, String id,
                                 BigDecimal amount, BigDecimal balance, String message) {
        return new EconomyResult(status, id, activeProviderId(), amount, balance, message);
    }

    private static String normalizeId(String id) {
        String normalized = Objects.requireNonNull(id, "provider id").trim().toLowerCase(Locale.ROOT);
        if (!normalized.matches("[a-z0-9][a-z0-9._-]*")) {
            throw new IllegalArgumentException("Invalid economy provider ID: " + id);
        }
        return normalized;
    }

    private static void requirePrimaryThread() {
        if (!Bukkit.isPrimaryThread()) {
            throw new IllegalStateException("Economy transactions must run on the server thread.");
        }
    }
}
