package com.platinum.core.trade.escrow;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Path;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Authored tests for the journal-first escrow coordinator. Pure Java;
 * evidence level implemented (unverified) until run on a Java 25 host.
 */
class TradeEscrowCoordinatorTest {

    private static final String HASH_A = "a".repeat(64);
    private static final String HASH_B = "b".repeat(64);
    private static final String HASH_C = "c".repeat(64);
    private static final UUID TRADE = UUID.fromString("00000000-0000-4000-8000-000000000051");
    private static final UUID PLAYER_A = UUID.fromString("00000000-0000-4000-8000-000000000052");
    private static final UUID PLAYER_B = UUID.fromString("00000000-0000-4000-8000-000000000053");

    @TempDir
    Path dir;

    private TradeEscrowCoordinator coordinator() throws IOException {
        return new TradeEscrowCoordinator(
                new TradeEscrowStore(dir.resolve("escrows.txt")),
                new TradeEscrowJournalStore(dir.resolve("escrow-journal.txt")));
    }

    private static TradeEscrowRecord fresh() {
        return TradeEscrowRecord.open(TRADE, PLAYER_A, PLAYER_B,
                HASH_A, 2, HASH_B, 1, 1_000L);
    }

    private static void openAndConfirm(TradeEscrowCoordinator coordinator)
            throws IOException {
        coordinator.openEscrow(fresh(), 1_000L);
        coordinator.confirm(TRADE, TradeEscrowRules.Side.A, 1L, 1_100L);
        coordinator.confirm(TRADE, TradeEscrowRules.Side.B, 1L, 1_200L);
    }

    @Test
    void fullCommitFlowPersistsAcrossRestart() throws IOException {
        TradeEscrowCoordinator coordinator = coordinator();
        assertFalse(coordinator.mayRemoveFromInventory(TRADE));
        openAndConfirm(coordinator);
        assertTrue(coordinator.mayRemoveFromInventory(TRADE));
        assertEquals(TradeEscrowState.COMMITTING,
                coordinator.beginCommit(TRADE, 1, 2, 1_300L).state());
        coordinator.recordDelivery(TRADE, TradeEscrowRules.Side.A, 1_400L);
        assertEquals(TradeEscrowState.COMMITTED,
                coordinator.recordDelivery(TRADE, TradeEscrowRules.Side.B, 1_500L).state());

        TradeEscrowCoordinator reopened = coordinator();
        TradeEscrowCoordinator.StartupReport report =
                reopened.reconcileOnStartup(1_600L);
        assertEquals(TradeEscrowRules.RecoveryAction.NONE, report.actions().get(TRADE));
        assertTrue(report.divergences().isEmpty());
    }

    @Test
    void returnFlowCompletesAndOpenEscrowReportsReturnOnStartup()
            throws IOException {
        TradeEscrowCoordinator coordinator = coordinator();
        coordinator.openEscrow(fresh(), 1_000L);
        TradeEscrowCoordinator.StartupReport report =
                coordinator.reconcileOnStartup(1_100L);
        assertEquals(TradeEscrowRules.RecoveryAction.RETURN_ESCROW_TO_OWNERS,
                report.actions().get(TRADE));
        assertEquals(TradeEscrowState.RETURNING,
                coordinator.beginReturn(TRADE, 1_200L).state());
        coordinator.recordReturn(TRADE, TradeEscrowRules.Side.A, 1_300L);
        assertEquals(TradeEscrowState.RETURNED,
                coordinator.recordReturn(TRADE, TradeEscrowRules.Side.B, 1_400L).state());
    }

    @Test
    void offerChangeResetsConfirmationsAndStaleConfirmIsRejected()
            throws IOException {
        TradeEscrowCoordinator coordinator = coordinator();
        openAndConfirm(coordinator);
        TradeEscrowRecord changed = coordinator.offerChanged(
                TRADE, TradeEscrowRules.Side.A, HASH_C, 3, 1_300L);
        assertEquals(2L, changed.offerVersion());
        assertFalse(changed.bothConfirmedCurrentVersion());
        assertThrows(IllegalArgumentException.class, () ->
                coordinator.confirm(TRADE, TradeEscrowRules.Side.A, 1L, 1_400L));
        assertThrows(IllegalStateException.class, () ->
                coordinator.beginCommit(TRADE, 9, 9, 1_400L));
    }

    @Test
    void retriesAreIdempotentAndDoNotDuplicateJournalPhases()
            throws IOException {
        TradeEscrowCoordinator coordinator = coordinator();
        coordinator.openEscrow(fresh(), 1_000L);
        coordinator.openEscrow(fresh(), 1_050L);
        coordinator.confirm(TRADE, TradeEscrowRules.Side.A, 1L, 1_100L);
        coordinator.confirm(TRADE, TradeEscrowRules.Side.A, 1L, 1_150L);
        coordinator.confirm(TRADE, TradeEscrowRules.Side.B, 1L, 1_200L);
        coordinator.beginCommit(TRADE, 1, 2, 1_300L);
        coordinator.beginCommit(TRADE, 0, 0, 1_350L);
        coordinator.recordDelivery(TRADE, TradeEscrowRules.Side.A, 1_400L);
        coordinator.recordDelivery(TRADE, TradeEscrowRules.Side.A, 1_450L);
        TradeEscrowJournalStore journal =
                new TradeEscrowJournalStore(dir.resolve("escrow-journal.txt"));
        assertEquals(5, journal.size());
    }

    @Test
    void crashAfterCommitIntentRoutesToReviewNeverReplay() throws IOException {
        TradeEscrowStore records = new TradeEscrowStore(dir.resolve("escrows.txt"));
        TradeEscrowJournalStore journal =
                new TradeEscrowJournalStore(dir.resolve("escrow-journal.txt"));
        TradeEscrowCoordinator coordinator =
                new TradeEscrowCoordinator(records, journal);
        openAndConfirm(coordinator);
        // Simulate a crash inside beginCommit: intent journalled, record
        // projection never persisted.
        journal.append(TRADE, TradeEscrowJournal.Phase.COMMIT_INTENT, null, 1L, 1_300L);

        TradeEscrowCoordinator reopened = coordinator();
        TradeEscrowCoordinator.StartupReport report =
                reopened.reconcileOnStartup(1_400L);
        assertEquals(TradeEscrowRules.RecoveryAction.REVIEW_REQUIRED,
                report.actions().get(TRADE));
        assertEquals(TradeEscrowState.REVIEW_REQUIRED,
                new TradeEscrowStore(dir.resolve("escrows.txt"))
                        .find(TRADE).orElseThrow().state());
    }

    @Test
    void crashAfterSecondDeliveryJournalCatchesRecordUp() throws IOException {
        TradeEscrowStore records = new TradeEscrowStore(dir.resolve("escrows.txt"));
        TradeEscrowJournalStore journal =
                new TradeEscrowJournalStore(dir.resolve("escrow-journal.txt"));
        TradeEscrowCoordinator coordinator =
                new TradeEscrowCoordinator(records, journal);
        openAndConfirm(coordinator);
        coordinator.beginCommit(TRADE, 1, 2, 1_300L);
        coordinator.recordDelivery(TRADE, TradeEscrowRules.Side.A, 1_400L);
        // Second hand-off confirmed and journalled; record update lost.
        journal.append(TRADE, TradeEscrowJournal.Phase.DELIVERED,
                TradeEscrowRules.Side.B, 1L, 1_500L);

        TradeEscrowCoordinator reopened = coordinator();
        TradeEscrowCoordinator.StartupReport report =
                reopened.reconcileOnStartup(1_600L);
        assertEquals(TradeEscrowRules.RecoveryAction.NONE, report.actions().get(TRADE));
        assertEquals(TradeEscrowState.COMMITTED,
                new TradeEscrowStore(dir.resolve("escrows.txt"))
                        .find(TRADE).orElseThrow().state());
    }

    @Test
    void unjournalledRecordIsFlaggedForReview() throws IOException {
        new TradeEscrowStore(dir.resolve("escrows.txt")).insert(fresh());
        TradeEscrowCoordinator coordinator = coordinator();
        TradeEscrowCoordinator.StartupReport report =
                coordinator.reconcileOnStartup(1_100L);
        assertEquals(TradeEscrowRules.RecoveryAction.REVIEW_REQUIRED,
                report.actions().get(TRADE));
        assertEquals(TradeEscrowState.REVIEW_REQUIRED,
                new TradeEscrowStore(dir.resolve("escrows.txt"))
                        .find(TRADE).orElseThrow().state());
        assertEquals(1, report.divergences().size());
    }

    @Test
    void journalledTradeWithoutRecordIsReviewOnly() throws IOException {
        new TradeEscrowJournalStore(dir.resolve("escrow-journal.txt")).append(
                TRADE, TradeEscrowJournal.Phase.ESCROW_PERSISTED, null, 1L, 1_000L);
        TradeEscrowCoordinator coordinator = coordinator();
        TradeEscrowCoordinator.StartupReport report =
                coordinator.reconcileOnStartup(1_100L);
        assertEquals(TradeEscrowRules.RecoveryAction.REVIEW_REQUIRED,
                report.actions().get(TRADE));
        assertEquals(TradeEscrowJournalStore.DivergenceKind.MISSING_RECORD,
                report.divergences().get(0).kind());
        assertFalse(coordinator.mayRemoveFromInventory(TRADE));
    }
}
