package com.platinum.core.review;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.platinum.core.review.OperatorReviewApplicationPlan.BlockReason;
import com.platinum.core.review.OperatorReviewApplicationPlan.Plan;
import com.platinum.core.review.OperatorReviewApplicationPlan.Precondition;
import com.platinum.core.review.OperatorReviewApplicationPlan.Step;
import com.platinum.core.review.OperatorReviewApplicationPlan.StepAction;
import com.platinum.core.review.OperatorReviewQueue.Queue;
import com.platinum.core.review.OperatorReviewQueue.Source;
import com.platinum.core.review.OperatorReviewResolution.ProposalKind;
import com.platinum.core.review.OperatorStartupReconciliation.PendingApplication;
import com.platinum.core.review.OperatorStartupReconciliation.Report;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * Authored tests for the plan-only pending-application steps. Pure
 * Java; evidence level implemented (unverified) until run on a
 * Java 25 host (no JDK locally).
 */
class OperatorReviewApplicationPlanTest {

    private static final long HOUR = 60L * 60L * 1000L;
    private static final long NOW = 72L * HOUR;

    private static UUID id(int n) {
        return UUID.fromString(String.format("00000000-0000-4000-8000-%012d", n));
    }

    private static PendingApplication pending(int n, long approvedAt) {
        return new PendingApplication(Source.TRADE_ESCROW, id(n),
                ProposalKind.CONFIRM_APPLIED_FROM_EVIDENCE, "COMMITTING",
                approvedAt);
    }

    private static Report report(List<PendingApplication> pending,
                                 List<PendingApplication> stale,
                                 List<PendingApplication> orphaned) {
        boolean attention = !pending.isEmpty() || !stale.isEmpty()
                || !orphaned.isEmpty();
        return new Report(0, List.of(), Map.of(), List.of(),
                new Queue(List.of(), 0, 0), List.of(), pending, stale,
                orphaned, 0, attention, false);
    }

    @Test
    void cleanReportPlansNothingAndExecutesAndReplaysNothing() {
        Plan plan = OperatorReviewApplicationPlan.plan(
                report(List.of(), List.of(), List.of()), NOW);
        assertTrue(plan.steps().isEmpty());
        assertTrue(plan.blocked().isEmpty());
        assertFalse(plan.executesApplication());
        assertFalse(plan.mayAutoReplay());
    }

    @Test
    void pendingBecomesRecordOnlyStepStaleAndOrphanedAreBlocked() {
        Plan plan = OperatorReviewApplicationPlan.plan(report(
                List.of(pending(2, NOW - HOUR), pending(1, NOW - HOUR)),
                List.of(pending(3, NOW - HOUR)),
                List.of(pending(4, NOW - HOUR))), NOW);
        assertEquals(2, plan.steps().size());
        assertEquals(id(1), plan.steps().get(0).id());
        assertEquals(StepAction.RECORD_DECIDED_OUTCOME_ONLY,
                plan.steps().get(0).action());
        assertFalse(plan.steps().get(0).mayAutoReplay());
        assertEquals(2, plan.blocked().size());
        assertEquals(BlockReason.STALE_STATE, plan.blocked().get(0).reason());
        assertEquals(BlockReason.ORPHANED_NO_RECORD,
                plan.blocked().get(1).reason());
    }

    @Test
    void oldApprovalIsFlaggedOverdueNotDropped() {
        Plan plan = OperatorReviewApplicationPlan.plan(report(
                List.of(pending(1, NOW - 25L * HOUR),
                        pending(2, NOW - 24L * HOUR)),
                List.of(), List.of()), NOW);
        assertEquals(2, plan.steps().size());
        assertTrue(plan.steps().get(0).overdue());
        assertFalse(plan.steps().get(1).overdue());
        assertEquals(1, plan.overdueSteps());
    }

    @Test
    void preconditionRequiresExactCurrentState() {
        Plan plan = OperatorReviewApplicationPlan.plan(report(
                List.of(pending(1, NOW - HOUR)), List.of(), List.of()), NOW);
        Step step = plan.steps().get(0);
        assertEquals(Precondition.READY_TO_RECORD,
                OperatorReviewApplicationPlan.checkPrecondition(
                        step, "COMMITTING"));
        assertEquals(Precondition.BLOCKED_STATE_MOVED,
                OperatorReviewApplicationPlan.checkPrecondition(
                        step, "REVIEW_REQUIRED"));
        assertEquals(Precondition.BLOCKED_RECORD_MISSING,
                OperatorReviewApplicationPlan.checkPrecondition(step, null));
    }

    @Test
    void duplicateOrDoublyClassifiedEntryFailsClosed() {
        assertThrows(IllegalArgumentException.class, () ->
                OperatorReviewApplicationPlan.plan(report(
                        List.of(pending(1, NOW - HOUR),
                                pending(1, NOW - HOUR)),
                        List.of(), List.of()), NOW));
        assertThrows(IllegalArgumentException.class, () ->
                OperatorReviewApplicationPlan.plan(report(
                        List.of(pending(1, NOW - HOUR)),
                        List.of(pending(1, NOW - HOUR)),
                        List.of()), NOW));
    }

    @Test
    void untrustworthyApprovalTimesFailClosed() {
        assertThrows(IllegalArgumentException.class, () ->
                OperatorReviewApplicationPlan.plan(report(
                        List.of(pending(1, NOW + 2L * HOUR)),
                        List.of(), List.of()), NOW));
        assertThrows(IllegalArgumentException.class, () ->
                OperatorReviewApplicationPlan.plan(report(
                        List.of(pending(1, -1L)), List.of(), List.of()),
                        NOW));
        // Within the 60s skew allowance is still plannable.
        Plan plan = OperatorReviewApplicationPlan.plan(report(
                List.of(pending(1, NOW + 30_000L)), List.of(), List.of()),
                NOW);
        assertEquals(1, plan.steps().size());
        assertFalse(plan.steps().get(0).overdue());
    }

    @Test
    void planIsBoundedWithOmissionsCounted() {
        List<PendingApplication> many = new ArrayList<>();
        for (int i = 1; i <= 205; i++) {
            many.add(pending(i, NOW - HOUR));
        }
        Plan plan = OperatorReviewApplicationPlan.plan(
                report(many, List.of(), List.of()), NOW);
        assertEquals(OperatorReviewApplicationPlan.MAX_ITEMS,
                plan.steps().size());
        assertEquals(5, plan.omittedItems());
    }
}
