package com.platinum.core.adventure;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class CompanionPurchaseTransactionTest {
    @Test
    void modelsDebitOwnershipAndRefundRecoveryPaths() {
        var purchase = CompanionPurchaseTransaction.prepared(
                UUID.randomUUID(), UUID.randomUUID(), "wolf", 250L, 1_800_000_000_000L);

        var paid = purchase.advance(CompanionPurchaseTransaction.State.PAYMENT_COMMITTED, 1_800_000_000_001L);
        var owned = paid.advance(CompanionPurchaseTransaction.State.OWNERSHIP_COMMITTED, 1_800_000_000_002L);
        var complete = owned.advance(CompanionPurchaseTransaction.State.COMPLETE, 1_800_000_000_003L);

        assertEquals(CompanionPurchaseTransaction.State.COMPLETE, complete.state());
        assertEquals(3L, complete.revision());

        var refund = paid.advance(CompanionPurchaseTransaction.State.REFUND_REQUIRED, 1_800_000_000_002L)
                .advance(CompanionPurchaseTransaction.State.REFUNDED, 1_800_000_000_003L)
                .advance(CompanionPurchaseTransaction.State.COMPLETE, 1_800_000_000_004L);
        assertEquals(CompanionPurchaseTransaction.State.COMPLETE, refund.state());
    }

    @Test
    void rejectsIllegalTransitionsAndClockRegression() {
        var purchase = CompanionPurchaseTransaction.prepared(
                UUID.randomUUID(), UUID.randomUUID(), "cat", 100L, 1_800_000_000_000L);

        assertThrows(IllegalStateException.class, () ->
                purchase.advance(CompanionPurchaseTransaction.State.OWNERSHIP_COMMITTED, 1_800_000_000_001L));
        assertThrows(IllegalArgumentException.class, () ->
                purchase.advance(CompanionPurchaseTransaction.State.PAYMENT_COMMITTED, 1_799_999_999_999L));
        var review = purchase.advance(CompanionPurchaseTransaction.State.REVIEW_REQUIRED, 1_800_000_000_001L);
        assertThrows(IllegalStateException.class, () ->
                review.advance(CompanionPurchaseTransaction.State.PAYMENT_COMMITTED, 1_800_000_000_002L));
    }

    @Test
    void derivesStableDistinctEconomyTransactionIds() {
        UUID id = UUID.randomUUID();
        var first = CompanionPurchaseTransaction.prepared(id, UUID.randomUUID(), "horse", 500L, 1L);
        var retry = CompanionPurchaseTransaction.prepared(id, first.ownerId(), "horse", 500L, 2L);

        assertEquals(first.debitTransactionId(), retry.debitTransactionId());
        assertEquals(first.refundTransactionId(), retry.refundTransactionId());
        assertNotEquals(first.debitTransactionId(), first.refundTransactionId());
    }
}
