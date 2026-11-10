package com.platinum.core.economy;

import com.platinum.core.audit.AuditLogService;

import java.math.BigDecimal;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Advisory economy anomaly monitor. It records signals for staff review but
 * never blocks, reverses, or punishes a player automatically.
 */
public final class EconomyRiskMonitor {
    private final AuditLogService audit;
    private final BigDecimal largeTransactionThreshold;
    private final int rapidTransactionLimit;
    private final long windowMillis;
    private final Map<UUID, Deque<Long>> recentTransactions = new HashMap<>();

    public EconomyRiskMonitor(AuditLogService audit, BigDecimal largeTransactionThreshold,
                              int rapidTransactionLimit, long windowSeconds) {
        this.audit = Objects.requireNonNull(audit, "audit");
        this.largeTransactionThreshold = Objects.requireNonNull(largeTransactionThreshold, "largeTransactionThreshold");
        if (largeTransactionThreshold.signum() <= 0 || rapidTransactionLimit < 2 || windowSeconds < 1) {
            throw new IllegalArgumentException("Invalid economy monitoring thresholds.");
        }
        this.rapidTransactionLimit = rapidTransactionLimit;
        this.windowMillis = Math.multiplyExact(windowSeconds, 1_000L);
    }

    public void observe(UUID accountId, String transactionId, BigDecimal amount,
                        boolean deposit, String reason) {
        if (accountId == null || transactionId == null || amount == null) return;
        long now = System.currentTimeMillis();
        Deque<Long> events = recentTransactions.computeIfAbsent(accountId, ignored -> new ArrayDeque<>());
        while (!events.isEmpty() && now - events.peekFirst() > windowMillis) events.removeFirst();
        events.addLast(now);

        if (amount.compareTo(largeTransactionThreshold) >= 0) {
            record(accountId, transactionId, "large_transaction",
                    "amount=" + amount + ", direction=" + (deposit ? "deposit" : "withdraw")
                            + ", reason=" + safeReason(reason));
        }
        if (events.size() >= rapidTransactionLimit) {
            record(accountId, transactionId, "rapid_transactions",
                    "count=" + events.size() + ", window_ms=" + windowMillis
                            + ", latest_amount=" + amount + ", direction=" + (deposit ? "deposit" : "withdraw"));
        }
        if (events.isEmpty()) recentTransactions.remove(accountId);
    }

    private void record(UUID accountId, String transactionId, String signal, String details) {
        audit.record("SYSTEM", null, "economy.suspicious." + signal, accountId.toString(),
                "REVIEW_REQUIRED", "transaction=" + transactionId + ", " + details);
    }

    private String safeReason(String reason) {
        if (reason == null || reason.isBlank()) return "unspecified";
        String compact = reason.replace('\n', ' ').replace('\r', ' ').trim();
        return compact.length() > 160 ? compact.substring(0, 160) : compact;
    }
}
