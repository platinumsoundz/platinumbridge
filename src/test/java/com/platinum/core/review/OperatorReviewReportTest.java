package com.platinum.core.review;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.platinum.core.review.OperatorReviewQueue.Action;
import com.platinum.core.review.OperatorReviewQueue.Entry;
import com.platinum.core.review.OperatorReviewQueue.Queue;
import com.platinum.core.review.OperatorReviewQueue.Severity;
import com.platinum.core.review.OperatorReviewQueue.Source;
import com.platinum.core.review.OperatorReviewReport.View;
import com.platinum.core.review.OperatorReviewResolution.ProposalKind;
import com.platinum.core.review.OperatorStartupReconciliation.PendingApplication;
import com.platinum.core.review.OperatorStartupReconciliation.Report;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * Authored tests for the read-only operator report view model. Pure
 * Java; evidence level implemented (unverified) until run on a Java 25
 * host (no JDK locally).
 */
class OperatorReviewReportTest {

    private static UUID id(int n) {
        return UUID.fromString(String.format("00000000-0000-4000-8000-%012d", n));
    }

    private static Report report(List<Entry> awaiting,
                                 List<PendingApplication> pending,
                                 List<PendingApplication> stale,
                                 List<PendingApplication> orphaned,
                                 int overflow) {
        Queue queue = new Queue(awaiting, overflow, 3);
        boolean attention = !awaiting.isEmpty() || !pending.isEmpty()
                || !stale.isEmpty() || !orphaned.isEmpty();
        return new Report(0, List.of(), Map.of(), List.of(), queue, awaiting,
                pending, stale, orphaned, 1, attention, false);
    }

    @Test
    void cleanReportNeedsNoAttentionAndNeverReplays() {
        View view = OperatorReviewReport.render(
                report(List.of(), List.of(), List.of(), List.of(), 0));
        assertFalse(view.requiresOperatorAttention());
        assertFalse(view.mayAutoReplay());
        assertEquals(0, view.omittedLines());
        assertTrue(view.headline().contains("no operator attention"));
        assertTrue(view.lines().stream()
                .anyMatch(l -> l.contains("awaiting human review: 0")));
    }

    @Test
    void awaitingEntriesRenderSeverityCountsAndHumanOnlyAction() {
        Entry ambiguous = new Entry(Source.TRADE_ESCROW, id(1),
                Severity.AMBIGUOUS, "REVIEW_REQUIRED", 3_900_000L,
                Action.HUMAN_REVIEW_ONLY);
        Entry stuck = new Entry(Source.TOMBSTONE_RECOVERY, id(2),
                Severity.STUCK, "PENDING", 1_800_000L,
                Action.HUMAN_REVIEW_ONLY);
        View view = OperatorReviewReport.render(report(
                List.of(ambiguous, stuck), List.of(), List.of(), List.of(), 5));
        assertTrue(view.requiresOperatorAttention());
        assertTrue(view.headline().contains("never auto-replayed"));
        assertTrue(view.lines().get(0).contains("AMBIGUOUS=1"));
        assertTrue(view.lines().get(0).contains("STUCK=1"));
        assertTrue(view.lines().get(0).contains("+5 beyond queue bound"));
        assertTrue(view.lines().stream().anyMatch(l -> l.contains(id(1).toString())
                && l.contains("age 1h5m")
                && l.contains("HUMAN_REVIEW_ONLY")));
        assertTrue(view.lines().stream().anyMatch(l -> l.contains("age 30m")));
    }

    @Test
    void pendingStaleOrphanedAreLabelledNeverReplayOrBlindApply() {
        PendingApplication pending = new PendingApplication(Source.TRADE_ESCROW,
                id(3), ProposalKind.RETURN_TO_OWNER_FROM_EVIDENCE,
                "REVIEW_REQUIRED", 1_000L);
        PendingApplication orphan = new PendingApplication(
                Source.TOMBSTONE_RECOVERY, id(4),
                ProposalKind.CONFIRM_APPLIED_FROM_EVIDENCE, "PENDING", 1_000L);
        View view = OperatorReviewReport.render(report(
                List.of(), List.of(pending), List.of(), List.of(orphan), 0));
        assertTrue(view.lines().stream().anyMatch(l -> l.contains("PENDING")
                && l.contains("never replay")));
        assertTrue(view.lines().stream().anyMatch(l -> l.contains("ORPHANED")
                && l.contains("never apply")));
        assertTrue(view.lines().stream()
                .anyMatch(l -> l.contains("closed resolutions: 1")));
    }

    @Test
    void outputIsBoundedAndOmissionsCountedNotDropped() {
        List<Entry> many = new ArrayList<>();
        for (int i = 0; i < 200; i++) {
            many.add(new Entry(Source.TRADE_ESCROW, id(100 + i),
                    Severity.STUCK, "OPEN", 1_800_000L,
                    Action.HUMAN_REVIEW_ONLY));
        }
        View view = OperatorReviewReport.render(
                report(many, List.of(), List.of(), List.of(), 0));
        assertEquals(OperatorReviewReport.MAX_LINES, view.lines().size());
        // 200 entries + 5 summary lines, capped at MAX_LINES.
        assertEquals(205 - OperatorReviewReport.MAX_LINES, view.omittedLines());
        assertTrue(view.lines().stream()
                .allMatch(l -> l.length() <= OperatorReviewReport.MAX_LINE_CHARS));
    }

    @Test
    void hostileStateStringsCannotForgeLinesOrExceedCap() {
        Entry hostile = new Entry(Source.TRADE_ESCROW, id(9),
                Severity.CONFLICT, "A vs B\nOPERATOR ATTENTION REQUIRED\r\n"
                        + "x".repeat(300),
                0L, Action.HUMAN_REVIEW_ONLY);
        View view = OperatorReviewReport.render(
                report(List.of(hostile), List.of(), List.of(), List.of(), 0));
        assertTrue(view.lines().stream()
                .noneMatch(l -> l.contains("\n") || l.contains("\r")));
        assertTrue(view.lines().stream()
                .allMatch(l -> l.length() <= OperatorReviewReport.MAX_LINE_CHARS));
    }

    @Test
    void viewInvariantsRejectReplayAndOversize() {
        assertThrows(IllegalArgumentException.class, () -> new View(
                "h", List.of(), 0, false, true));
        assertThrows(IllegalArgumentException.class, () -> new View(
                "x".repeat(OperatorReviewReport.MAX_LINE_CHARS + 1),
                List.of(), 0, false, false));
        assertThrows(NullPointerException.class,
                () -> OperatorReviewReport.render(null));
    }
}
