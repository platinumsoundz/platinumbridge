package com.platinum.core.review;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.platinum.core.review.OperatorReviewApplicationPlan.BlockReason;
import com.platinum.core.review.OperatorReviewApplicationPlan.Blocked;
import com.platinum.core.review.OperatorReviewApplicationPlan.Plan;
import com.platinum.core.review.OperatorReviewApplicationPlan.Step;
import com.platinum.core.review.OperatorReviewApplicationPlan.StepAction;
import com.platinum.core.review.OperatorReviewApplicationVerification.Finding;
import com.platinum.core.review.OperatorReviewApplicationVerification.NextAction;
import com.platinum.core.review.OperatorReviewApplicationVerification.Observation;
import com.platinum.core.review.OperatorReviewApplicationVerification.Outcome;
import com.platinum.core.review.OperatorReviewApplicationVerification.Report;
import com.platinum.core.review.OperatorReviewQueue.Source;
import com.platinum.core.review.OperatorReviewResolution.ProposalKind;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * Authored tests for post-application verification. Pure Java;
 * evidence level implemented (unverified) until run on a Java 25
 * host (no JDK locally).
 */
class OperatorReviewApplicationVerificationTest {

    private static final long HOUR = 60L * 60L * 1000L;
    private static final long NOW = 72L * HOUR;

    private static UUID id(int n) {
        return UUID.fromString(String.format("00000000-0000-4000-8000-%012d", n));
    }

    private static Step step(int n) {
        return new Step(Source.TRADE_ESCROW, id(n),
                ProposalKind.CONFIRM_APPLIED_FROM_EVIDENCE, "COMMITTING",
                NOW - HOUR, false,
                StepAction.RECORD_DECIDED_OUTCOME_ONLY, false);
    }

    private static Plan plan(List<Step> steps) {
        return new Plan(steps, List.of(), 0, 0, false, false);
    }

    private static Observation observed(int n, String state,
                                        boolean stillQueued) {
        return new Observation(Source.TRADE_ESCROW, id(n), state,
                stillQueued, NOW);
    }

    @Test
    void movedStateOffQueueIsConfirmedClosedAndNeedsNothing() {
        Report report = OperatorReviewApplicationVerification.verify(
                plan(List.of(step(1))),
                List.of(observed(1, "COMMITTED", false)), NOW);
        assertEquals(1, report.closedConfirmed());
        assertEquals(0, report.needsHumanReview());
        assertFalse(report.requiresOperatorAttention());
        assertEquals(Finding.CLOSED_CONFIRMED,
                report.outcomes().get(0).finding());
        assertEquals(NextAction.NONE_CLOSED,
                report.outcomes().get(0).nextAction());
        assertFalse(report.mayAutoReplay());
        assertFalse(report.mayAutoRetry());
    }

    @Test
    void stillQueuedStaysWithHumanAndIsNeverAutoRetried() {
        Report report = OperatorReviewApplicationVerification.verify(
                plan(List.of(step(1), step(2))),
                List.of(observed(1, "COMMITTED", true),
                        observed(2, "COMMITTING", true)), NOW);
        assertEquals(0, report.closedConfirmed());
        assertEquals(2, report.needsHumanReview());
        assertTrue(report.requiresOperatorAttention());
        for (Outcome outcome : report.outcomes()) {
            assertEquals(Finding.STILL_QUEUED, outcome.finding());
            assertEquals(NextAction.HUMAN_REVIEW_ONLY,
                    outcome.nextAction());
            assertFalse(outcome.mayAutoReplay());
            assertFalse(outcome.mayAutoRetry());
        }
    }

    @Test
    void missingRecordIsNotProofOfClosure() {
        Report report = OperatorReviewApplicationVerification.verify(
                plan(List.of(step(1))),
                List.of(observed(1, null, false)), NOW);
        assertEquals(Finding.RECORD_MISSING_UNCONFIRMED,
                report.outcomes().get(0).finding());
        assertEquals(0, report.closedConfirmed());
        assertTrue(report.requiresOperatorAttention());
    }

    @Test
    void unchangedStateOffQueueIsInconsistentNotClosed() {
        Report report = OperatorReviewApplicationVerification.verify(
                plan(List.of(step(1))),
                List.of(observed(1, "COMMITTING", false)), NOW);
        assertEquals(Finding.STATE_UNCHANGED_NOT_QUEUED,
                report.outcomes().get(0).finding());
        assertEquals(NextAction.HUMAN_REVIEW_ONLY,
                report.outcomes().get(0).nextAction());
    }

    @Test
    void unobservedStepAndBlockedOrOmittedItemsKeepAttention() {
        Blocked blocked = new Blocked(Source.TRADE_ESCROW, id(9),
                ProposalKind.RETURN_TO_OWNER_FROM_EVIDENCE, "RETURNING",
                BlockReason.STALE_STATE, false);
        Plan withBlocked = new Plan(List.of(step(1), step(2)),
                List.of(blocked), 3, 0, false, false);
        Report report = OperatorReviewApplicationVerification.verify(
                withBlocked,
                List.of(observed(1, "COMMITTED", false)), NOW);
        assertEquals(Finding.NOT_OBSERVED,
                report.outcomes().get(1).finding());
        assertEquals(1, report.closedConfirmed());
        assertEquals(1, report.needsHumanReview());
        assertEquals(1, report.blockedItems());
        assertEquals(3, report.omittedItems());
        assertTrue(report.requiresOperatorAttention());
    }

    @Test
    void inconsistentSnapshotsFailClosed() {
        Plan oneStep = plan(List.of(step(1)));
        assertThrows(IllegalArgumentException.class, () ->
                OperatorReviewApplicationVerification.verify(oneStep,
                        List.of(observed(1, "COMMITTED", false),
                                observed(1, "COMMITTED", false)), NOW));
        assertThrows(IllegalArgumentException.class, () ->
                OperatorReviewApplicationVerification.verify(oneStep,
                        List.of(observed(2, "COMMITTED", false)), NOW));
        assertThrows(IllegalArgumentException.class, () ->
                OperatorReviewApplicationVerification.verify(oneStep,
                        List.of(new Observation(Source.TRADE_ESCROW,
                                id(1), "COMMITTED", false,
                                NOW + 2L * HOUR)), NOW));
        assertThrows(IllegalArgumentException.class, () ->
                observed(1, "  ", false));
        // Within the 60s skew allowance still verifies.
        Report report = OperatorReviewApplicationVerification.verify(
                oneStep,
                List.of(new Observation(Source.TRADE_ESCROW, id(1),
                        "COMMITTED", false, NOW + 30_000L)), NOW);
        assertEquals(1, report.closedConfirmed());
    }

    @Test
    void forgedOutcomesAndReportsAreRefused() {
        assertThrows(IllegalArgumentException.class, () -> new Outcome(
                Source.TRADE_ESCROW, id(1), Finding.STILL_QUEUED,
                NextAction.NONE_CLOSED, false, false));
        assertThrows(IllegalArgumentException.class, () -> new Outcome(
                Source.TRADE_ESCROW, id(1), Finding.CLOSED_CONFIRMED,
                NextAction.NONE_CLOSED, false, true));
        Outcome closed = new Outcome(Source.TRADE_ESCROW, id(1),
                Finding.CLOSED_CONFIRMED, NextAction.NONE_CLOSED,
                false, false);
        assertThrows(IllegalArgumentException.class, () -> new Report(
                List.of(closed), 0, 1, 0, 0, true, false, false));
        assertThrows(IllegalArgumentException.class, () -> new Report(
                List.of(closed), 1, 0, 1, 0, false, false, false));
        assertThrows(IllegalArgumentException.class, () -> new Report(
                List.of(closed), 1, 0, 0, 0, false, true, false));
    }
}
