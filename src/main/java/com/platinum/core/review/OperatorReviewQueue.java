package com.platinum.core.review;

import com.platinum.core.tombstone.recovery.RecoveryDeliveryState;
import com.platinum.core.tombstone.recovery.RecoveryMailboxReceipt;
import com.platinum.core.trade.escrow.TradeEscrowRecord;
import com.platinum.core.trade.escrow.TradeEscrowState;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * One bounded, deterministic operator queue over the two ambiguous-outcome
 * systems (tombstone recovery mailbox + trade escrow), so a human sees
 * every REVIEW_REQUIRED / stuck item in one place after a crash.
 *
 * <p>Read-only classification: this class never delivers, returns,
 * replays or mutates anything. Every entry's only permitted action is
 * {@link Action#HUMAN_REVIEW_ONLY}; resolving an entry stays with the
 * owning coordinator plus a human decision. Terminal records
 * (ACKNOWLEDGED / COMMITTED / RETURNED) and healthy in-flight records
 * younger than the stuck threshold are excluded. Duplicate ids with
 * conflicting state are surfaced as conflicts, never silently merged.
 *
 * <p>Pure Java, no Bukkit/Paper types, no 5 Sleeves coupling.
 */
public final class OperatorReviewQueue {

    public enum Source { TOMBSTONE_RECOVERY, TRADE_ESCROW }
    public enum Severity { AMBIGUOUS, CONFLICT, STUCK, CLOCK_SKEW }
    public enum Action { HUMAN_REVIEW_ONLY }

    public record Entry(Source source, UUID id, Severity severity, String state,
                        long ageMillis, Action action) {
        public Entry {
            Objects.requireNonNull(source, "source");
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(severity, "severity");
            Objects.requireNonNull(state, "state");
            Objects.requireNonNull(action, "action");
            if (ageMillis < 0L) {
                throw new IllegalArgumentException("ageMillis must be >= 0");
            }
        }
    }

    /** Bounded result: overflow is counted, never silently dropped. */
    public record Queue(List<Entry> entries, int overflowCount, int healthyExcluded) {
        public Queue {
            entries = List.copyOf(entries);
            if (overflowCount < 0 || healthyExcluded < 0) {
                throw new IllegalArgumentException("counts must be >= 0");
            }
        }
        public boolean isEmpty() {
            return entries.isEmpty() && overflowCount == 0;
        }
    }

    public static final int MAX_ENTRIES = 200;
    /** In-flight longer than this with no transition is treated as stuck. */
    public static final long STUCK_AFTER_MILLIS = 30L * 60L * 1000L;

    private OperatorReviewQueue() {
    }

    public static Queue build(List<RecoveryMailboxReceipt> receipts,
                              List<TradeEscrowRecord> escrows,
                              long nowMillis) {
        return build(receipts, escrows, nowMillis, MAX_ENTRIES);
    }

    public static Queue build(List<RecoveryMailboxReceipt> receipts,
                              List<TradeEscrowRecord> escrows,
                              long nowMillis, int maxEntries) {
        Objects.requireNonNull(receipts, "receipts");
        Objects.requireNonNull(escrows, "escrows");
        if (nowMillis < 0L) {
            throw new IllegalArgumentException("nowMillis must be >= 0");
        }
        if (maxEntries < 1 || maxEntries > MAX_ENTRIES) {
            throw new IllegalArgumentException("maxEntries out of bounds: " + maxEntries);
        }
        List<Entry> entries = new ArrayList<>();
        int healthy = 0;

        Map<UUID, RecoveryDeliveryState> seenReceipts = new HashMap<>();
        for (RecoveryMailboxReceipt receipt : receipts) {
            Objects.requireNonNull(receipt, "receipt");
            RecoveryDeliveryState prior = seenReceipts.putIfAbsent(
                    receipt.operationId(), receipt.state());
            if (prior != null) {
                if (prior != receipt.state()) {
                    entries.add(entry(Source.TOMBSTONE_RECOVERY, receipt.operationId(),
                            Severity.CONFLICT, prior + " vs " + receipt.state(),
                            receipt.stateChangedAtMillis(), nowMillis));
                }
                continue; // exact duplicate: counted once
            }
            switch (receipt.state()) {
                case REVIEW_REQUIRED -> entries.add(entry(Source.TOMBSTONE_RECOVERY,
                        receipt.operationId(), Severity.AMBIGUOUS, receipt.state().name(),
                        receipt.stateChangedAtMillis(), nowMillis));
                case ACKNOWLEDGED -> healthy++;
                case PENDING, DELIVERED -> {
                    Entry stuck = stuckOrSkew(Source.TOMBSTONE_RECOVERY, receipt.operationId(),
                            receipt.state().name(), receipt.stateChangedAtMillis(), nowMillis);
                    if (stuck == null) {
                        healthy++;
                    } else {
                        entries.add(stuck);
                    }
                }
            }
        }

        Map<UUID, TradeEscrowState> seenEscrows = new HashMap<>();
        for (TradeEscrowRecord escrow : escrows) {
            Objects.requireNonNull(escrow, "escrow");
            TradeEscrowState prior = seenEscrows.putIfAbsent(escrow.tradeId(), escrow.state());
            if (prior != null) {
                if (prior != escrow.state()) {
                    entries.add(entry(Source.TRADE_ESCROW, escrow.tradeId(),
                            Severity.CONFLICT, prior + " vs " + escrow.state(),
                            escrow.updatedAtMillis(), nowMillis));
                }
                continue;
            }
            switch (escrow.state()) {
                case REVIEW_REQUIRED -> entries.add(entry(Source.TRADE_ESCROW,
                        escrow.tradeId(), Severity.AMBIGUOUS, escrow.state().name(),
                        escrow.updatedAtMillis(), nowMillis));
                case COMMITTED, RETURNED -> healthy++;
                case OPEN, COMMITTING, RETURNING -> {
                    // COMMITTING/RETURNING past the threshold may mean a
                    // hand-off happened unrecorded: stuck, never replayed.
                    Entry stuck = stuckOrSkew(Source.TRADE_ESCROW, escrow.tradeId(),
                            escrow.state().name(), escrow.updatedAtMillis(), nowMillis);
                    if (stuck == null) {
                        healthy++;
                    } else {
                        entries.add(stuck);
                    }
                }
            }
        }

        // Deterministic: severity first (ambiguous outcomes before merely
        // stuck), then oldest first, then source/id for stable ties.
        entries.sort(Comparator.comparingInt((Entry e) -> e.severity().ordinal())
                .thenComparing(Comparator.comparingLong(Entry::ageMillis).reversed())
                .thenComparing(e -> e.source().name())
                .thenComparing(e -> e.id().toString()));
        int overflow = Math.max(0, entries.size() - maxEntries);
        return new Queue(entries.subList(0, Math.min(maxEntries, entries.size())),
                overflow, healthy);
    }

    private static Entry stuckOrSkew(Source source, UUID id, String state,
                                     long changedAtMillis, long nowMillis) {
        if (changedAtMillis > nowMillis) {
            return entry(source, id, Severity.CLOCK_SKEW, state, changedAtMillis, nowMillis);
        }
        if (nowMillis - changedAtMillis >= STUCK_AFTER_MILLIS) {
            return entry(source, id, Severity.STUCK, state, changedAtMillis, nowMillis);
        }
        return null;
    }

    private static Entry entry(Source source, UUID id, Severity severity, String state,
                               long changedAtMillis, long nowMillis) {
        long age = Math.max(0L, nowMillis - changedAtMillis);
        return new Entry(source, id, severity, state, age, Action.HUMAN_REVIEW_ONLY);
    }
}
