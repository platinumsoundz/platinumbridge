package com.platinum.core.economy;

import com.platinum.core.audit.AuditLogService;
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

    /** Durable transaction lookup used by restart recovery for dependent workflows. */
    public boolean hasProcessedTransaction(String transactionId) {
        requirePrimaryThread();
        if (activeProvider instanceof TransactionalEconomyProvider transactional) {
            return transactional.hasProcessedTransaction(transactionId);
        }
        return false;
    }

    public EconomyResult deposit(UUID accountId, BigDecimal amount,
                                 String transactionId, String reason) {
        return transact(accountId, amount, transactionId, reason, true);
    }

    public EconomyResult withdraw(UUID accountId, BigDecimal amount,
                                  String transactionId, String reason) {
        return transact(accountId, amount, transactionId, reason, false);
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
        try {
            audit.record("SYSTEM", null, deposit ? "economy.deposit" : "economy.withdraw",
                    accountId.toString(), "SUCCESS",
                    "transaction=" + transactionId + ", amount=" + amount + ", provider=" + providerId
                            + ", reason=" + Objects.requireNonNullElse(reason, ""));
        } catch (RuntimeException auditFailure) {
            // Preserve the committed transaction outcome; AuditLogService owns
            // its queue diagnostics and recovery path.
        }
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
