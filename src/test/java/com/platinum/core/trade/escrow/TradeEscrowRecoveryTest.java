package com.platinum.core.trade.escrow;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * Authored tests for trade-escrow crash recovery. Pure Java; evidence level
 * implemented (unverified) until run on a Java 25 host.
 */
class TradeEscrowRecoveryTest {

    private static final String HASH_A = "a".repeat(64);
    private static final String HASH_B = "b".repeat(64);
    private static final UUID TRADE = UUID.fromString("00000000-0000-4000-8000-000000000021");
    private static final UUID PLAYER_A = UUID.fromString("00000000-0000-4000-8000-000000000022");
    private static final UUID PLAYER_B = UUID.fromString("00000000-0000-4000-8000-000000000023");

    private static TradeEscrowRecord open() {
        return TradeEscrowRecord.open(TRADE, PLAYER_A, PLAYER_B, HASH_A, 3, HASH_B, 2, 1_000L);
    }

    private static TradeEscrowRecord bothConfirmed() {
        TradeEscrowRecord record = TradeEscrowRules.confirm(
                open(), TradeEscrowRules.Side.A, 1L, 1_100L);
        return TradeEscrowRules.confirm(record, TradeEscrowRules.Side.B, 1L, 1_200L);
    }

    @Test
    void offerChangeResetsConfirmationsAndStaleConfirmRejected() {
        TradeEscrowRecord changed = TradeEscrowRules.offerChanged(
                bothConfirmed(), TradeEscrowRules.Side.A, HASH_B, 4, 1_300L);
        assertEquals(2L, changed.offerVersion());
        assertEquals(0L, changed.confirmedVersionA());
        assertEquals(0L, changed.confirmedVersionB());
        assertFalse(changed.bothConfirmedCurrentVersion());
        assertThrows(IllegalArgumentException.class, () ->
                TradeEscrowRules.confirm(changed, TradeEscrowRules.Side.B, 1L, 1_400L));
    }

    @Test
    void commitGateNeedsBothConfirmationsAndCapacity() {
        assertFalse(TradeEscrowRules.mayBeginCommit(open(), 36, 36));
        assertTrue(TradeEscrowRules.mayBeginCommit(bothConfirmed(), 2, 3));
        assertFalse(TradeEscrowRules.mayBeginCommit(bothConfirmed(), 1, 3));
        assertFalse(TradeEscrowRules.mayBeginCommit(bothConfirmed(), 2, 2));
        assertThrows(IllegalStateException.class, () ->
                TradeEscrowRules.beginCommit(open(), 36, 36, 1_300L));
        TradeEscrowRecord empty = TradeEscrowRecord.open(
                TRADE, PLAYER_A, PLAYER_B, HASH_A, 0, HASH_B, 0, 1_000L);
        empty = TradeEscrowRules.confirm(empty, TradeEscrowRules.Side.A, 1L, 1_100L);
        empty = TradeEscrowRules.confirm(empty, TradeEscrowRules.Side.B, 1L, 1_200L);
        assertFalse(TradeEscrowRules.mayBeginCommit(empty, 36, 36));
    }

    @Test
    void commitAndReturnCompleteOnlyAfterBothHandOffs() {
        TradeEscrowRecord committing =
                TradeEscrowRules.beginCommit(bothConfirmed(), 36, 36, 1_300L);
        TradeEscrowRecord half = TradeEscrowRules.recordDelivery(
                committing, TradeEscrowRules.Side.A, 1_400L);
        assertEquals(TradeEscrowState.COMMITTING, half.state());
        TradeEscrowRecord done = TradeEscrowRules.recordDelivery(
                half, TradeEscrowRules.Side.B, 1_500L);
        assertEquals(TradeEscrowState.COMMITTED, done.state());
        assertEquals(TradeEscrowRules.RecoveryAction.NONE, TradeEscrowRules.reconcile(done));

        TradeEscrowRecord returning = TradeEscrowRules.beginReturn(open(), 1_300L);
        TradeEscrowRecord returned = TradeEscrowRules.recordReturn(
                TradeEscrowRules.recordReturn(returning, TradeEscrowRules.Side.B, 1_400L),
                TradeEscrowRules.Side.A, 1_500L);
        assertEquals(TradeEscrowState.RETURNED, returned.state());
    }

    @Test
    void crashReconciliationNeverReplaysAmbiguousHandOff() {
        assertEquals(TradeEscrowRules.RecoveryAction.RETURN_ESCROW_TO_OWNERS,
                TradeEscrowRules.reconcile(bothConfirmed()));
        TradeEscrowRecord committing =
                TradeEscrowRules.beginCommit(bothConfirmed(), 36, 36, 1_300L);
        // No delivery recorded: the first hand-off may still have happened.
        assertEquals(TradeEscrowRules.RecoveryAction.REVIEW_REQUIRED,
                TradeEscrowRules.reconcile(committing));
        TradeEscrowRecord half = TradeEscrowRules.recordDelivery(
                committing, TradeEscrowRules.Side.A, 1_400L);
        assertEquals(TradeEscrowRules.RecoveryAction.REVIEW_REQUIRED,
                TradeEscrowRules.reconcile(half));
        TradeEscrowRecord returning = TradeEscrowRules.beginReturn(open(), 1_300L);
        assertEquals(TradeEscrowRules.RecoveryAction.REVIEW_REQUIRED,
                TradeEscrowRules.reconcile(TradeEscrowRules.recordReturn(
                        returning, TradeEscrowRules.Side.A, 1_400L)));
        assertEquals(TradeEscrowRules.RecoveryAction.REVIEW_REQUIRED,
                TradeEscrowRules.reconcile(null));
        assertEquals(TradeEscrowState.REVIEW_REQUIRED,
                TradeEscrowRules.flagForReview(half, 1_600L).state());
    }

    @Test
    void escrowGateAndRecordValidationFailClosed() {
        assertTrue(TradeEscrowRules.mayRemoveFromInventory(open(), true));
        assertFalse(TradeEscrowRules.mayRemoveFromInventory(open(), false));
        assertThrows(IllegalArgumentException.class, () ->
                TradeEscrowRecord.open(TRADE, PLAYER_A, PLAYER_A, HASH_A, 1, HASH_B, 1, 0L));
        assertThrows(IllegalArgumentException.class, () -> new TradeEscrowRecord(
                TRADE, PLAYER_A, PLAYER_B, 1L, HASH_A, 1, HASH_B, 1, 0L, 0L, 500L,
                TradeEscrowState.OPEN, false, false, false, false, 0L, 0L));
        assertThrows(IllegalArgumentException.class, () -> new TradeEscrowRecord(
                TRADE, PLAYER_A, PLAYER_B, 1L, HASH_A, 1, HASH_B, 1, 0L, 0L, 0L,
                TradeEscrowState.COMMITTED, true, false, false, false, 0L, 0L));
    }

    @Test
    void journalEnforcesPhaseOrderAndChain() {
        TradeEscrowJournal journal = new TradeEscrowJournal();
        journal.append(TRADE, TradeEscrowJournal.Phase.ESCROW_PERSISTED, null, 1L, 1_000L);
        // Commit intent before both confirmations is illegal evidence.
        assertThrows(IllegalArgumentException.class, () -> journal.append(
                TRADE, TradeEscrowJournal.Phase.COMMIT_INTENT, null, 1L, 1_050L));
        journal.append(TRADE, TradeEscrowJournal.Phase.CONFIRMED,
                TradeEscrowRules.Side.A, 1L, 1_100L);
        journal.append(TRADE, TradeEscrowJournal.Phase.OFFER_CHANGED, null, 2L, 1_200L);
        // The version-1 confirmation was cleared by the offer change.
        assertThrows(IllegalArgumentException.class, () -> journal.append(
                TRADE, TradeEscrowJournal.Phase.COMMIT_INTENT, null, 2L, 1_250L));
        journal.append(TRADE, TradeEscrowJournal.Phase.CONFIRMED,
                TradeEscrowRules.Side.A, 2L, 1_300L);
        journal.append(TRADE, TradeEscrowJournal.Phase.CONFIRMED,
                TradeEscrowRules.Side.B, 2L, 1_400L);
        journal.append(TRADE, TradeEscrowJournal.Phase.COMMIT_INTENT, null, 2L, 1_500L);
        journal.append(TRADE, TradeEscrowJournal.Phase.DELIVERED,
                TradeEscrowRules.Side.A, 2L, 1_600L);
        assertThrows(IllegalArgumentException.class, () -> journal.append(
                TRADE, TradeEscrowJournal.Phase.DELIVERED, TradeEscrowRules.Side.A, 2L, 1_700L));
        journal.append(TRADE, TradeEscrowJournal.Phase.DELIVERED,
                TradeEscrowRules.Side.B, 2L, 1_800L);
        assertTrue(journal.isComplete(TRADE));

        List<TradeEscrowJournal.Entry> entries = journal.entries();
        TradeEscrowJournal restored = TradeEscrowJournal.restore(entries);
        assertEquals(entries, restored.entries());
        // Tamper: reorder two entries and the chain must fail closed.
        List<TradeEscrowJournal.Entry> reordered = new java.util.ArrayList<>(entries);
        reordered.set(1, entries.get(2));
        reordered.set(2, entries.get(1));
        assertThrows(IllegalArgumentException.class,
                () -> TradeEscrowJournal.restore(reordered));
        assertThrows(IllegalArgumentException.class, () -> journal.append(
                TRADE, TradeEscrowJournal.Phase.REVIEW_FLAGGED, null, 2L, 900L));
    }

    @Test
    void codecRoundTripsAndRejectsTamper() {
        TradeEscrowRecord record = TradeEscrowRules.recordDelivery(
                TradeEscrowRules.beginCommit(bothConfirmed(), 36, 36, 1_300L),
                TradeEscrowRules.Side.B, 1_400L);
        String line = TradeEscrowCodec.encode(record);
        assertEquals(record, TradeEscrowCodec.decode(line));
        String tampered = line.replace("COMMITTING", "COMMITTED");
        assertThrows(IllegalArgumentException.class, () -> TradeEscrowCodec.decode(tampered));
        assertThrows(IllegalArgumentException.class,
                () -> TradeEscrowCodec.decode(line + "\n" + line));
        assertThrows(IllegalArgumentException.class,
                () -> TradeEscrowCodec.decode("PB-TESC/9|whatever|"
                        + "0".repeat(64)));
    }
}
