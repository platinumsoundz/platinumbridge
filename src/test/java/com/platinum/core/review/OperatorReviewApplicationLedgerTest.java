package com.platinum.core.review;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.platinum.core.review.OperatorReviewApplicationLedger.AuditEntry;
import com.platinum.core.review.OperatorReviewApplicationLedger.Outcome;
import com.platinum.core.review.OperatorReviewApplicationLedger.Status;
import com.platinum.core.review.OperatorReviewApplicationPlan.Step;
import com.platinum.core.review.OperatorReviewApplicationPlan.StepAction;
import com.platinum.core.review.OperatorReviewApplicationVerification.Finding;
import com.platinum.core.review.OperatorReviewApplicationVerification.Observation;
import com.platinum.core.review.OperatorReviewQueue.Source;
import com.platinum.core.review.OperatorReviewResolution.ProposalKind;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * Authored tests for the exactly-once application verification
 * receipt ledger. Pure Java; evidence level implemented (unverified)
 * until run on a Java 25 host (no JDK locally).
 */
class OperatorReviewApplicationLedgerTest {

    private static final long HOUR = 60L * 60L * 1000L;
    private static final long NOW = 72L * HOUR;

    private static UUID id(int n) {
        return UUID.fromString(
                String.format("00000000-0000-4000-8000-%012d", n));
    }

    private static Step step(int n) {
        return new Step(Source.TRADE_ESCROW, id(n),
                ProposalKind.CONFIRM_APPLIED_FROM_EVIDENCE, "COMMITTING",
                NOW - HOUR, false,
                StepAction.RECORD_DECIDED_OUTCOME_ONLY, false);
    }

    private static Observation observed(int n, String state,
                                        boolean stillQueued, long at) {
        return new Observation(Source.TRADE_ESCROW, id(n), state,
                stillQueued, at);
    }

    @Test
    void confirmedClosureReceiptsExactlyOnceAndRetryIsIdempotent() {
        var ledger = new OperatorReviewApplicationLedger();
        Outcome first = ledger.recordVerification(step(1),
                observed(1, "COMMITTED", false, NOW), NOW);
        assertEquals(Status.RECEIPT_RECORDED, first.status());
        assertEquals(Finding.CLOSED_CONFIRMED, first.finding());
        assertFalse(first.requiresHumanReview());
        assertFalse(first.mayAutoReplay());
        assertFalse(first.mayAutoRetry());
        assertTrue(ledger.receipt(Source.TRADE_ESCROW, id(1)).isPresent());

        Outcome retry = ledger.recordVerification(step(1),
                observed(1, "COMMITTED", false, NOW + 1_000L),
                NOW + 1_000L);
        assertEquals(Status.ALREADY_RECORDED_IDEMPOTENT, retry.status());
        assertEquals(first.receipt(), retry.receipt());
        assertEquals(1, ledger.audit().size());
        assertTrue(OperatorReviewApplicationLedger.verifyChain(
                ledger.audit()));
    }

    @Test
    void notClosedIsAuditedButDoesNotConsumeTheReceiptSlot() {
        var ledger = new OperatorReviewApplicationLedger();
        Outcome stuck = ledger.recordVerification(step(1),
                observed(1, "COMMITTING", true, NOW), NOW);
        assertEquals(Status.NOT_CLOSED_HUMAN_REVIEW, stuck.status());
        assertEquals(Finding.STILL_QUEUED, stuck.finding());
        assertTrue(stuck.requiresHumanReview());
        assertTrue(ledger.receipt(Source.TRADE_ESCROW, id(1)).isEmpty());

        Outcome closed = ledger.recordVerification(step(1),
                observed(1, "COMMITTED", false, NOW + 1_000L),
                NOW + 1_000L);
        assertEquals(Status.RECEIPT_RECORDED, closed.status());
        assertEquals(2, ledger.audit().size());
        assertTrue(OperatorReviewApplicationLedger.verifyChain(
                ledger.audit()));
    }

    @Test
    void missingOrUnchangedRecordNeverReceipts() {
        var ledger = new OperatorReviewApplicationLedger();
        assertEquals(Finding.RECORD_MISSING_UNCONFIRMED,
                ledger.recordVerification(step(1),
                        observed(1, null, false, NOW), NOW).finding());
        assertEquals(Finding.STATE_UNCHANGED_NOT_QUEUED,
                ledger.recordVerification(step(2),
                        observed(2, "COMMITTING", false, NOW), NOW)
                        .finding());
        assertTrue(ledger.receipt(Source.TRADE_ESCROW, id(1)).isEmpty());
        assertTrue(ledger.receipt(Source.TRADE_ESCROW, id(2)).isEmpty());
        assertEquals(2, ledger.audit().size());
    }

    @Test
    void conflictingVerificationAfterReceiptKeepsOriginalStanding() {
        var ledger = new OperatorReviewApplicationLedger();
        Outcome first = ledger.recordVerification(step(1),
                observed(1, "COMMITTED", false, NOW), NOW);
        Outcome different = ledger.recordVerification(step(1),
                observed(1, "RETURNED", false, NOW + 1_000L),
                NOW + 1_000L);
        assertEquals(Status.CONFLICTING_VERIFICATION_FAIL_CLOSED,
                different.status());
        assertTrue(different.requiresHumanReview());
        assertEquals(first.receipt(), different.receipt());
        // The record reappearing in the queue also conflicts; it is
        // never auto-retried and never rewrites the receipt.
        Outcome reappeared = ledger.recordVerification(step(1),
                observed(1, "COMMITTING", true, NOW + 2_000L),
                NOW + 2_000L);
        assertEquals(Status.CONFLICTING_VERIFICATION_FAIL_CLOSED,
                reappeared.status());
        assertEquals(first.receipt(),
                ledger.receipt(Source.TRADE_ESCROW, id(1)).orElseThrow());
        assertEquals(3, ledger.audit().size());
    }

    @Test
    void inconsistentInputThrowsAndAppendsNothing() {
        var ledger = new OperatorReviewApplicationLedger();
        assertThrows(IllegalArgumentException.class, () ->
                ledger.recordVerification(step(1),
                        observed(2, "COMMITTED", false, NOW), NOW));
        assertThrows(IllegalArgumentException.class, () ->
                ledger.recordVerification(step(1),
                        observed(1, "COMMITTED", false, NOW - 2L * HOUR),
                        NOW));
        assertThrows(IllegalArgumentException.class, () ->
                ledger.recordVerification(step(1),
                        observed(1, "COMMIT|TED", false, NOW), NOW));
        assertThrows(IllegalArgumentException.class, () ->
                ledger.recordVerification(step(1),
                        observed(1, "COMMITTED", false, NOW + HOUR), NOW));
        assertEquals(0, ledger.audit().size());

        ledger.recordVerification(step(1),
                observed(1, "COMMITTED", false, NOW), NOW);
        assertThrows(IllegalArgumentException.class, () ->
                ledger.recordVerification(step(1),
                        observed(1, "COMMITTED", false, NOW - 1_000L),
                        NOW - 1_000L));
        assertEquals(1, ledger.audit().size());
    }

    @Test
    void fullAuditFailsClosedRatherThanClaimAnUnrecordedClosure() {
        var ledger = new OperatorReviewApplicationLedger(1);
        ledger.recordVerification(step(1),
                observed(1, "COMMITTING", true, NOW), NOW);
        Outcome closed = ledger.recordVerification(step(1),
                observed(1, "COMMITTED", false, NOW + 1_000L),
                NOW + 1_000L);
        assertEquals(Status.AUDIT_FULL_FAIL_CLOSED, closed.status());
        assertTrue(closed.requiresHumanReview());
        assertTrue(ledger.receipt(Source.TRADE_ESCROW, id(1)).isEmpty());
        assertEquals(1, ledger.audit().size());
        assertThrows(IllegalArgumentException.class, () ->
                new OperatorReviewApplicationLedger(0));
    }

    @Test
    void restoreRejectsForgedSecondReceiptEvenWithCorrectHash() {
        var ledger = new OperatorReviewApplicationLedger();
        ledger.recordVerification(step(1),
                observed(1, "COMMITTED", false, NOW), NOW);
        AuditEntry receipt = ledger.audit().get(0);
        AuditEntry unsigned = new AuditEntry(2L, Source.TRADE_ESCROW,
                id(1), ProposalKind.CONFIRM_APPLIED_FROM_EVIDENCE,
                "COMMITTING", "RETURNED", NOW - HOUR, NOW + 1_000L,
                Status.RECEIPT_RECORDED, Finding.CLOSED_CONFIRMED,
                "closed-confirmed-receipt", NOW + 1_000L,
                receipt.hash(), "0".repeat(64));
        AuditEntry forged = new AuditEntry(2L, Source.TRADE_ESCROW, id(1),
                ProposalKind.CONFIRM_APPLIED_FROM_EVIDENCE, "COMMITTING",
                "RETURNED", NOW - HOUR, NOW + 1_000L,
                Status.RECEIPT_RECORDED, Finding.CLOSED_CONFIRMED,
                "closed-confirmed-receipt", NOW + 1_000L, receipt.hash(),
                OperatorReviewResolutionLedger.sha256Hex(
                        unsigned.canonical()));
        List<AuditEntry> tampered = new ArrayList<>(ledger.audit());
        tampered.add(forged);
        assertTrue(OperatorReviewApplicationLedger.verifyChain(tampered));
        assertThrows(IllegalArgumentException.class, () ->
                OperatorReviewApplicationLedger.restore(tampered, 10));
        // A merely edited entry breaks the chain itself.
        AuditEntry edited = new AuditEntry(1L, Source.TRADE_ESCROW, id(1),
                ProposalKind.CONFIRM_APPLIED_FROM_EVIDENCE, "COMMITTING",
                "RETURNED", NOW - HOUR, NOW, Status.RECEIPT_RECORDED,
                Finding.CLOSED_CONFIRMED, "closed-confirmed-receipt", NOW,
                receipt.prevHash(), receipt.hash());
        assertFalse(OperatorReviewApplicationLedger.verifyChain(
                List.of(edited)));
    }
}
