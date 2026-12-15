package com.platinum.core.review;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.platinum.core.review.OperatorReviewQueue.Action;
import com.platinum.core.review.OperatorReviewQueue.Entry;
import com.platinum.core.review.OperatorReviewQueue.Severity;
import com.platinum.core.review.OperatorReviewQueue.Source;
import com.platinum.core.review.OperatorReviewResolution.Decision;
import com.platinum.core.review.OperatorReviewResolution.DecisionRequest;
import com.platinum.core.review.OperatorReviewResolution.Proposal;
import com.platinum.core.review.OperatorReviewResolution.ProposalKind;
import com.platinum.core.review.OperatorStartupReconciliation.PendingApplication;
import com.platinum.core.review.OperatorStartupReconciliation.Report;
import com.platinum.core.tombstone.recovery.RecoveryDeliveryCoordinator;
import com.platinum.core.tombstone.recovery.RecoveryJournalStore;
import com.platinum.core.tombstone.recovery.RecoveryReceiptStore;
import com.platinum.core.trade.escrow.TradeEscrowCoordinator;
import com.platinum.core.trade.escrow.TradeEscrowJournalStore;
import com.platinum.core.trade.escrow.TradeEscrowRecord;
import com.platinum.core.trade.escrow.TradeEscrowRules;
import com.platinum.core.trade.escrow.TradeEscrowStore;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Authored tests for the unified startup reconciliation pass. Pure Java
 * over the file stores; evidence level implemented (unverified) until
 * run on a Java 25 host (no JDK locally).
 */
class OperatorStartupReconciliationTest {

    private static final String HASH = "c".repeat(64);
    private static final UUID TRADE = id(51);
    private static final UUID PLAYER_A = id(52);
    private static final UUID PLAYER_B = id(53);
    private static final UUID PROPOSER = id(54);
    private static final UUID OPERATOR = id(55);
    private static final long NOW = 10_000L;

    @TempDir
    Path dir;

    private static UUID id(int n) {
        return UUID.fromString(String.format("00000000-0000-4000-8000-%012d", n));
    }

    private final AtomicInteger handOffs = new AtomicInteger();

    private record Rig(OperatorStartupReconciliation startup,
                       TradeEscrowCoordinator escrow,
                       OperatorReviewResolutionLedgerStore ledger) {
    }

    private Rig rig() throws IOException {
        RecoveryReceiptStore receipts =
                new RecoveryReceiptStore(dir.resolve("recovery-receipts.txt"));
        RecoveryDeliveryCoordinator recovery = new RecoveryDeliveryCoordinator(
                receipts, new RecoveryJournalStore(dir.resolve("recovery-journal.log")),
                receipt -> {
                    handOffs.incrementAndGet();
                    return RecoveryDeliveryCoordinator.HandOffOutcome.CONFIRMED;
                });
        TradeEscrowStore escrowStore = new TradeEscrowStore(dir.resolve("escrows.txt"));
        TradeEscrowCoordinator escrow = new TradeEscrowCoordinator(escrowStore,
                new TradeEscrowJournalStore(dir.resolve("escrow-journal.txt")));
        OperatorReviewResolutionLedgerStore ledger =
                new OperatorReviewResolutionLedgerStore(dir.resolve("ledger.txt"));
        return new Rig(new OperatorStartupReconciliation(
                recovery, receipts, escrow, escrowStore, ledger), escrow, ledger);
    }

    private static TradeEscrowRecord fresh() {
        return TradeEscrowRecord.open(TRADE, PLAYER_A, PLAYER_B, HASH, 2, HASH, 1, 1_000L);
    }

    private void approveResolution(Rig rig, UUID tradeId, String expectedState)
            throws IOException {
        Entry entry = new Entry(Source.TRADE_ESCROW, tradeId, Severity.AMBIGUOUS,
                expectedState, 1_000L, Action.HUMAN_REVIEW_ONLY);
        Proposal proposal = new Proposal(Source.TRADE_ESCROW, tradeId, expectedState,
                ProposalKind.RETURN_TO_OWNER_FROM_EVIDENCE, PROPOSER, HASH,
                "inspected the escrow journal and inventories", NOW - 1_000L);
        var outcome = rig.ledger().resolve(entry, proposal,
                new DecisionRequest(Decision.APPROVE, OPERATOR,
                        "evidence checked independently", NOW), NOW);
        assertTrue(outcome.coordinatorMustApply());
    }

    @Test
    void cleanStoresNeedNoAttentionAndNeverReplay() throws IOException {
        Report report = rig().startup().reconcileOnStartup(NOW);
        assertFalse(report.requiresOperatorAttention());
        assertFalse(report.mayAutoReplay());
        assertTrue(report.queue().isEmpty());
        assertTrue(report.awaitingHuman().isEmpty());
        assertTrue(report.pendingApplications().isEmpty());
        assertEquals(0, handOffs.get());
    }

    @Test
    void openEscrowIsReportedForReturnNeverAutoCommitted() throws IOException {
        Rig rig = rig();
        rig.escrow().openEscrow(fresh(), 1_000L);
        Report report = rig.startup().reconcileOnStartup(2_000L);
        assertEquals(TradeEscrowRules.RecoveryAction.RETURN_ESCROW_TO_OWNERS,
                report.escrowActions().get(TRADE));
        assertTrue(report.requiresOperatorAttention());
        assertTrue(report.queue().isEmpty()); // fresh OPEN is not stuck yet
        assertEquals(0, handOffs.get());
    }

    @Test
    void ambiguousEscrowAwaitsHumanThenBecomesPendingApplication()
            throws IOException {
        Rig rig = rig();
        rig.escrow().openEscrow(fresh(), 1_000L);
        rig.escrow().flagForReview(TRADE, 1_500L);
        Report before = rig.startup().reconcileOnStartup(2_000L);
        assertEquals(1, before.awaitingHuman().size());
        assertTrue(before.pendingApplications().isEmpty());

        approveResolution(rig, TRADE, "REVIEW_REQUIRED");
        Report after = rig.startup().reconcileOnStartup(NOW);
        assertTrue(after.awaitingHuman().isEmpty());
        assertEquals(1, after.pendingApplications().size());
        PendingApplication pending = after.pendingApplications().get(0);
        assertEquals(ProposalKind.RETURN_TO_OWNER_FROM_EVIDENCE, pending.kind());
        assertEquals(TRADE, pending.id());
        assertTrue(after.requiresOperatorAttention());
        assertFalse(after.mayAutoReplay());
        assertEquals(0, handOffs.get()); // recorded outcome only, no replay
    }

    @Test
    void orphanedResolutionIsFlaggedNeverAppliedBlindly() throws IOException {
        Rig rig = rig();
        approveResolution(rig, id(99), "REVIEW_REQUIRED"); // no such escrow
        Report report = rig.startup().reconcileOnStartup(NOW);
        assertEquals(1, report.orphanedResolutions().size());
        assertTrue(report.pendingApplications().isEmpty());
        assertTrue(report.requiresOperatorAttention());
    }

    @Test
    void resolutionAgainstMovedStateIsStaleNotPending() throws IOException {
        Rig rig = rig();
        rig.escrow().openEscrow(fresh(), 1_000L);
        rig.escrow().flagForReview(TRADE, 1_500L);
        // Approved against COMMITTING, but the record shows REVIEW_REQUIRED.
        approveResolution(rig, TRADE, "COMMITTING");
        Report report = rig.startup().reconcileOnStartup(NOW);
        assertEquals(1, report.staleResolutions().size());
        assertTrue(report.pendingApplications().isEmpty());
        assertTrue(report.requiresOperatorAttention());
    }

    @Test
    void reportInvariantsRejectReplayAndAttentionMismatch() throws IOException {
        var queue = OperatorReviewQueue.build(List.of(), List.of(), NOW);
        assertThrows(IllegalArgumentException.class, () -> new Report(
                0, List.of(), Map.of(), List.of(), queue, List.of(), List.of(),
                List.of(), List.of(), 0, false, true));
        assertThrows(IllegalArgumentException.class, () -> new Report(
                0, List.of(), Map.of(), List.of(), queue, List.of(), List.of(),
                List.of(), List.of(), 0, true, false));
        assertThrows(IllegalArgumentException.class, () -> new PendingApplication(
                Source.TRADE_ESCROW, TRADE, ProposalKind.REPLAY_HANDOFF,
                "REVIEW_REQUIRED", NOW));
        assertThrows(IllegalArgumentException.class,
                () -> rig().startup().reconcileOnStartup(-1L));
    }
}
