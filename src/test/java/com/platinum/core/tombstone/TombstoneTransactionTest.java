package com.platinum.core.tombstone;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class TombstoneTransactionTest {
    @Test
    void creationRequiresExplicitDurablePhases() {
        long now = 1_800_000_000_000L;
        TombstoneTransaction tx = TombstoneTransaction.begin(UUID.randomUUID(), UUID.randomUUID(),
                TombstoneTransaction.Kind.CREATE, now);

        assertEquals(TombstoneTransaction.Phase.PREPARED, tx.phase());
        TombstoneTransaction committed = tx.advance(TombstoneTransaction.Phase.DATA_COMMITTED, now + 1);
        TombstoneTransaction cleanup = committed.advance(TombstoneTransaction.Phase.SOURCE_CLEANUP_REQUIRED, now + 2);
        TombstoneTransaction complete = cleanup.advance(TombstoneTransaction.Phase.COMPLETE, now + 3);

        assertEquals(TombstoneTransaction.Phase.COMPLETE, complete.phase());
        assertThrows(IllegalStateException.class,
                () -> tx.advance(TombstoneTransaction.Phase.COMPLETE, now + 4));
    }

    @Test
    void interruptedRetrievalCanBeFlaggedForReviewButNotReplayed() {
        long now = 1_800_000_000_000L;
        TombstoneTransaction tx = TombstoneTransaction.begin(UUID.randomUUID(), UUID.randomUUID(),
                TombstoneTransaction.Kind.RETRIEVE, now);

        TombstoneTransaction review = tx.advance(TombstoneTransaction.Phase.DELIVERY_REVIEW_REQUIRED, now + 1);
        assertEquals(TombstoneTransaction.Phase.DELIVERY_REVIEW_REQUIRED, review.phase());
        assertThrows(IllegalStateException.class,
                () -> review.advance(TombstoneTransaction.Phase.DATA_COMMITTED, now + 2));
        assertThrows(IllegalStateException.class,
                () -> review.advance(TombstoneTransaction.Phase.COMPLETE, now + 2));
    }

    @Test
    void transactionCannotMoveItsClockBackwards() {
        long now = 1_800_000_000_000L;
        TombstoneTransaction tx = TombstoneTransaction.begin(UUID.randomUUID(), UUID.randomUUID(),
                TombstoneTransaction.Kind.CREATE, now);
        assertThrows(IllegalArgumentException.class,
                () -> tx.advance(TombstoneTransaction.Phase.DATA_COMMITTED, now - 1));
    }
}
