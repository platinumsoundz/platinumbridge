package com.platinum.core.review;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.platinum.core.review.OperatorReviewQueue.Action;
import com.platinum.core.review.OperatorReviewQueue.Severity;
import com.platinum.core.review.OperatorReviewQueue.Source;
import com.platinum.core.tombstone.recovery.RecoveryDeliveryState;
import com.platinum.core.tombstone.recovery.RecoveryMailboxReceipt;
import com.platinum.core.trade.escrow.TradeEscrowRecord;
import com.platinum.core.trade.escrow.TradeEscrowState;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * Authored tests for the operator review queue. Pure Java; evidence level
 * implemented (unverified) until run on a Java 25 host (no JDK locally).
 */
class OperatorReviewQueueTest {

    private static final String HASH = "a".repeat(64);
    private static final long NOW = 10_000_000L;

    private static UUID id(int n) {
        return UUID.fromString(String.format("00000000-0000-4000-8000-%012d", n));
    }

    private static RecoveryMailboxReceipt receipt(int n, RecoveryDeliveryState state, long at) {
        return new RecoveryMailboxReceipt(id(n), id(900), id(901), HASH, 10, 0L, state, at);
    }

    private static TradeEscrowRecord escrow(int n, TradeEscrowState state, long at) {
        boolean delivered = state == TradeEscrowState.COMMITTED;
        boolean returned = state == TradeEscrowState.RETURNED;
        return new TradeEscrowRecord(id(n), id(902), id(903), 1L, HASH, 1, HASH, 1,
                0L, 0L, 0L, state, delivered, delivered, returned, returned, 0L, at);
    }

    @Test
    void ambiguousItemsFromBothSystemsQueueFirstHumanOnly() {
        var queue = OperatorReviewQueue.build(
                List.of(receipt(1, RecoveryDeliveryState.REVIEW_REQUIRED, NOW - 1_000L)),
                List.of(escrow(2, TradeEscrowState.REVIEW_REQUIRED, NOW - 2_000L)),
                NOW);
        assertEquals(2, queue.entries().size());
        assertEquals(Source.TRADE_ESCROW, queue.entries().get(0).source()); // oldest first
        assertTrue(queue.entries().stream().allMatch(
                e -> e.severity() == Severity.AMBIGUOUS && e.action() == Action.HUMAN_REVIEW_ONLY));
    }

    @Test
    void terminalAndFreshInFlightAreExcludedAsHealthy() {
        var queue = OperatorReviewQueue.build(
                List.of(receipt(1, RecoveryDeliveryState.ACKNOWLEDGED, 0L),
                        receipt(2, RecoveryDeliveryState.PENDING, NOW - 1_000L)),
                List.of(escrow(3, TradeEscrowState.COMMITTED, 0L),
                        escrow(4, TradeEscrowState.RETURNED, 0L),
                        escrow(5, TradeEscrowState.OPEN, NOW - 1_000L)),
                NOW);
        assertTrue(queue.isEmpty());
        assertEquals(5, queue.healthyExcluded());
    }

    @Test
    void stuckInFlightAndClockSkewAreSurfacedNotReplayed() {
        long stuckAt = NOW - OperatorReviewQueue.STUCK_AFTER_MILLIS;
        var queue = OperatorReviewQueue.build(
                List.of(receipt(1, RecoveryDeliveryState.DELIVERED, stuckAt),
                        receipt(2, RecoveryDeliveryState.PENDING, NOW + 5_000L)),
                List.of(escrow(3, TradeEscrowState.COMMITTING, stuckAt)),
                NOW);
        assertEquals(3, queue.entries().size());
        assertEquals(2, queue.entries().stream()
                .filter(e -> e.severity() == Severity.STUCK).count());
        assertEquals(1, queue.entries().stream()
                .filter(e -> e.severity() == Severity.CLOCK_SKEW).count());
    }

    @Test
    void conflictingDuplicatesSurfaceExactDuplicatesCountOnce() {
        var queue = OperatorReviewQueue.build(
                List.of(receipt(1, RecoveryDeliveryState.PENDING, NOW),
                        receipt(1, RecoveryDeliveryState.REVIEW_REQUIRED, NOW),
                        receipt(2, RecoveryDeliveryState.REVIEW_REQUIRED, NOW),
                        receipt(2, RecoveryDeliveryState.REVIEW_REQUIRED, NOW)),
                List.of(), NOW);
        assertEquals(2, queue.entries().size());
        assertEquals(Severity.CONFLICT, queue.entries().get(0).severity());
        assertEquals(Severity.AMBIGUOUS, queue.entries().get(1).severity());
    }

    @Test
    void queueIsBoundedWithOverflowCounted() {
        List<RecoveryMailboxReceipt> many = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            many.add(receipt(100 + i, RecoveryDeliveryState.REVIEW_REQUIRED, NOW - i));
        }
        var queue = OperatorReviewQueue.build(many, List.of(), NOW, 3);
        assertEquals(3, queue.entries().size());
        assertEquals(7, queue.overflowCount());
        assertThrows(IllegalArgumentException.class,
                () -> OperatorReviewQueue.build(List.of(), List.of(), NOW, 0));
        assertThrows(IllegalArgumentException.class,
                () -> OperatorReviewQueue.build(List.of(), List.of(), -1L));
    }

    @Test
    void orderingIsDeterministicRegardlessOfInputOrder() {
        var a = receipt(1, RecoveryDeliveryState.REVIEW_REQUIRED, NOW - 5_000L);
        var b = receipt(2, RecoveryDeliveryState.REVIEW_REQUIRED, NOW - 5_000L);
        var first = OperatorReviewQueue.build(List.of(a, b), List.of(), NOW);
        var second = OperatorReviewQueue.build(List.of(b, a), List.of(), NOW);
        assertEquals(first.entries(), second.entries());
    }
}
