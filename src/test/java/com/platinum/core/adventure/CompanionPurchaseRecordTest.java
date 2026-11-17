package com.platinum.core.adventure;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class CompanionPurchaseRecordTest {
    private CompanionPurchaseRecord record() {
        UUID id = UUID.randomUUID();
        return new CompanionPurchaseRecord(id, UUID.randomUUID(), "wolf", 250L, "platinum",
                "companionbuy:" + id, "companionrefund:" + id,
                CompanionPurchaseRecord.Status.PREPARED, 100L);
    }

    @Test
    void followsOnlySafePurchaseTransitions() {
        CompanionPurchaseRecord prepared = record();
        CompanionPurchaseRecord debited = prepared.transition(CompanionPurchaseRecord.Status.DEBITED, 101L);
        CompanionPurchaseRecord granted = debited.transition(CompanionPurchaseRecord.Status.GRANTED, 102L);

        assertEquals(CompanionPurchaseRecord.Status.GRANTED, granted.status());
        assertTrue(granted.terminal());
        assertThrows(IllegalStateException.class,
                () -> granted.transition(CompanionPurchaseRecord.Status.REFUNDED, 103L));
    }

    @Test
    void reviewCanResolveToRefundOrNoDebitAbort() {
        CompanionPurchaseRecord review = record()
                .transition(CompanionPurchaseRecord.Status.REVIEW_REQUIRED, 101L);

        assertEquals(CompanionPurchaseRecord.Status.REFUNDED,
                review.transition(CompanionPurchaseRecord.Status.REFUNDED, 102L).status());
        assertEquals(CompanionPurchaseRecord.Status.ABORTED,
                review.transition(CompanionPurchaseRecord.Status.ABORTED, 102L).status());
    }

    @Test
    void rejectsBackwardsTimestampsAndInvalidTransactionIds() {
        CompanionPurchaseRecord prepared = record();
        assertThrows(IllegalArgumentException.class,
                () -> prepared.transition(CompanionPurchaseRecord.Status.DEBITED, 99L));
        assertThrows(IllegalArgumentException.class, () -> new CompanionPurchaseRecord(
                UUID.randomUUID(), UUID.randomUUID(), "wolf", 10L, "platinum",
                "wrong-id", "companionrefund:" + UUID.randomUUID(),
                CompanionPurchaseRecord.Status.PREPARED, 1L));
    }
}
