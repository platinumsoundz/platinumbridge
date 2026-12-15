package com.platinum.core.tombstone.recovery;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Path;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Authored tests for the delivery coordinator sequence. Pure Java:
 * the hand-off port is a counting stub, no Paper/Bukkit runtime.
 * Evidence level: implemented (unverified) until run under the
 * Gradle test task on Java 25 in the full tree.
 */
class RecoveryDeliveryCoordinatorTest {

    private static final String HASH = "c".repeat(64);
    private static final UUID OP = UUID.fromString("00000000-0000-4000-8000-000000000021");
    private static final UUID TOMBSTONE = UUID.fromString("00000000-0000-4000-8000-000000000022");
    private static final UUID OWNER = UUID.fromString("00000000-0000-4000-8000-000000000023");
    private static final UUID STRANGER = UUID.fromString("00000000-0000-4000-8000-000000000024");

    @TempDir
    Path dir;

    private RecoveryReceiptStore store() throws IOException {
        return new RecoveryReceiptStore(dir.resolve("recovery-receipts.txt"));
    }

    private static RecoveryMailboxReceipt pending() {
        return RecoveryMailboxReceipt.pending(OP, TOMBSTONE, OWNER, HASH, 64, 1_000L);
    }

    private static RecoveryDeliveryState state(RecoveryReceiptStore store) {
        return store.find(OP).orElseThrow().state();
    }

    @Test
    void happyPathPersistsPendingHandsOffOnceThenAcks() throws IOException {
        RecoveryReceiptStore store = store();
        AtomicInteger calls = new AtomicInteger();
        RecoveryDeliveryCoordinator coordinator = new RecoveryDeliveryCoordinator(store, receipt -> {
            calls.incrementAndGet();
            // PENDING must already be persisted before items move.
            assertEquals(RecoveryDeliveryState.PENDING, state(store));
            return RecoveryDeliveryCoordinator.HandOffOutcome.CONFIRMED;
        });
        assertEquals(RecoveryDeliveryCoordinator.DeliveryResult.DELIVERED,
                coordinator.deliver(pending(), OWNER, 2_000L));
        assertEquals(RecoveryDeliveryState.DELIVERED, state(store));
        // Idempotent retry: no second hand-off, ever.
        assertEquals(RecoveryDeliveryCoordinator.DeliveryResult.ALREADY_DELIVERED,
                coordinator.deliver(pending(), OWNER, 3_000L));
        assertEquals(1, calls.get());
        assertEquals(RecoveryReceiptStore.TransitionResult.APPLIED,
                coordinator.acknowledge(OP, OWNER, 4_000L));
        assertEquals(RecoveryDeliveryCoordinator.DeliveryResult.ALREADY_ACKNOWLEDGED,
                coordinator.deliver(pending(), OWNER, 5_000L));
        assertEquals(1, calls.get());
    }

    @Test
    void strangerDepositsAndHandsOffNothing() throws IOException {
        RecoveryReceiptStore store = store();
        AtomicInteger calls = new AtomicInteger();
        RecoveryDeliveryCoordinator coordinator = new RecoveryDeliveryCoordinator(store, receipt -> {
            calls.incrementAndGet();
            return RecoveryDeliveryCoordinator.HandOffOutcome.CONFIRMED;
        });
        assertEquals(RecoveryDeliveryCoordinator.DeliveryResult.NOT_OWNER,
                coordinator.deliver(pending(), STRANGER, 2_000L));
        assertEquals(0, calls.get());
        assertEquals(0, store.size());
    }

    @Test
    void notStartedStaysPendingAndRetryable() throws IOException {
        RecoveryReceiptStore store = store();
        AtomicInteger calls = new AtomicInteger();
        RecoveryDeliveryCoordinator coordinator = new RecoveryDeliveryCoordinator(store, receipt ->
                calls.incrementAndGet() == 1
                        ? RecoveryDeliveryCoordinator.HandOffOutcome.NOT_STARTED
                        : RecoveryDeliveryCoordinator.HandOffOutcome.CONFIRMED);
        assertEquals(RecoveryDeliveryCoordinator.DeliveryResult.STILL_PENDING,
                coordinator.deliver(pending(), OWNER, 2_000L));
        assertEquals(RecoveryDeliveryState.PENDING, state(store));
        assertEquals(RecoveryDeliveryCoordinator.DeliveryResult.DELIVERED,
                coordinator.deliver(pending(), OWNER, 3_000L));
        assertEquals(2, calls.get());
    }

    @Test
    void ambiguousOrThrowingHandOffFlagsReviewAndNeverReplays() throws IOException {
        RecoveryReceiptStore store = store();
        AtomicInteger calls = new AtomicInteger();
        RecoveryDeliveryCoordinator coordinator = new RecoveryDeliveryCoordinator(store, receipt -> {
            calls.incrementAndGet();
            throw new IllegalStateException("simulated mid-delivery failure");
        });
        assertEquals(RecoveryDeliveryCoordinator.DeliveryResult.REVIEW_REQUIRED,
                coordinator.deliver(pending(), OWNER, 2_000L));
        assertEquals(RecoveryDeliveryState.REVIEW_REQUIRED, state(store));
        assertEquals(RecoveryDeliveryCoordinator.DeliveryResult.REVIEW_REQUIRED,
                coordinator.deliver(pending(), OWNER, 3_000L));
        assertEquals(1, calls.get(), "review receipts are never replayed");
        assertTrue(store.openForOwner(OWNER).size() == 1, "still visible for human review");
    }

    @Test
    void conflictingOperationReuseIsRejectedWithoutHandOff() throws IOException {
        RecoveryReceiptStore store = store();
        store.deposit(pending());
        AtomicInteger calls = new AtomicInteger();
        RecoveryDeliveryCoordinator coordinator = new RecoveryDeliveryCoordinator(store, receipt -> {
            calls.incrementAndGet();
            return RecoveryDeliveryCoordinator.HandOffOutcome.CONFIRMED;
        });
        RecoveryMailboxReceipt conflicting = RecoveryMailboxReceipt.pending(
                OP, TOMBSTONE, OWNER, "d".repeat(64), 64, 1_000L);
        assertEquals(RecoveryDeliveryCoordinator.DeliveryResult.CONFLICT_REJECT,
                coordinator.deliver(conflicting, OWNER, 2_000L));
        assertEquals(0, calls.get());
        assertEquals(RecoveryDeliveryState.PENDING, state(store));
    }
}
