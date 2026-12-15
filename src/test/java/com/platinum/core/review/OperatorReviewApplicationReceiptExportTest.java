package com.platinum.core.review;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.platinum.core.review.OperatorReviewApplicationLedger.AuditEntry;
import com.platinum.core.review.OperatorReviewApplicationLedger.Status;
import com.platinum.core.review.OperatorReviewApplicationPlan.Step;
import com.platinum.core.review.OperatorReviewApplicationPlan.StepAction;
import com.platinum.core.review.OperatorReviewApplicationReceiptExport.Export;
import com.platinum.core.review.OperatorReviewApplicationVerification.Finding;
import com.platinum.core.review.OperatorReviewApplicationVerification.Observation;
import com.platinum.core.review.OperatorReviewQueue.Source;
import com.platinum.core.review.OperatorReviewResolution.ProposalKind;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * Authored tests for the slice-19 receipt export / retention plan.
 * Pure Java; evidence level implemented (unverified) until run on a
 * Java 25 host (no JDK locally).
 */
class OperatorReviewApplicationReceiptExportTest {

    private static final long HOUR = 60L * 60L * 1000L;
    private static final long DAY = 24L * HOUR;
    private static final long NOW = 90L * DAY;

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

    private static OperatorReviewApplicationLedger mixedLedger() {
        var ledger = new OperatorReviewApplicationLedger();
        // 1: stuck then receipted. 2: unresolved. 3: receipt + conflict.
        ledger.recordVerification(step(1, NOW - 40L * DAY),
                observed(1, "COMMITTING", true, NOW - 40L * DAY),
                NOW - 40L * DAY);
        ledger.recordVerification(step(1, NOW - 40L * DAY),
                observed(1, "COMMITTED", false, NOW - 39L * DAY),
                NOW - 39L * DAY);
        ledger.recordVerification(step(2, NOW - HOUR),
                observed(2, "COMMITTING", true, NOW - HOUR), NOW - HOUR);
        ledger.recordVerification(step(3, NOW - HOUR),
                observed(3, "COMMITTED", false, NOW - HOUR), NOW - HOUR);
        ledger.recordVerification(step(3, NOW - HOUR),
                observed(3, "RETURNED", false, NOW), NOW);
        return ledger;
    }

    @Test
    void emptyAuditExportsCleanlyWithGenesisHead() {
        Export export = OperatorReviewApplicationReceiptExport.summarize(
                List.of(), 100, NOW, 30L * DAY);
        assertEquals(0, export.totalEntries());
        assertFalse(export.requiresHumanReview());
        assertFalse(export.executesPruning());
        assertFalse(export.deletesAnything());
        assertFalse(export.mayAutoReplay());
        assertFalse(export.mayAutoRetry());
        assertEquals("0".repeat(64), export.headHash());
        assertTrue(export.lines().size()
                <= OperatorReviewApplicationReceiptExport.MAX_LINES);
    }

    @Test
    void mixedAuditCountsAreExactAndAttentionIsHonest() {
        var ledger = mixedLedger();
        Export export = OperatorReviewApplicationReceiptExport.summarize(
                ledger.audit(), ledger.maxAuditEntries(), NOW, 30L * DAY);
        assertEquals(5, export.totalEntries());
        assertEquals(2, export.receiptCount());
        assertEquals(2, export.notClosedCount());
        assertEquals(1, export.conflictCount());
        assertEquals(1, export.unresolvedCount());
        assertTrue(export.requiresHumanReview());
        assertEquals(ledger.audit().get(4).hash(), export.headHash());
        assertTrue(export.lines().stream()
                .anyMatch(line -> line.startsWith("conflict #5")));
        assertTrue(export.lines().stream()
                .anyMatch(line -> line.contains("never auto-replay")));
    }

    @Test
    void retentionPlanOnlySupersededOldNotClosedIsEligible() {
        var ledger = mixedLedger();
        Export export = OperatorReviewApplicationReceiptExport.summarize(
                ledger.audit(), ledger.maxAuditEntries(), NOW, 30L * DAY);
        // Only entry 1's 40-day-old stuck record: superseded by its
        // receipt. The unresolved, receipt and conflict entries and
        // anything inside retention are never eligible.
        assertEquals(1, export.archiveEligibleCount());
        Export shortRetention =
                OperatorReviewApplicationReceiptExport.summarize(
                        ledger.audit(), ledger.maxAuditEntries(), NOW,
                        60L * DAY);
        assertEquals(0, shortRetention.archiveEligibleCount());
        assertFalse(export.executesPruning());
        assertFalse(export.deletesAnything());
    }

    @Test
    void detailLinesAreBoundedWithOmissionsCounted() {
        var ledger = new OperatorReviewApplicationLedger();
        for (int n = 1; n <= 105; n++) {
            ledger.recordVerification(step(n, NOW - HOUR),
                    observed(n, "COMMITTED", false, NOW), NOW);
        }
        Export export = OperatorReviewApplicationReceiptExport.summarize(
                ledger.audit(), ledger.maxAuditEntries(), NOW, 30L * DAY);
        assertEquals(105, export.receiptCount());
        assertEquals(5, export.omittedDetailLines());
        assertTrue(export.lines().size()
                <= OperatorReviewApplicationReceiptExport.MAX_LINES);
        assertTrue(export.lines().stream()
                .allMatch(line -> line.length()
                        <= OperatorReviewApplicationReceiptExport
                                .MAX_LINE_CHARS));
        assertFalse(export.requiresHumanReview());
    }

    @Test
    void tamperedOrForgedAuditFailsClosed() {
        var ledger = mixedLedger();
        List<AuditEntry> audit = new ArrayList<>(ledger.audit());
        AuditEntry first = audit.get(0);
        audit.set(0, new AuditEntry(first.seq(), first.source(),
                first.id(), first.kind(), first.expectedState(),
                "COMMITTED", first.approvedAtMillis(),
                first.observedAtMillis(), Status.RECEIPT_RECORDED,
                Finding.CLOSED_CONFIRMED, "closed-confirmed-receipt",
                first.atMillis(), first.prevHash(), first.hash()));
        assertThrows(IllegalArgumentException.class, () ->
                OperatorReviewApplicationReceiptExport.summarize(
                        audit, 100, NOW, 30L * DAY));
        assertThrows(IllegalArgumentException.class, () ->
                OperatorReviewApplicationReceiptExport.summarize(
                        ledger.audit(), 2, NOW, 30L * DAY));
    }

    @Test
    void untrustworthyTimesFailClosed() {
        var ledger = mixedLedger();
        assertThrows(IllegalArgumentException.class, () ->
                OperatorReviewApplicationReceiptExport.summarize(
                        ledger.audit(), 100, NOW - DAY, 30L * DAY));
        assertThrows(IllegalArgumentException.class, () ->
                OperatorReviewApplicationReceiptExport.summarize(
                        ledger.audit(), 100, -1L, 30L * DAY));
        assertThrows(IllegalArgumentException.class, () ->
                OperatorReviewApplicationReceiptExport.summarize(
                        ledger.audit(), 100, NOW, -1L));
    }

    @Test
    void fingerprintIsDeterministicAndExportInvariantsEnforced() {
        var ledger = mixedLedger();
        Export a = OperatorReviewApplicationReceiptExport.summarize(
                ledger.audit(), 100, NOW, 30L * DAY);
        Export b = OperatorReviewApplicationReceiptExport.summarize(
                ledger.audit(), 100, NOW, 30L * DAY);
        assertEquals(a.fingerprint(), b.fingerprint());
        assertThrows(IllegalArgumentException.class, () -> new Export(
                a.lines(), a.totalEntries(), a.receiptCount(),
                a.notClosedCount(), a.conflictCount(),
                a.unresolvedCount(), a.omittedDetailLines(),
                a.archiveEligibleCount(), a.headHash(), a.fingerprint(),
                a.requiresHumanReview(), true, false, false, false));
        assertThrows(IllegalArgumentException.class, () -> new Export(
                a.lines(), a.totalEntries(), a.receiptCount(),
                a.notClosedCount(), a.conflictCount(),
                a.unresolvedCount(), a.omittedDetailLines(),
                a.archiveEligibleCount(), a.headHash(), a.fingerprint(),
                false, false, false, false, false));
    }
}
