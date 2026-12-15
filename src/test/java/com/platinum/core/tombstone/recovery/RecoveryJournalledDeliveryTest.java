package com.platinum.core.tombstone.recovery;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Path;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Authored tests for the journalled coordinator write order: receipt
 * deposit, journal DEPOSIT, hand-off, journal transition commit,
 * receipt projection, plus deterministic divergence repair. Pure
 * Java: the hand-off port is a counting stub, no Paper/Bukkit
 * runtime. Evidence level: implemented (unverified) until run under
 * the Gradle test task on Java 25 in the full tree.
 */
class RecoveryJournalledDeliveryTest {

    private static final String HASH = "e".repeat(64);
    private static final UUID OP = UUID.fromString("00000000-0000-4000-8000-000000000031");
    private static final UUID TOMBSTONE = UUID.fromString("00000000-0000-4000-8000-000000000032");
    private static final UUID OWNER = UUID.fromString("00000000-0000-4000-8000-000000000033");
    private static final UUID STRANGER = UUID.fromString("00000000-0000-4000-8000-000000000034");

    @TempDir
    Path dir;

    private RecoveryReceiptStore receipts() throws IOException {
        return new RecoveryReceiptStore(dir.resolve("recovery-receipts.txt"));
    }

    private RecoveryJournalStore journal() throws IOException {
        return new RecoveryJournalStore(dir.resolve("recovery-journal.log"));
    }

    private static RecoveryMailboxReceipt pending() {
        return RecoveryMailboxReceipt.pending(OP, TOMBSTONE, OWNER, HASH, 64, 1_000L);
    }

    @Test
    void happyPathJournalsDepositBeforeHandOffAndTransitionBeforeAck()
            throws IOException {
        RecoveryReceiptStore receipts = receipts();
        RecoveryJournalStore journal = journal();
        AtomicInteger calls = new AtomicInteger();
        RecoveryDeliveryCoordinator coordinator =
                new RecoveryDeliveryCoordinator(receipts, journal, receipt -> {
                    calls.incrementAndGet();
                    // Both PENDING receipt and journal DEPOSIT precede items moving.
                    assertEquals(RecoveryDeliveryState.PENDING,
                            receipts.find(OP).orElseThrow().state());
                    assertEquals(RecoveryDeliveryState.PENDING, journal.lastState(OP));
                    return RecoveryDeliveryCoordinator.HandOffOutcome.CONFIRMED;
                });
        assertEquals(RecoveryDeliveryCoordinator.DeliveryResult.DELIVERED,
                coordinator.deliver(pending(), OWNER, 2_000L));
        assertEquals(RecoveryDeliveryState.DELIVERED, journal.lastState(OP));
        assertEquals(RecoveryDeliveryState.DELIVERED,
                receipts.find(OP).orElseThrow().state());
        assertEquals(2, journal.size());
        // Idempotent retry: no second hand-off, no new journal entries.
        assertEquals(RecoveryDeliveryCoordinator.DeliveryResult.ALREADY_DELIVERED,
                coordinator.deliver(pending(), OWNER, 3_000L));
        assertEquals(1, calls.get());
        assertEquals(2, journal.size());
        assertEquals(RecoveryReceiptStore.TransitionResult.APPLIED,
                coordinator.acknowledge(OP, OWNER, 4_000L));
        assertEquals(RecoveryDeliveryState.ACKNOWLEDGED, journal.lastState(OP));
        assertEquals(3, journal.size());
        RecoveryDeliveryCoordinator.JournalReconciliation clean =
                coordinator.reconcileJournal(5_000L);
        assertEquals(0, clean.repaired());
        assertTrue(clean.remaining().isEmpty());
    }

    @Test
    void strangerAndConflictJournalNothing() throws IOException {
        RecoveryReceiptStore receipts = receipts();
        RecoveryJournalStore journal = journal();
        AtomicInteger calls = new AtomicInteger();
        RecoveryDeliveryCoordinator coordinator =
                new RecoveryDeliveryCoordinator(receipts, journal, receipt -> {
                    calls.incrementAndGet();
                    return RecoveryDeliveryCoordinator.HandOffOutcome.CONFIRMED;
                });
        assertEquals(RecoveryDeliveryCoordinator.DeliveryResult.NOT_OWNER,
                coordinator.deliver(pending(), STRANGER, 2_000L));
        assertEquals(0, journal.size());
        assertEquals(0, receipts.size());
        receipts.deposit(pending());
        RecoveryMailboxReceipt conflicting = RecoveryMailboxReceipt.pending(
                OP, TOMBSTONE, OWNER, "f".repeat(64), 64, 1_000L);
        assertEquals(RecoveryDeliveryCoordinator.DeliveryResult.CONFLICT_REJECT,
                coordinator.deliver(conflicting, OWNER, 2_000L));
        assertEquals(0, calls.get());
        assertEquals(0, journal.size(), "conflict must not backfill a journal entry");
    }

    @Test
    void notStartedJournalsOnlyDepositAndRetryDelivers() throws IOException {
        RecoveryReceiptStore receipts = receipts();
        RecoveryJournalStore journal = journal();
        AtomicInteger calls = new AtomicInteger();
        RecoveryDeliveryCoordinator coordinator =
                new RecoveryDeliveryCoordinator(receipts, journal, receipt ->
                        calls.incrementAndGet() == 1
                                ? RecoveryDeliveryCoordinator.HandOffOutcome.NOT_STARTED
                                : RecoveryDeliveryCoordinator.HandOffOutcome.CONFIRMED);
        assertEquals(RecoveryDeliveryCoordinator.DeliveryResult.STILL_PENDING,
                coordinator.deliver(pending(), OWNER, 2_000L));
        assertEquals(1, journal.size());
        assertEquals(RecoveryDeliveryCoordinator.DeliveryResult.DELIVERED,
                coordinator.deliver(pending(), OWNER, 3_000L));
        assertEquals(2, journal.size(), "retry reuses the DEPOSIT entry");
        assertEquals(2, calls.get());
    }

    @Test
    void ambiguousHandOffJournalsReviewAndNeverReplays() throws IOException {
        RecoveryReceiptStore receipts = receipts();
        RecoveryJournalStore journal = journal();
        AtomicInteger calls = new AtomicInteger();
        RecoveryDeliveryCoordinator coordinator =
                new RecoveryDeliveryCoordinator(receipts, journal, receipt -> {
                    calls.incrementAndGet();
                    return RecoveryDeliveryCoordinator.HandOffOutcome.AMBIGUOUS;
                });
        assertEquals(RecoveryDeliveryCoordinator.DeliveryResult.REVIEW_REQUIRED,
                coordinator.deliver(pending(), OWNER, 2_000L));
        assertEquals(RecoveryDeliveryState.REVIEW_REQUIRED, journal.lastState(OP));
        assertEquals(RecoveryDeliveryState.REVIEW_REQUIRED,
                receipts.find(OP).orElseThrow().state());
        assertEquals(RecoveryDeliveryCoordinator.DeliveryResult.REVIEW_REQUIRED,
                coordinator.deliver(pending(), OWNER, 3_000L));
        assertEquals(1, calls.get());
        assertEquals(2, journal.size());
    }

    @Test
    void journalAheadCrashRepairsReceiptWithoutReHandOff() throws IOException {
        RecoveryReceiptStore receipts = receipts();
        RecoveryJournalStore journal = journal();
        // Simulate crash after journal DELIVERED commit, before receipt update.
        receipts.deposit(pending());
        journal.appendDeposit(OP, 2_000L);
        journal.appendTransition(OP, RecoveryDeliveryState.DELIVERED, 3_000L);
        AtomicInteger calls = new AtomicInteger();
        RecoveryDeliveryCoordinator coordinator =
                new RecoveryDeliveryCoordinator(receipts, journal, receipt -> {
                    calls.incrementAndGet();
                    return RecoveryDeliveryCoordinator.HandOffOutcome.CONFIRMED;
                });
        assertEquals(RecoveryDeliveryCoordinator.DeliveryResult.ALREADY_DELIVERED,
                coordinator.deliver(pending(), OWNER, 4_000L));
        assertEquals(0, calls.get(), "journalled delivery is never replayed");
        assertEquals(RecoveryDeliveryState.DELIVERED,
                receipts.find(OP).orElseThrow().state());
        assertEquals(RecoveryReceiptStore.TransitionResult.APPLIED,
                coordinator.acknowledge(OP, OWNER, 5_000L));
        assertTrue(coordinator.reconcileJournal(6_000L).remaining().isEmpty());
    }

    @Test
    void journalAheadAckCrashRepairsAndAckIsIdempotent() throws IOException {
        RecoveryReceiptStore receipts = receipts();
        RecoveryJournalStore journal = journal();
        // Simulate crash after journal ACK commit, before receipt update.
        receipts.deposit(pending());
        journal.appendDeposit(OP, 2_000L);
        receipts.transition(OP, OWNER, RecoveryDeliveryState.DELIVERED, 3_000L);
        journal.appendTransition(OP, RecoveryDeliveryState.DELIVERED, 3_000L);
        journal.appendTransition(OP, RecoveryDeliveryState.ACKNOWLEDGED, 4_000L);
        RecoveryDeliveryCoordinator coordinator = new RecoveryDeliveryCoordinator(
                receipts, journal,
                receipt -> RecoveryDeliveryCoordinator.HandOffOutcome.CONFIRMED);
        assertEquals(RecoveryReceiptStore.TransitionResult.APPLIED,
                coordinator.acknowledge(OP, OWNER, 5_000L));
        assertEquals(RecoveryDeliveryState.ACKNOWLEDGED,
                receipts.find(OP).orElseThrow().state());
        assertEquals(3, journal.size(), "ack is never journalled twice");
        assertEquals(RecoveryReceiptStore.TransitionResult.APPLIED,
                coordinator.acknowledge(OP, OWNER, 6_000L));
        assertEquals(3, journal.size());
    }

    @Test
    void receiptAheadDivergenceJournalsCatchUpWithoutReHandOff()
            throws IOException {
        RecoveryReceiptStore receipts = receipts();
        RecoveryJournalStore journal = journal();
        // Simulate receipt projection ahead of the journal.
        receipts.deposit(pending());
        journal.appendDeposit(OP, 2_000L);
        receipts.transition(OP, OWNER, RecoveryDeliveryState.DELIVERED, 3_000L);
        AtomicInteger calls = new AtomicInteger();
        RecoveryDeliveryCoordinator coordinator =
                new RecoveryDeliveryCoordinator(receipts, journal, receipt -> {
                    calls.incrementAndGet();
                    return RecoveryDeliveryCoordinator.HandOffOutcome.CONFIRMED;
                });
        assertEquals(RecoveryDeliveryCoordinator.DeliveryResult.ALREADY_DELIVERED,
                coordinator.deliver(pending(), OWNER, 4_000L));
        assertEquals(0, calls.get());
        assertEquals(RecoveryDeliveryState.DELIVERED, journal.lastState(OP));
        assertTrue(coordinator.reconcileJournal(5_000L).remaining().isEmpty());
    }

    @Test
    void unjournalledPendingBackfillsBeforeHandOff() throws IOException {
        RecoveryReceiptStore receipts = receipts();
        RecoveryJournalStore journal = journal();
        // Simulate crash between receipt deposit and journal DEPOSIT.
        receipts.deposit(pending());
        RecoveryDeliveryCoordinator coordinator =
                new RecoveryDeliveryCoordinator(receipts, journal, receipt -> {
                    assertEquals(RecoveryDeliveryState.PENDING, journal.lastState(OP),
                            "backfilled DEPOSIT must precede the hand-off");
                    return RecoveryDeliveryCoordinator.HandOffOutcome.CONFIRMED;
                });
        assertEquals(RecoveryDeliveryCoordinator.DeliveryResult.DELIVERED,
                coordinator.deliver(pending(), OWNER, 2_000L));
        assertEquals(2, journal.size());
    }

    @Test
    void unrepairableDivergencesBlockDeliveryAndAck() throws IOException {
        RecoveryReceiptStore receipts = receipts();
        RecoveryJournalStore journal = journal();
        AtomicInteger calls = new AtomicInteger();
        RecoveryDeliveryCoordinator coordinator =
                new RecoveryDeliveryCoordinator(receipts, journal, receipt -> {
                    calls.incrementAndGet();
                    return RecoveryDeliveryCoordinator.HandOffOutcome.CONFIRMED;
                });
        // Journalled operation with no receipt: never invent one.
        journal.appendDeposit(OP, 2_000L);
        RecoveryDeliveryCoordinator.JournalReconciliation missing =
                coordinator.reconcileJournal(3_000L);
        assertEquals(0, missing.repaired());
        assertEquals(1, missing.remaining().size());
        assertEquals(RecoveryJournalStore.DivergenceKind.MISSING_RECEIPT,
                missing.remaining().get(0).kind());
        assertEquals(RecoveryReceiptStore.TransitionResult.NOT_FOUND,
                coordinator.acknowledge(OP, OWNER, 3_000L));
        // Re-presenting a receipt cannot prove it is the journalled
        // delivery (journal holds no payload fingerprint): blocked.
        assertEquals(RecoveryDeliveryCoordinator.DeliveryResult.REVIEW_REQUIRED,
                coordinator.deliver(pending(), OWNER, 3_000L));
        assertEquals(0, receipts.size());
        assertEquals(0, calls.get());
    }

    @Test
    void unjournalledDeliveredReceiptIsNotTrustedOrAcknowledged()
            throws IOException {
        RecoveryReceiptStore receipts = receipts();
        RecoveryJournalStore journal = journal();
        receipts.deposit(pending());
        receipts.transition(OP, OWNER, RecoveryDeliveryState.DELIVERED, 2_000L);
        AtomicInteger calls = new AtomicInteger();
        RecoveryDeliveryCoordinator coordinator =
                new RecoveryDeliveryCoordinator(receipts, journal, receipt -> {
                    calls.incrementAndGet();
                    return RecoveryDeliveryCoordinator.HandOffOutcome.CONFIRMED;
                });
        assertEquals(RecoveryDeliveryCoordinator.DeliveryResult.REVIEW_REQUIRED,
                coordinator.deliver(pending(), OWNER, 3_000L));
        assertEquals(RecoveryReceiptStore.TransitionResult.ILLEGAL_TRANSITION,
                coordinator.acknowledge(OP, OWNER, 3_000L));
        assertEquals(0, calls.get());
        assertEquals(0, journal.size(), "unproven history is not backfilled");
        RecoveryDeliveryCoordinator.JournalReconciliation report =
                coordinator.reconcileJournal(4_000L);
        assertEquals(1, report.remaining().size());
        assertEquals(RecoveryJournalStore.DivergenceKind.RECEIPT_NOT_JOURNALLED,
                report.remaining().get(0).kind());
    }

    @Test
    void backwardsClockRejectedBeforeDepositOrHandOff() throws IOException {
        RecoveryReceiptStore receipts = receipts();
        RecoveryJournalStore journal = journal();
        journal.appendDeposit(
                UUID.fromString("00000000-0000-4000-8000-000000000035"), 9_000L);
        AtomicInteger calls = new AtomicInteger();
        RecoveryDeliveryCoordinator coordinator =
                new RecoveryDeliveryCoordinator(receipts, journal, receipt -> {
                    calls.incrementAndGet();
                    return RecoveryDeliveryCoordinator.HandOffOutcome.CONFIRMED;
                });
        assertThrows(IllegalArgumentException.class,
                () -> coordinator.deliver(pending(), OWNER, 2_000L));
        assertEquals(0, calls.get());
        assertEquals(0, receipts.size());
    }

    @Test
    void acknowledgeGuardsJournalNothing() throws IOException {
        RecoveryReceiptStore receipts = receipts();
        RecoveryJournalStore journal = journal();
        RecoveryDeliveryCoordinator coordinator = new RecoveryDeliveryCoordinator(
                receipts, journal,
                receipt -> RecoveryDeliveryCoordinator.HandOffOutcome.NOT_STARTED);
        assertEquals(RecoveryDeliveryCoordinator.DeliveryResult.STILL_PENDING,
                coordinator.deliver(pending(), OWNER, 2_000L));
        assertEquals(RecoveryReceiptStore.TransitionResult.NOT_OWNER,
                coordinator.acknowledge(OP, STRANGER, 3_000L));
        assertEquals(RecoveryReceiptStore.TransitionResult.ILLEGAL_TRANSITION,
                coordinator.acknowledge(OP, OWNER, 3_000L),
                "PENDING cannot skip DELIVERED");
        assertEquals(1, journal.size(), "only the DEPOSIT entry exists");
    }

    @Test
    void reloadFromDiskKeepsJournalAndReceiptInAgreement() throws IOException {
        RecoveryReceiptStore receipts = receipts();
        RecoveryJournalStore journal = journal();
        RecoveryDeliveryCoordinator coordinator = new RecoveryDeliveryCoordinator(
                receipts, journal,
                receipt -> RecoveryDeliveryCoordinator.HandOffOutcome.CONFIRMED);
        assertEquals(RecoveryDeliveryCoordinator.DeliveryResult.DELIVERED,
                coordinator.deliver(pending(), OWNER, 2_000L));
        assertEquals(RecoveryReceiptStore.TransitionResult.APPLIED,
                coordinator.acknowledge(OP, OWNER, 3_000L));

        RecoveryReceiptStore reloadedReceipts = receipts();
        RecoveryJournalStore reloadedJournal = journal();
        AtomicInteger calls = new AtomicInteger();
        RecoveryDeliveryCoordinator reloaded = new RecoveryDeliveryCoordinator(
                reloadedReceipts, reloadedJournal, receipt -> {
                    calls.incrementAndGet();
                    return RecoveryDeliveryCoordinator.HandOffOutcome.CONFIRMED;
                });
        assertEquals(RecoveryDeliveryCoordinator.DeliveryResult.ALREADY_ACKNOWLEDGED,
                reloaded.deliver(pending(), OWNER, 4_000L));
        assertEquals(0, calls.get());
        assertEquals(3, reloadedJournal.size());
        assertTrue(reloaded.reconcileJournal(5_000L).remaining().isEmpty());
    }
}
