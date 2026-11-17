package com.platinum.core.economy;

import java.math.BigDecimal;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Advisory economy anomaly monitor. It returns review signals but never
 * blocks, reverses, or punishes a player automatically.
 */
public final class EconomyRiskMonitor {
    private final BigDecimal largeTransactionThreshold;
    private final int rapidTransactionLimit;
    private final long windowMillis;
    private static final int MAX_TRACKED_ACCOUNTS = 20_000;
    private final Map<UUID, Deque<Long>> recentTransactions = new LinkedHashMap<>();

    public EconomyRiskMonitor(BigDecimal largeTransactionThreshold,
                              int rapidTransactionLimit, long windowSeconds) {
        this.largeTransactionThreshold = Objects.requireNonNull(largeTransactionThreshold, "largeTransactionThreshold");
        if (largeTransactionThreshold.signum() <= 0 || rapidTransactionLimit < 2 || windowSeconds < 1) {
            throw new IllegalArgumentException("Invalid economy monitoring thresholds.");
        }
        this.rapidTransactionLimit = rapidTransactionLimit;
        this.windowMillis = Math.multiplyExact(windowSeconds, 1_000L);
    }

    public List<Signal> observe(UUID accountId, String transactionId, BigDecimal amount,
                                boolean deposit, String reason) {
        if (accountId == null || transactionId == null || amount == null) return List.of();
        long now = System.currentTimeMillis();
        Deque<Long> events = recentTransactions.get(accountId);
        if (events == null) {
            if (recentTransactions.size() >= MAX_TRACKED_ACCOUNTS) {
                UUID oldest = recentTransactions.keySet().iterator().next();
                recentTransactions.remove(oldest);
            }
            events = new ArrayDeque<>();
            recentTransactions.put(accountId, events);
        }
        while (!events.isEmpty() && now - events.peekFirst() > windowMillis) events.removeFirst();
        events.addLast(now);

        List<Signal> signals = new ArrayList<>();
        if (amount.compareTo(largeTransactionThreshold) >= 0) {
            signals.add(new Signal("large_transaction",
                    "amount=" + amount + ", direction=" + (deposit ? "deposit" : "withdraw")
                            + ", reason=" + safeReason(reason)));
        }
        if (events.size() == rapidTransactionLimit) {
            signals.add(new Signal("rapid_transactions",
                    "count=" + events.size() + ", window_ms=" + windowMillis
                            + ", latest_amount=" + amount + ", direction=" + (deposit ? "deposit" : "withdraw")));
        }
        return List.copyOf(signals);
    }

    private String safeReason(String reason) {
        if (reason == null || reason.isBlank()) return "unspecified";
        String compact = reason.replace('\n', ' ').replace('\r', ' ').trim();
        return compact.length() > 160 ? compact.substring(0, 160) : compact;
    }

    public record Signal(String type, String details) { }
}
