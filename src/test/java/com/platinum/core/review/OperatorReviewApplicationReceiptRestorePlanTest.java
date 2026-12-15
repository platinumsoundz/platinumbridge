package com.platinum.core.review;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.platinum.core.review.OperatorReviewApplicationLedger.Status;
import com.platinum.core.review.OperatorReviewApplicationPlan.Step;
import com.platinum.core.review.OperatorReviewApplicationPlan.StepAction;
import com.platinum.core.review.OperatorReviewApplicationReceiptArchivePlan.Plan;
import com.platinum.core.review.OperatorReviewApplicationReceiptArchiveVerification.Result;
import com.platinum.core.review.OperatorReviewApplicationReceiptCompactionPlan.CompactionPlan;
import com.platinum.core.review.OperatorReviewApplicationReceiptExport.Export;
import com.platinum.core.review.OperatorReviewApplicationReceiptRestorePlan.RestorePlan;
import com.platinum.core.review.OperatorReviewApplicationVerification.Observation;
import com.platinum.core.review.OperatorReviewQueue.Source;
import com.platinum.core.review.OperatorReviewResolution.ProposalKind;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * Authored tests for the slice-23 restore-plan dry run.
 * Pure Java; evidence level implemented (unverified) until run on
 * a Java 25 host (no JDK locally).
 */
class OperatorReviewApplicationReceiptRestorePlanTest {

    private static final long HOUR = 60L * 60L * 1000L;
    private static final long DAY = 24L * HOUR;
    private static final long NOW = 90L * DAY;
    private static final long RETENTION = 30L * DAY;
    private static final UUID OPERATOR = UUID.fromString(
            "00000000-0000-4000-8000-000000000999");
    private static final UUID VERIFIER = UUID.fromString(
            "00000000-0000-4000-8000-000000000998");
    private static final UUID COMPACTOR = UUID.fromString(
            "00000000-0000-4000-8000-000000000997");
    private static final UUID RESTORER = UUID.fromString(
            "00000000-0000-4000-8000-000000000996");

    private static UUID id(int n) {
        return UUID.fromString(
                String.format("00000000-0000-4000-8000-%012d", n));
    }

    private static Step step(int n, long approvedAt) {
        return new Step(Source.TRADE_ESCROW, id(n),
                ProposalKind.CONFIRM_APPLIED_FROM_EVIDENCE, "COMMITTING",
                approvedAt, false,
                StepAction.RECORD_DECIDED_OUTCOME_ONLY, false);
    }

    private static Observation observed(int n, String state,
                                        boolean stillQueued, long at) {
        return new Observation(Source.TRADE_ESCROW, id(n), state,
                stillQueued, at);
    }

    /** Two old stuck-then-receipted records; nothing unresolved. */
    private static OperatorReviewApplicationLedger cleanLedger() {
        var ledger = new OperatorReviewApplicationLedger();
        for (int n = 1; n <= 2; n++) {
            ledger.recordVerification(step(n, NOW - 40L * DAY),
                    observed(n, "COMMITTING", true, NOW - 40L * DAY),
                    NOW - 40L * DAY);
        }
        for (int n = 1; n <= 2; n++) {
            ledger.recordVerification(step(n, NOW - 40L * DAY),
                    observed(n, "COMMITTED", false, NOW - 39L * DAY),
                    NOW - 39L * DAY);
        }
        return ledger;
    }

    private static Plan planOf(OperatorReviewApplicationLedger ledger) {
        Export export = OperatorReviewApplicationReceiptExport.summarize(
                ledger.audit(), ledger.maxAuditEntries(), NOW, RETENTION);
        return OperatorReviewApplicationReceiptArchivePlan.prepare(
                ledger.audit(), ledger.maxAuditEntries(), export, NOW,
                RETENTION, OPERATOR, export.fingerprint(),
                export.headHash());
    }

    private static List<String> plannedHashes(Plan plan) {
        return plan.steps().stream()
                .map(step -> step.entryHash()).toList();
    }

    private static Result verificationOf(
            OperatorReviewApplicationLedger ledger, Plan plan) {
        return OperatorReviewApplicationReceiptArchiveVerification.verify(
                ledger.audit(), ledger.maxAuditEntries(), plan,
                plannedHashes(plan), VERIFIER, plan.fingerprint());
    }

    private static CompactionPlan compactionOf(
            OperatorReviewApplicationLedger ledger, Plan plan,
            Result verification, List<String> archived) {
        return OperatorReviewApplicationReceiptCompactionPlan.prepare(
                ledger.audit(), ledger.maxAuditEntries(), plan,
                verification, archived, COMPACTOR,
                verification.fingerprint());
    }

    private static RestorePlan dryRun(
            OperatorReviewApplicationLedger ledger, Plan plan,
            Result verification, CompactionPlan compaction,
            List<String> archived) {
        return OperatorReviewApplicationReceiptRestorePlan.dryRun(
                ledger.audit(), ledger.maxAuditEntries(), plan,
                verification, compaction, archived, RESTORER,
                compaction.fingerprint());
    }

    @Test
    void verifiedCompactionDryRunsRestoreWithInvariants() {
        var ledger = cleanLedger();
        Plan plan = planOf(ledger);
        Result verification = verificationOf(ledger, plan);
        CompactionPlan compaction = compactionOf(ledger, plan,
                verification, plannedHashes(plan));
        RestorePlan restore = dryRun(ledger, plan, verification,
                compaction, plannedHashes(plan));
        assertFalse(restore.emptyPlan());
        assertEquals(4, restore.totalEntries());
        assertEquals(2, restore.archivedCount());
        assertEquals(2, restore.retainedCount());
        assertEquals(0, restore.omittedCount());
        assertEquals(RESTORER, restore.operatorId());
        assertEquals(COMPACTOR, restore.compactorId());
        assertEquals(compaction.headHash(), restore.headHash());
        assertEquals(compaction.headHash(), restore.restoredHeadHash());
        assertEquals(compaction.fingerprint(),
                restore.compactionFingerprint());
        // Restore steps are the two archived not-closed entries,
        // in original order; receipts are never restore steps.
        assertEquals(2, restore.steps().size());
        assertEquals(ledger.audit().get(0).hash(),
                restore.steps().get(0).entryHash());
        assertEquals(ledger.audit().get(1).hash(),
                restore.steps().get(1).entryHash());
        assertTrue(restore.steps().stream().noneMatch(
                step -> step.status() == Status.RECEIPT_RECORDED));
        assertEquals(restore.fingerprint(),
                dryRun(ledger, plan, verification, compaction,
                        plannedHashes(plan)).fingerprint());
        assertTrue(restore.dryRunOnly());
        assertTrue(restore.humanReviewOnly());
        assertFalse(restore.executesRestore());
        assertFalse(restore.writesAnything());
        assertFalse(restore.deletesAnything());
        assertFalse(restore.editsChainInPlace());
        assertFalse(restore.mayAutoReplay());
        assertFalse(restore.mayAutoRetry());
        assertFalse(restore.mayAutoDelete());
    }

    @Test
    void emptyArchiveNeedsNoRestore() {
        var ledger = new OperatorReviewApplicationLedger();
        ledger.recordVerification(step(1, NOW - HOUR),
                observed(1, "COMMITTED", false, NOW), NOW);
        Plan plan = planOf(ledger);
        Result verification = verificationOf(ledger, plan);
        CompactionPlan compaction = compactionOf(ledger, plan,
                verification, List.of());
        RestorePlan restore = dryRun(ledger, plan, verification,
                compaction, List.of());
        assertTrue(restore.emptyPlan());
        assertEquals(0, restore.archivedCount());
        assertEquals(1, restore.retainedCount());
        assertEquals(restore.headHash(), restore.restoredHeadHash());
        assertTrue(restore.lines().stream()
                .anyMatch(line -> line.startsWith(
                        "empty restore plan")));
    }

    @Test
    void staleCompactionOrConfirmMismatchFailsClosed() {
        var ledger = cleanLedger();
        Plan plan = planOf(ledger);
        Result verification = verificationOf(ledger, plan);
        CompactionPlan compaction = compactionOf(ledger, plan,
                verification, plannedHashes(plan));
        assertThrows(IllegalArgumentException.class, () ->
                OperatorReviewApplicationReceiptRestorePlan.dryRun(
                        ledger.audit(), ledger.maxAuditEntries(), plan,
                        verification, compaction, plannedHashes(plan),
                        RESTORER, "0".repeat(64)));
        // Ledger moved on after compaction: re-derivation throws.
        ledger.recordVerification(step(3, NOW - HOUR),
                observed(3, "COMMITTED", false, NOW), NOW);
        assertThrows(IllegalArgumentException.class, () ->
                dryRun(ledger, plan, verification, compaction,
                        plannedHashes(plan)));
    }

    @Test
    void archivedSetDriftFailsClosed() {
        var ledger = cleanLedger();
        Plan plan = planOf(ledger);
        Result verification = verificationOf(ledger, plan);
        CompactionPlan compaction = compactionOf(ledger, plan,
                verification, plannedHashes(plan));
        List<String> hashes = plannedHashes(plan);
        // Missing, duplicated, and receipt-as-archived all fail.
        assertThrows(IllegalArgumentException.class, () ->
                dryRun(ledger, plan, verification, compaction,
                        List.of(hashes.get(0))));
        assertThrows(IllegalArgumentException.class, () ->
                dryRun(ledger, plan, verification, compaction,
                        List.of(hashes.get(0), hashes.get(0),
                                hashes.get(1))));
        assertThrows(IllegalArgumentException.class, () ->
                dryRun(ledger, plan, verification, compaction,
                        List.of(hashes.get(0),
                                ledger.audit().get(2).hash())));
    }

    @Test
    void forgedCompactionFingerprintFailsClosed() {
        var ledger = cleanLedger();
        Plan plan = planOf(ledger);
        Result verification = verificationOf(ledger, plan);
        CompactionPlan compaction = compactionOf(ledger, plan,
                verification, plannedHashes(plan));
        CompactionPlan forged = new CompactionPlan(compaction.lines(),
                compaction.steps(), compaction.totalEntries(),
                compaction.archivedCount(), compaction.retainedCount(),
                compaction.omittedCount(), COMPACTOR, VERIFIER,
                compaction.headHash(), compaction.planFingerprint(),
                compaction.verificationFingerprint(),
                compaction.newSegmentGenesisHash(), "f".repeat(64),
                false, true, false, false, false, false,
                false, false, false);
        assertThrows(IllegalArgumentException.class, () ->
                OperatorReviewApplicationReceiptRestorePlan.dryRun(
                        ledger.audit(), ledger.maxAuditEntries(), plan,
                        verification, forged, plannedHashes(plan),
                        RESTORER, forged.fingerprint()));
    }

    @Test
    void missingOperatorFailsClosed() {
        var ledger = cleanLedger();
        Plan plan = planOf(ledger);
        Result verification = verificationOf(ledger, plan);
        CompactionPlan compaction = compactionOf(ledger, plan,
                verification, plannedHashes(plan));
        assertThrows(IllegalArgumentException.class, () ->
                OperatorReviewApplicationReceiptRestorePlan.dryRun(
                        ledger.audit(), ledger.maxAuditEntries(), plan,
                        verification, compaction, plannedHashes(plan),
                        null, compaction.fingerprint()));
        assertThrows(IllegalArgumentException.class, () ->
                OperatorReviewApplicationReceiptRestorePlan.dryRun(
                        ledger.audit(), ledger.maxAuditEntries(), plan,
                        verification, compaction, plannedHashes(plan),
                        new UUID(0L, 0L), compaction.fingerprint()));
    }

    @Test
    void forgedPlanInvariantsAreEnforced() {
        var ledger = cleanLedger();
        Plan plan = planOf(ledger);
        Result verification = verificationOf(ledger, plan);
        CompactionPlan compaction = compactionOf(ledger, plan,
                verification, plannedHashes(plan));
        RestorePlan restore = dryRun(ledger, plan, verification,
                compaction, plannedHashes(plan));
        // executesRestore=true is refused by the record itself.
        assertThrows(IllegalArgumentException.class, () ->
                new RestorePlan(restore.lines(), restore.steps(), 4, 2,
                        2, 0, RESTORER, COMPACTOR, restore.headHash(),
                        restore.compactionFingerprint(),
                        restore.restoredHeadHash(),
                        restore.fingerprint(), false, true, true,
                        true, false, false, false,
                        false, false, false));
        // Counts that do not add up are refused.
        assertThrows(IllegalArgumentException.class, () ->
                new RestorePlan(restore.lines(), restore.steps(), 4, 2,
                        1, 0, RESTORER, COMPACTOR, restore.headHash(),
                        restore.compactionFingerprint(),
                        restore.restoredHeadHash(),
                        restore.fingerprint(), false, true, true,
                        false, false, false, false,
                        false, false, false));
        // A restored head that differs from the pre-archive head
        // is refused.
        assertThrows(IllegalArgumentException.class, () ->
                new RestorePlan(restore.lines(), restore.steps(), 4, 2,
                        2, 0, RESTORER, COMPACTOR, restore.headHash(),
                        restore.compactionFingerprint(),
                        "a".repeat(64), restore.fingerprint(), false,
                        true, true, false, false, false, false,
                        false, false, false));
    }
}
