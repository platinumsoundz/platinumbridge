package com.platinum.core.review;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.platinum.core.review.OperatorReviewApplicationPlan.Step;
import com.platinum.core.review.OperatorReviewApplicationPlan.StepAction;
import com.platinum.core.review.OperatorReviewApplicationReceiptArchivePlan.Plan;
import com.platinum.core.review.OperatorReviewApplicationReceiptExport.Export;
import com.platinum.core.review.OperatorReviewApplicationVerification.Observation;
import com.platinum.core.review.OperatorReviewQueue.Source;
import com.platinum.core.review.OperatorReviewResolution.ProposalKind;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * Authored tests for the slice-20 verified archive/compaction plan
 * prep. Pure Java; evidence level implemented (unverified) until
 * run on a Java 25 host (no JDK locally).
 */
class OperatorReviewApplicationReceiptArchivePlanTest {

    private static final long HOUR = 60L * 60L * 1000L;
    private static final long DAY = 24L * HOUR;
    private static final long NOW = 90L * DAY;
    private static final long RETENTION = 30L * DAY;
    private static final UUID OPERATOR = UUID.fromString(
            "00000000-0000-4000-8000-000000000999");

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

    private static Export exportOf(
            OperatorReviewApplicationLedger ledger) {
        return OperatorReviewApplicationReceiptExport.summarize(
                ledger.audit(), ledger.maxAuditEntries(), NOW,
                RETENTION);
    }

    private static Plan prepare(
            OperatorReviewApplicationLedger ledger, Export export) {
        return OperatorReviewApplicationReceiptArchivePlan.prepare(
                ledger.audit(), ledger.maxAuditEntries(), export, NOW,
                RETENTION, OPERATOR, export.fingerprint(),
                export.headHash());
    }

    @Test
    void planListsExactlySupersededOldNotClosedEntries() {
        var ledger = cleanLedger();
        Export export = exportOf(ledger);
        Plan plan = prepare(ledger, export);
        assertEquals(4, plan.totalEntries());
        assertEquals(2, plan.eligibleCount());
        assertEquals(2, plan.retainedCount());
        assertEquals(0, plan.omittedCount());
        assertFalse(plan.emptyPlan());
        assertEquals(1L, plan.steps().get(0).seq());
        assertEquals(2L, plan.steps().get(1).seq());
        assertEquals(3L, plan.steps().get(0).supersedingReceiptSeq());
        assertEquals(4L, plan.steps().get(1).supersedingReceiptSeq());
        assertTrue(plan.steps().stream().allMatch(step ->
                step.action() == OperatorReviewApplicationReceiptArchivePlan
                        .StepAction.ARCHIVE_THEN_COMPACT));
        assertEquals(OPERATOR, plan.operatorId());
        assertEquals(export.headHash(), plan.headHash());
        assertEquals(export.fingerprint(), plan.exportFingerprint());
        assertTrue(plan.humanReviewOnly());
        assertFalse(plan.executesArchive());
        assertFalse(plan.executesCompaction());
        assertFalse(plan.deletesAnything());
        assertFalse(plan.editsChainInPlace());
        assertFalse(plan.mayAutoReplay());
        assertFalse(plan.mayAutoRetry());
        assertFalse(plan.mayAutoDelete());
        assertEquals(plan.fingerprint(),
                prepare(ledger, export).fingerprint());
    }

    @Test
    void emptyPlanIsLabelledEmpty() {
        var ledger = new OperatorReviewApplicationLedger();
        ledger.recordVerification(step(1, NOW - HOUR),
                observed(1, "COMMITTED", false, NOW), NOW);
        Plan plan = prepare(ledger, exportOf(ledger));
        assertTrue(plan.emptyPlan());
        assertEquals(0, plan.eligibleCount());
        assertEquals(1, plan.retainedCount());
        assertTrue(plan.steps().isEmpty());
        assertTrue(plan.lines().stream()
                .anyMatch(line -> line.startsWith("empty archive plan")));
        assertFalse(plan.mayAutoDelete());
    }

    @Test
    void staleExportOrConfirmMismatchFailsClosed() {
        var ledger = cleanLedger();
        Export export = exportOf(ledger);
        assertThrows(IllegalArgumentException.class, () ->
                OperatorReviewApplicationReceiptArchivePlan.prepare(
                        ledger.audit(), ledger.maxAuditEntries(), export,
                        NOW, RETENTION, OPERATOR, "0".repeat(64),
                        export.headHash()));
        assertThrows(IllegalArgumentException.class, () ->
                OperatorReviewApplicationReceiptArchivePlan.prepare(
                        ledger.audit(), ledger.maxAuditEntries(), export,
                        NOW, RETENTION, OPERATOR, export.fingerprint(),
                        "0".repeat(64)));
        // Ledger moved on after the export: head/fingerprint stale.
        ledger.recordVerification(step(3, NOW - HOUR),
                observed(3, "COMMITTED", false, NOW), NOW);
        assertThrows(IllegalArgumentException.class, () ->
                prepare(ledger, export));
        // Retention window changed since the export was reviewed.
        var fresh = cleanLedger();
        assertThrows(IllegalArgumentException.class, () ->
                OperatorReviewApplicationReceiptArchivePlan.prepare(
                        fresh.audit(), fresh.maxAuditEntries(), export,
                        NOW, 60L * DAY, OPERATOR, export.fingerprint(),
                        export.headHash()));
    }

    @Test
    void missingOperatorFailsClosed() {
        var ledger = cleanLedger();
        Export export = exportOf(ledger);
        assertThrows(IllegalArgumentException.class, () ->
                OperatorReviewApplicationReceiptArchivePlan.prepare(
                        ledger.audit(), ledger.maxAuditEntries(), export,
                        NOW, RETENTION, null, export.fingerprint(),
                        export.headHash()));
        assertThrows(IllegalArgumentException.class, () ->
                OperatorReviewApplicationReceiptArchivePlan.prepare(
                        ledger.audit(), ledger.maxAuditEntries(), export,
                        NOW, RETENTION, new UUID(0L, 0L),
                        export.fingerprint(), export.headHash()));
    }

    @Test
    void unresolvedEntryBlocksWholePlan() {
        var ledger = cleanLedger();
        ledger.recordVerification(step(3, NOW - HOUR),
                observed(3, "COMMITTING", true, NOW - HOUR), NOW - HOUR);
        Export export = exportOf(ledger);
        assertEquals(1, export.unresolvedCount());
        assertThrows(IllegalArgumentException.class, () ->
                prepare(ledger, export));
    }

    @Test
    void conflictBlocksWholePlanAndIsNeverEligible() {
        var ledger = cleanLedger();
        ledger.recordVerification(step(1, NOW - 40L * DAY),
                observed(1, "RETURNED", false, NOW), NOW);
        Export export = exportOf(ledger);
        assertEquals(1, export.conflictCount());
        assertThrows(IllegalArgumentException.class, () ->
                prepare(ledger, export));
    }

    @Test
    void futureDatedAuditFailsClosed() {
        var ledger = cleanLedger();
        Export export = exportOf(ledger);
        assertThrows(IllegalArgumentException.class, () ->
                OperatorReviewApplicationReceiptArchivePlan.prepare(
                        ledger.audit(), ledger.maxAuditEntries(), export,
                        NOW - 41L * DAY, RETENTION, OPERATOR,
                        export.fingerprint(), export.headHash()));
        assertThrows(IllegalArgumentException.class, () ->
                OperatorReviewApplicationReceiptArchivePlan.prepare(
                        ledger.audit(), ledger.maxAuditEntries(), export,
                        NOW, -1L, OPERATOR, export.fingerprint(),
                        export.headHash()));
    }

    @Test
    void listingIsBoundedWithOmissionsCountedAndInvariantsEnforced() {
        var ledger = new OperatorReviewApplicationLedger();
        for (int n = 1; n <= 105; n++) {
            ledger.recordVerification(step(n, NOW - 40L * DAY),
                    observed(n, "COMMITTING", true, NOW - 40L * DAY),
                    NOW - 40L * DAY);
        }
        for (int n = 1; n <= 105; n++) {
            ledger.recordVerification(step(n, NOW - 40L * DAY),
                    observed(n, "COMMITTED", false, NOW - 39L * DAY),
                    NOW - 39L * DAY);
        }
        Plan plan = prepare(ledger, exportOf(ledger));
        assertEquals(210, plan.totalEntries());
        assertEquals(105, plan.eligibleCount());
        assertEquals(105, plan.retainedCount());
        assertEquals(100, plan.steps().size());
        assertEquals(5, plan.omittedCount());
        assertTrue(plan.lines().size()
                <= OperatorReviewApplicationReceiptArchivePlan.MAX_LINES);
        assertTrue(plan.lines().stream().allMatch(line ->
                line.length()
                        <= OperatorReviewApplicationReceiptArchivePlan
                                .MAX_LINE_CHARS));
        assertThrows(IllegalArgumentException.class, () -> new Plan(
                plan.lines(), plan.steps(), plan.totalEntries(),
                plan.eligibleCount(), plan.omittedCount(),
                plan.retainedCount(), plan.operatorId(), plan.headHash(),
                plan.exportFingerprint(), plan.fingerprint(),
                plan.emptyPlan(), true, false, false, false, false,
                false, false, true));
        assertThrows(IllegalArgumentException.class, () -> new Plan(
                plan.lines(), plan.steps(), plan.totalEntries(),
                plan.eligibleCount(), plan.omittedCount(),
                plan.retainedCount(), plan.operatorId(), plan.headHash(),
                plan.exportFingerprint(), plan.fingerprint(),
                true, true, false, false, false, false,
                false, false, false));
    }
}
