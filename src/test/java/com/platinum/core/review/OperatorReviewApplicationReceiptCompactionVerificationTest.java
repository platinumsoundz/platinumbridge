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
import com.platinum.core.review.OperatorReviewApplicationReceiptCompactionVerification.Verification;
import com.platinum.core.review.OperatorReviewApplicationReceiptExport.Export;
import com.platinum.core.review.OperatorReviewApplicationVerification.Observation;
import com.platinum.core.review.OperatorReviewQueue.Source;
import com.platinum.core.review.OperatorReviewResolution.ProposalKind;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * Authored tests for the slice-23 compaction verification prep.
 * Pure Java; evidence level implemented (unverified) until run on
 * a Java 25 host (no JDK locally).
 */
class OperatorReviewApplicationReceiptCompactionVerificationTest {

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
    private static final UUID RETIRER = UUID.fromString(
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

    private static CompactionPlan prepare(
            OperatorReviewApplicationLedger ledger, Plan plan,
            Result verification, List<String> archived) {
        return OperatorReviewApplicationReceiptCompactionPlan.prepare(
                ledger.audit(), ledger.maxAuditEntries(), plan,
                verification, archived, COMPACTOR,
                verification.fingerprint());
    }


    private static List<String> retainedHashes(
            OperatorReviewApplicationLedger ledger, Plan plan) {
        var archived = new java.util.HashSet<>(plannedHashes(plan));
        return ledger.audit().stream().map(e -> e.hash())
                .filter(h -> !archived.contains(h)).toList();
    }

    private static Verification verify(
            OperatorReviewApplicationLedger ledger, Plan plan,
            Result verification, CompactionPlan compaction,
            List<String> segment, String genesis) {
        return OperatorReviewApplicationReceiptCompactionVerification
                .verify(ledger.audit(), ledger.maxAuditEntries(), plan,
                        verification, plannedHashes(plan), compaction,
                        segment, genesis, RETIRER,
                        compaction.fingerprint());
    }

    @Test
    void exactSegmentVerifiesWithInvariants() {
        var ledger = cleanLedger();
        Plan plan = planOf(ledger);
        Result verification = verificationOf(ledger, plan);
        CompactionPlan compaction = prepare(ledger, plan, verification,
                plannedHashes(plan));
        Verification result = verify(ledger, plan, verification,
                compaction, retainedHashes(ledger, plan),
                compaction.newSegmentGenesisHash());
        assertFalse(result.emptyPlan());
        assertEquals(4, result.totalEntries());
        assertEquals(2, result.archivedCount());
        assertEquals(2, result.retainedCount());
        assertEquals(RETIRER, result.operatorId());
        assertEquals(COMPACTOR, result.compactorId());
        assertEquals(compaction.fingerprint(),
                result.compactionFingerprint());
        assertTrue(result.humanReviewOnly());
        assertFalse(result.executesCompaction());
        assertFalse(result.deletesAnything());
        assertFalse(result.retiresOldSegment());
        assertFalse(result.editsChainInPlace());
        assertFalse(result.mayAutoReplay());
        assertFalse(result.mayAutoRetry());
        assertFalse(result.mayAutoDelete());
        assertFalse(result.mayAutoRetire());
    }

    @Test
    void segmentDriftFailsClosed() {
        var ledger = cleanLedger();
        Plan plan = planOf(ledger);
        Result verification = verificationOf(ledger, plan);
        CompactionPlan compaction = prepare(ledger, plan, verification,
                plannedHashes(plan));
        List<String> retained = retainedHashes(ledger, plan);
        String genesis = compaction.newSegmentGenesisHash();
        // Reordered, missing, extra (archived smuggled back).
        assertThrows(IllegalArgumentException.class, () -> verify(
                ledger, plan, verification, compaction,
                List.of(retained.get(1), retained.get(0)), genesis));
        assertThrows(IllegalArgumentException.class, () -> verify(
                ledger, plan, verification, compaction,
                List.of(retained.get(0)), genesis));
        assertThrows(IllegalArgumentException.class, () -> verify(
                ledger, plan, verification, compaction,
                List.of(retained.get(0), retained.get(1),
                        plannedHashes(plan).get(0)), genesis));
    }

    @Test
    void wrongGenesisOrConfirmFailsClosed() {
        var ledger = cleanLedger();
        Plan plan = planOf(ledger);
        Result verification = verificationOf(ledger, plan);
        CompactionPlan compaction = prepare(ledger, plan, verification,
                plannedHashes(plan));
        assertThrows(IllegalArgumentException.class, () -> verify(
                ledger, plan, verification, compaction,
                retainedHashes(ledger, plan), "0".repeat(64)));
        assertThrows(IllegalArgumentException.class, () ->
                OperatorReviewApplicationReceiptCompactionVerification
                        .verify(ledger.audit(),
                                ledger.maxAuditEntries(), plan,
                                verification, plannedHashes(plan),
                                compaction,
                                retainedHashes(ledger, plan),
                                compaction.newSegmentGenesisHash(),
                                RETIRER, "0".repeat(64)));
    }

    @Test
    void stalePlanAfterLedgerMovesOnFailsClosed() {
        var ledger = cleanLedger();
        Plan plan = planOf(ledger);
        Result verification = verificationOf(ledger, plan);
        CompactionPlan compaction = prepare(ledger, plan, verification,
                plannedHashes(plan));
        List<String> retained = retainedHashes(ledger, plan);
        ledger.recordVerification(step(3, NOW - HOUR),
                observed(3, "COMMITTED", false, NOW), NOW);
        assertThrows(IllegalArgumentException.class, () -> verify(
                ledger, plan, verification, compaction, retained,
                compaction.newSegmentGenesisHash()));
    }

    @Test
    void emptyPlanVerifiesOnlyUnchangedAudit() {
        var ledger = new OperatorReviewApplicationLedger();
        ledger.recordVerification(step(1, NOW - HOUR),
                observed(1, "COMMITTED", false, NOW), NOW);
        Plan plan = planOf(ledger);
        Result verification = verificationOf(ledger, plan);
        CompactionPlan compaction = prepare(ledger, plan, verification,
                List.of());
        Verification result = OperatorReviewApplicationReceiptCompactionVerification
                .verify(ledger.audit(), ledger.maxAuditEntries(), plan,
                        verification, List.of(), compaction,
                        List.of(ledger.audit().get(0).hash()),
                        compaction.headHash(), RETIRER,
                        compaction.fingerprint());
        assertTrue(result.emptyPlan());
        assertEquals(result.headHash(),
                result.newSegmentGenesisHash());
    }

    @Test
    void missingOperatorAndForgedInvariantsFailClosed() {
        var ledger = cleanLedger();
        Plan plan = planOf(ledger);
        Result verification = verificationOf(ledger, plan);
        CompactionPlan compaction = prepare(ledger, plan, verification,
                plannedHashes(plan));
        assertThrows(IllegalArgumentException.class, () ->
                OperatorReviewApplicationReceiptCompactionVerification
                        .verify(ledger.audit(),
                                ledger.maxAuditEntries(), plan,
                                verification, plannedHashes(plan),
                                compaction,
                                retainedHashes(ledger, plan),
                                compaction.newSegmentGenesisHash(),
                                new UUID(0L, 0L),
                                compaction.fingerprint()));
        Verification result = verify(ledger, plan, verification,
                compaction, retainedHashes(ledger, plan),
                compaction.newSegmentGenesisHash());
        assertThrows(IllegalArgumentException.class, () ->
                new Verification(result.lines(), 4, 2, 2, RETIRER,
                        COMPACTOR, result.headHash(),
                        result.compactionFingerprint(),
                        result.newSegmentGenesisHash(),
                        result.fingerprint(), false, true,
                        false, false, true, false,
                        false, false, false, false));
    }
}
