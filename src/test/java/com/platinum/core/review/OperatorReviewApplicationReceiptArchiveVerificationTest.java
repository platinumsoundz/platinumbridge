package com.platinum.core.review;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.platinum.core.review.OperatorReviewApplicationPlan.Step;
import com.platinum.core.review.OperatorReviewApplicationPlan.StepAction;
import com.platinum.core.review.OperatorReviewApplicationReceiptArchivePlan.Plan;
import com.platinum.core.review.OperatorReviewApplicationReceiptArchiveVerification.Result;
import com.platinum.core.review.OperatorReviewApplicationReceiptExport.Export;
import com.platinum.core.review.OperatorReviewApplicationVerification.Observation;
import com.platinum.core.review.OperatorReviewQueue.Source;
import com.platinum.core.review.OperatorReviewResolution.ProposalKind;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * Authored tests for the slice-21 post-archive verification prep.
 * Pure Java; evidence level implemented (unverified) until run on
 * a Java 25 host (no JDK locally).
 */
class OperatorReviewApplicationReceiptArchiveVerificationTest {

    private static final long HOUR = 60L * 60L * 1000L;
    private static final long DAY = 24L * HOUR;
    private static final long NOW = 90L * DAY;
    private static final long RETENTION = 30L * DAY;
    private static final UUID OPERATOR = UUID.fromString(
            "00000000-0000-4000-8000-000000000999");
    private static final UUID VERIFIER = UUID.fromString(
            "00000000-0000-4000-8000-000000000998");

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

    private static Result verify(OperatorReviewApplicationLedger ledger,
                                 Plan plan, List<String> archived) {
        return OperatorReviewApplicationReceiptArchiveVerification.verify(
                ledger.audit(), ledger.maxAuditEntries(), plan, archived,
                VERIFIER, plan.fingerprint());
    }

    @Test
    void exactArchiveVerifiesWithCountsAndInvariants() {
        var ledger = cleanLedger();
        Plan plan = planOf(ledger);
        Result result = verify(ledger, plan, plannedHashes(plan));
        assertTrue(result.verified());
        assertEquals(4, result.totalEntries());
        assertEquals(2, result.archivedCount());
        assertEquals(2, result.retainedCount());
        assertEquals(VERIFIER, result.operatorId());
        assertEquals(OPERATOR, result.planOperatorId());
        assertEquals(plan.headHash(), result.headHash());
        assertEquals(plan.fingerprint(), result.planFingerprint());
        assertTrue(result.humanReviewOnly());
        assertFalse(result.executesArchive());
        assertFalse(result.executesCompaction());
        assertFalse(result.deletesAnything());
        assertFalse(result.editsChainInPlace());
        assertFalse(result.mayAutoReplay());
        assertFalse(result.mayAutoRetry());
        assertFalse(result.mayAutoDelete());
        assertEquals(result.fingerprint(),
                verify(ledger, plan, plannedHashes(plan)).fingerprint());
    }

    @Test
    void emptyPlanVerifiesOnlyWithEmptyArchive() {
        var ledger = new OperatorReviewApplicationLedger();
        ledger.recordVerification(step(1, NOW - HOUR),
                observed(1, "COMMITTED", false, NOW), NOW);
        Plan plan = planOf(ledger);
        assertTrue(plan.emptyPlan());
        Result result = verify(ledger, plan, List.of());
        assertTrue(result.verified());
        assertEquals(0, result.archivedCount());
        assertEquals(1, result.retainedCount());
        assertTrue(result.lines().stream()
                .anyMatch(line -> line.startsWith("empty archive plan")));
        // Archiving the receipt against an empty plan fails closed.
        assertThrows(IllegalArgumentException.class, () ->
                verify(ledger, plan,
                        List.of(ledger.audit().get(0).hash())));
    }

    @Test
    void receiptInArchivedSetFailsClosed() {
        var ledger = cleanLedger();
        Plan plan = planOf(ledger);
        String receiptHash = ledger.audit().get(2).hash();
        assertThrows(IllegalArgumentException.class, () ->
                verify(ledger, plan,
                        List.of(plannedHashes(plan).get(0), receiptHash)));
    }

    @Test
    void missingExtraDuplicateOrUnknownHashesFailClosed() {
        var ledger = cleanLedger();
        Plan plan = planOf(ledger);
        List<String> hashes = plannedHashes(plan);
        assertThrows(IllegalArgumentException.class, () ->
                verify(ledger, plan, List.of(hashes.get(0))));
        assertThrows(IllegalArgumentException.class, () ->
                verify(ledger, plan, List.of(hashes.get(0),
                        hashes.get(1), hashes.get(1))));
        assertThrows(IllegalArgumentException.class, () ->
                verify(ledger, plan,
                        List.of(hashes.get(0), hashes.get(0))));
        assertThrows(IllegalArgumentException.class, () ->
                verify(ledger, plan,
                        List.of(hashes.get(0), "f".repeat(64))));
        assertThrows(IllegalArgumentException.class, () ->
                verify(ledger, plan,
                        List.of(hashes.get(0), "not-a-hash")));
    }

    @Test
    void stalePlanOrConfirmMismatchFailsClosed() {
        var ledger = cleanLedger();
        Plan plan = planOf(ledger);
        assertThrows(IllegalArgumentException.class, () ->
                OperatorReviewApplicationReceiptArchiveVerification
                        .verify(ledger.audit(), ledger.maxAuditEntries(),
                                plan, plannedHashes(plan), VERIFIER,
                                "0".repeat(64)));
        // Ledger moved on after the plan: head/total no longer match.
        ledger.recordVerification(step(3, NOW - HOUR),
                observed(3, "COMMITTED", false, NOW), NOW);
        assertThrows(IllegalArgumentException.class, () ->
                verify(ledger, plan, plannedHashes(plan)));
    }

    @Test
    void missingOperatorFailsClosed() {
        var ledger = cleanLedger();
        Plan plan = planOf(ledger);
        assertThrows(IllegalArgumentException.class, () ->
                OperatorReviewApplicationReceiptArchiveVerification
                        .verify(ledger.audit(), ledger.maxAuditEntries(),
                                plan, plannedHashes(plan), null,
                                plan.fingerprint()));
        assertThrows(IllegalArgumentException.class, () ->
                OperatorReviewApplicationReceiptArchiveVerification
                        .verify(ledger.audit(), ledger.maxAuditEntries(),
                                plan, plannedHashes(plan),
                                new UUID(0L, 0L), plan.fingerprint()));
    }

    @Test
    void forgedResultInvariantsAreEnforced() {
        var ledger = cleanLedger();
        Plan plan = planOf(ledger);
        Result result = verify(ledger, plan, plannedHashes(plan));
        assertThrows(IllegalArgumentException.class, () ->
                new Result(result.lines(), 4, 2, 2, VERIFIER, OPERATOR,
                        result.headHash(), result.planFingerprint(),
                        result.fingerprint(), true, true,
                        false, false, false, false,
                        false, false, true));
        assertThrows(IllegalArgumentException.class, () ->
                new Result(result.lines(), 4, 2, 1, VERIFIER, OPERATOR,
                        result.headHash(), result.planFingerprint(),
                        result.fingerprint(), true, true,
                        false, false, false, false,
                        false, false, false));
    }
}
