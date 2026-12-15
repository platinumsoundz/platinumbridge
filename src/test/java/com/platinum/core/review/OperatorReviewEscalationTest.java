package com.platinum.core.review;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.platinum.core.review.OperatorReviewEscalation.Item;
import com.platinum.core.review.OperatorReviewEscalation.Level;
import com.platinum.core.review.OperatorReviewEscalation.Plan;
import com.platinum.core.review.OperatorReviewQueue.Action;
import com.platinum.core.review.OperatorReviewQueue.Entry;
import com.platinum.core.review.OperatorReviewQueue.Queue;
import com.platinum.core.review.OperatorReviewQueue.Severity;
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
 * Authored tests for the plan-only operator escalation view. Pure Java;
 * evidence level implemented (unverified) until run on a Java 25 host
 * (no JDK locally).
 */
class OperatorReviewEscalationTest {

    private static final long HOUR = 60L * 60L * 1000L;

    private static UUID id(int n) {
        return UUID.fromString(String.format("00000000-0000-4000-8000-%012d", n));
    }

    private static Entry entry(int n, Severity severity, long ageMillis) {
        return new Entry(Source.TRADE_ESCROW, id(n), severity, "OPEN",
                ageMillis, Action.HUMAN_REVIEW_ONLY);
    }

    private static Report report(List<Entry> awaiting,
                                 List<PendingApplication> pending,
                                 List<PendingApplication> stale,
                                 List<PendingApplication> orphaned) {
        boolean attention = !awaiting.isEmpty() || !pending.isEmpty()
                || !stale.isEmpty() || !orphaned.isEmpty();
        return new Report(0, List.of(), Map.of(), List.of(),
                new Queue(awaiting, 0, 0), awaiting, pending, stale,
                orphaned, 0, attention, false);
    }

    @Test
    void cleanReportPlansNothingAndNeverReplaysOrNotifies() {
        Plan plan = OperatorReviewEscalation.plan(
                report(List.of(), List.of(), List.of(), List.of()));
        assertTrue(plan.items().isEmpty());
        assertEquals(0, plan.escalateNow());
        assertFalse(plan.mayAutoReplay());
        assertFalse(plan.sendsNotification());
    }

    @Test
    void ambiguousConflictAndSkewEscalateImmediatelyAtAnyAge() {
        Plan plan = OperatorReviewEscalation.plan(report(List.of(
                entry(1, Severity.STUCK, 30L * 60L * 1000L),
                entry(2, Severity.CLOCK_SKEW, 0L),
                entry(3, Severity.AMBIGUOUS, 0L),
                entry(4, Severity.CONFLICT, 0L)),
                List.of(), List.of(), List.of()));
        assertEquals(3, plan.escalateNow());
        assertEquals(1, plan.watch());
        assertEquals(Severity.AMBIGUOUS, plan.items().get(0).severity());
        assertTrue(plan.items().stream()
                .allMatch(i -> "HUMAN_REVIEW_ONLY".equals(i.action())));
    }

    @Test
    void stuckAgesThroughWatchRemindEscalateWithDueTimes() {
        Plan plan = OperatorReviewEscalation.plan(report(List.of(
                entry(1, Severity.STUCK, HOUR),
                entry(2, Severity.STUCK, 4L * HOUR),
                entry(3, Severity.STUCK, 24L * HOUR)),
                List.of(), List.of(), List.of()));
        assertEquals(1, plan.escalateNow());
        assertEquals(1, plan.remind());
        assertEquals(1, plan.watch());
        Item watch = plan.items().get(2);
        assertEquals(Level.WATCH, watch.level());
        assertEquals(3L * HOUR, watch.dueInMillis());
        assertEquals(0L, plan.items().get(0).dueInMillis());
    }

    @Test
    void pendingStaleAndOrphanedResolutionsEscalateImmediately() {
        PendingApplication pending = new PendingApplication(
                Source.TRADE_ESCROW, id(5),
                ProposalKind.RETURN_TO_OWNER_FROM_EVIDENCE,
                "REVIEW_REQUIRED", 1_000L);
        PendingApplication orphan = new PendingApplication(
                Source.TOMBSTONE_RECOVERY, id(6),
                ProposalKind.CONFIRM_APPLIED_FROM_EVIDENCE, "PENDING", 1_000L);
        Plan plan = OperatorReviewEscalation.plan(report(
                List.of(), List.of(pending), List.of(), List.of(orphan)));
        assertEquals(2, plan.escalateNow());
        assertTrue(plan.items().stream()
                .anyMatch(i -> i.reason().contains("never replay")));
        assertTrue(plan.items().stream()
                .anyMatch(i -> i.reason().contains("never apply blindly")));
    }

    @Test
    void orderingIsDeterministicAndOutputBoundedWithOmissionsCounted() {
        List<Entry> many = new ArrayList<>();
        for (int i = 0; i < 250; i++) {
            many.add(entry(100 + i, Severity.STUCK, HOUR + i));
        }
        Plan plan = OperatorReviewEscalation.plan(
                report(many, List.of(), List.of(), List.of()));
        assertEquals(OperatorReviewEscalation.MAX_ITEMS, plan.items().size());
        assertEquals(50, plan.omittedItems());
        assertEquals(250, plan.watch());
        // Oldest first within the same level/severity.
        assertTrue(plan.items().get(0).ageMillis()
                > plan.items().get(1).ageMillis());
    }

    @Test
    void planInvariantsRejectReplayNotificationAndOtherActions() {
        assertThrows(IllegalArgumentException.class, () -> new Plan(
                List.of(), 0, 0, 0, 0, true, false));
        assertThrows(IllegalArgumentException.class, () -> new Plan(
                List.of(), 0, 0, 0, 0, false, true));
        assertThrows(IllegalArgumentException.class, () -> new Item(
                Level.WATCH, Source.TRADE_ESCROW, id(9), Severity.STUCK,
                "r", 0L, 0L, "REPLAY_HANDOFF"));
        assertThrows(NullPointerException.class,
                () -> OperatorReviewEscalation.plan(null));
    }
}
