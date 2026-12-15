package com.platinum.core.review;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.platinum.core.review.OperatorReviewApplicationLedger.Status;
import com.platinum.core.review.OperatorReviewApplicationPlan.Step;
import com.platinum.core.review.OperatorReviewApplicationPlan.StepAction;
import com.platinum.core.review.OperatorReviewApplicationReceiptArchivePlan.Plan;
import com.platinum.core.review.OperatorReviewApplicationReceiptArchiveVerification.Result;
import com.platinum.core.review.OperatorReviewApplicationReceiptCompactionPlan.CompactionPlan;
import com.platinum.core.review.OperatorReviewApplicationReceiptExport.Export;
import com.platinum.core.review.OperatorReviewApplicationVerification.Observation;
import com.platinum.core.review.OperatorReviewQueue.Source;
import com.platinum.core.review.OperatorReviewResolution.ProposalKind;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * Authored tests for the slice-22 compaction plan prep.
 * Pure Java; evidence level implemented (unverified) until run on
 * a Java 25 host (no JDK locally).
 */
class OperatorReviewApplicationReceiptCompactionPlanTest {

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

    private static CompactionPlan prepare(
            OperatorReviewApplicationLedger ledger, Plan plan,
            Result verification, List<String> archived) {
        return OperatorReviewApplicationReceiptCompactionPlan.prepare(
                ledger.audit(), ledger.maxAuditEntries(), plan,
                verification, archived, COMPACTOR,
                verification.fingerprint());
    }

    @Test
    void verifiedArchivePlansRetainedSegmentWithInvariants() {
        var ledger = cleanLedger();
        Plan plan = planOf(ledger);
        Result verification = verificationOf(ledger, plan);
        CompactionPlan compaction = prepare(ledger, plan, verification,
                plannedHashes(plan));
        assertFalse(compaction.emptyPlan());
        assertEquals(4, compaction.totalEntries());
        assertEquals(2, compaction.archivedCount());
        assertEquals(2, compaction.retainedCount());
        assertEquals(0, compaction.omittedCount());
        assertEquals(COMPACTOR, compaction.operatorId());
        assertEquals(VERIFIER, compaction.verifierId());
        assertEquals(plan.headHash(), compaction.headHash());
        assertEquals(plan.fingerprint(), compaction.planFingerprint());
        assertEquals(verification.fingerprint(),
                compaction.verificationFingerprint());
        // Retained steps are exactly the two receipts, in order.
        assertEquals(2, compaction.steps().size());
        assertTrue(compaction.steps().stream().allMatch(
                step -> step.status() == Status.RECEIPT_RECORDED));
        assertEquals(ledger.audit().get(2).hash(),
                compaction.steps().get(0).entryHash());
        assertEquals(ledger.audit().get(3).hash(),
                compaction.steps().get(1).entryHash());
        // Genesis is a fresh chained hash, deterministic per plan.
        assertNotEquals(compaction.headHash(),
                compaction.newSegmentGenesisHash());
        assertEquals(compaction.newSegmentGenesisHash(),
                prepare(ledger, plan, verification,
                        plannedHashes(plan)).newSegmentGenesisHash());
        assertEquals(compaction.fingerprint(),
                prepare(ledger, plan, verification,
                        plannedHashes(plan)).fingerprint());
        assertTrue(compaction.humanReviewOnly());
        assertFalse(compaction.executesArchive());
        assertFalse(compaction.executesCompaction());
        assertFalse(compaction.deletesAnything());
        assertFalse(compaction.editsChainInPlace());
        assertFalse(compaction.mayAutoReplay());
        assertFalse(compaction.mayAutoRetry());
        assertFalse(compaction.mayAutoDelete());
    }

    @Test
    void emptyArchiveNeedsNoCompaction() {
        var ledger = new OperatorReviewApplicationLedger();
        ledger.recordVerification(step(1, NOW - HOUR),
                observed(1, "COMMITTED", false, NOW), NOW);
        Plan plan = planOf(ledger);
        Result verification = verificationOf(ledger, plan);
        CompactionPlan compaction = prepare(ledger, plan, verification,
                List.of());
        assertTrue(compaction.emptyPlan());
        assertEquals(0, compaction.archivedCount());
        assertEquals(1, compaction.retainedCount());
        assertEquals(compaction.headHash(),
                compaction.newSegmentGenesisHash());
        assertTrue(compaction.lines().stream()
                .anyMatch(line -> line.startsWith(
                        "empty compaction plan")));
    }

    @Test
    void staleVerificationOrConfirmMismatchFailsClosed() {
        var ledger = cleanLedger();
        Plan plan = planOf(ledger);
        Result verification = verificationOf(ledger, plan);
        assertThrows(IllegalArgumentException.class, () ->
                OperatorReviewApplicationReceiptCompactionPlan.prepare(
                        ledger.audit(), ledger.maxAuditEntries(), plan,
                        verification, plannedHashes(plan), COMPACTOR,
                        "0".repeat(64)));
        // Ledger moved on after verification: re-derivation throws.
        ledger.recordVerification(step(3, NOW - HOUR),
                observed(3, "COMMITTED", false, NOW), NOW);
        assertThrows(IllegalArgumentException.class, () ->
                prepare(ledger, plan, verification,
                        plannedHashes(plan)));
    }

    @Test
    void archivedSetDriftFailsClosed() {
        var ledger = cleanLedger();
        Plan plan = planOf(ledger);
        Result verification = verificationOf(ledger, plan);
        List<String> hashes = plannedHashes(plan);
        // Missing one archived entry, and receipt-as-archived.
        assertThrows(IllegalArgumentException.class, () ->
                prepare(ledger, plan, verification,
                        List.of(hashes.get(0))));
        assertThrows(IllegalArgumentException.class, () ->
                prepare(ledger, plan, verification,
                        List.of(hashes.get(0),
                                ledger.audit().get(2).hash())));
    }

    @Test
    void forgedVerificationFingerprintFailsClosed() {
        var ledger = cleanLedger();
        Plan plan = planOf(ledger);
        Result verification = verificationOf(ledger, plan);
        Result forged = new Result(verification.lines(),
                verification.totalEntries(),
                verification.archivedCount(),
                verification.retainedCount(), VERIFIER, OPERATOR,
                verification.headHash(),
                verification.planFingerprint(), "f".repeat(64),
                true, true, false, false, false, false,
                false, false, false);
        assertThrows(IllegalArgumentException.class, () ->
                OperatorReviewApplicationReceiptCompactionPlan.prepare(
                        ledger.audit(), ledger.maxAuditEntries(), plan,
                        forged, plannedHashes(plan), COMPACTOR,
                        forged.fingerprint()));
    }

    @Test
    void missingOperatorFailsClosed() {
        var ledger = cleanLedger();
        Plan plan = planOf(ledger);
        Result verification = verificationOf(ledger, plan);
        assertThrows(IllegalArgumentException.class, () ->
                OperatorReviewApplicationReceiptCompactionPlan.prepare(
                        ledger.audit(), ledger.maxAuditEntries(), plan,
                        verification, plannedHashes(plan), null,
                        verification.fingerprint()));
        assertThrows(IllegalArgumentException.class, () ->
                OperatorReviewApplicationReceiptCompactionPlan.prepare(
                        ledger.audit(), ledger.maxAuditEntries(), plan,
                        verification, plannedHashes(plan),
                        new UUID(0L, 0L), verification.fingerprint()));
    }

    @Test
    void forgedPlanInvariantsAreEnforced() {
        var ledger = cleanLedger();
        Plan plan = planOf(ledger);
        Result verification = verificationOf(ledger, plan);
        CompactionPlan compaction = prepare(ledger, plan, verification,
                plannedHashes(plan));
        assertThrows(IllegalArgumentException.class, () ->
                new CompactionPlan(compaction.lines(),
                        compaction.steps(), 4, 2, 2, 0, COMPACTOR,
                        VERIFIER, compaction.headHash(),
                        compaction.planFingerprint(),
                        compaction.verificationFingerprint(),
                        compaction.newSegmentGenesisHash(),
                        compaction.fingerprint(), false, true,
                        false, true, false, false,
                        false, false, false));
        assertThrows(IllegalArgumentException.class, () ->
                new CompactionPlan(compaction.lines(),
                        compaction.steps(), 4, 2, 1, 0, COMPACTOR,
                        VERIFIER, compaction.headHash(),
                        compaction.planFingerprint(),
                        compaction.verificationFingerprint(),
                        compaction.newSegmentGenesisHash(),
                        compaction.fingerprint(), false, true,
                        false, false, false, false,
                        false, false, false));
    }
}
