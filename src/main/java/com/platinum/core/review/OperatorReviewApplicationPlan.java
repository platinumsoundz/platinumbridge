package com.platinum.core.review;

import com.platinum.core.review.OperatorReviewQueue.Source;
import com.platinum.core.review.OperatorReviewResolution.ProposalKind;
import com.platinum.core.review.OperatorStartupReconciliation.PendingApplication;
import com.platinum.core.review.OperatorStartupReconciliation.Report;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Plan-only application steps for the pending coordinator applications
 * in an {@link OperatorStartupReconciliation.Report} (slice 16): the
 * human already decided from evidence, so the owning coordinator must
 * RECORD that decided outcome — never re-run the ambiguous hand-off.
 * This class turns that into an explicit, ordered step list so the
 * full-tree bootstrap/menu wiring has no safety decision left to
 * invent, and executes nothing itself.
 *
 * <p>Safety shape: every step's only action is
 * {@code RECORD_DECIDED_OUTCOME_ONLY} with {@code mayAutoReplay}
 * enforced false; each step carries its preconditions (re-read the
 * current state, it must still equal the state the resolution was
 * approved against, record via the owning coordinator only, then
 * verify the entry left the queue). Stale resolutions (record moved)
 * and orphaned resolutions (no matching record) become blocked
 * items, never steps. The same entry appearing twice — or in two
 * classifications at once — is an inconsistent report and fails
 * closed. Future-dated approvals beyond a small clock-skew allowance
 * are untrustworthy and fail closed; approvals older than a day are
 * still recordable but flagged overdue for a senior operator, because
 * evidence ages. Output is bounded with omissions counted, and
 * {@code executesApplication} is enforced false: planning is not
 * applying.
 *
 * <p>Pure Java, no Bukkit/Paper types, no 5 Sleeves coupling. Trading
 * stays disabled for public use until full-tree acceptance.
 */
public final class OperatorReviewApplicationPlan {

    /** The only thing a step may ever ask a coordinator to do. */
    public enum StepAction { RECORD_DECIDED_OUTCOME_ONLY }

    /** Why a decided resolution must not be applied as a step. */
    public enum BlockReason { STALE_STATE, ORPHANED_NO_RECORD }

    /** Result of re-checking a step against the record's live state. */
    public enum Precondition {
        READY_TO_RECORD,
        BLOCKED_STATE_MOVED,
        BLOCKED_RECORD_MISSING
    }

    /** One decided outcome awaiting recording by its coordinator. */
    public record Step(Source source, UUID id, ProposalKind kind,
                       String expectedState, long approvedAtMillis,
                       boolean overdue, StepAction action,
                       boolean mayAutoReplay) {
        public Step {
            Objects.requireNonNull(source, "source");
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(kind, "kind");
            Objects.requireNonNull(expectedState, "expectedState");
            Objects.requireNonNull(action, "action");
            if (kind != ProposalKind.CONFIRM_APPLIED_FROM_EVIDENCE
                    && kind != ProposalKind.RETURN_TO_OWNER_FROM_EVIDENCE) {
                throw new IllegalArgumentException(
                        "only evidence-based resolutions become steps: "
                                + kind);
            }
            if (approvedAtMillis < 0L) {
                throw new IllegalArgumentException(
                        "approvedAtMillis must be >= 0");
            }
            if (mayAutoReplay) {
                throw new IllegalArgumentException(
                        "application plan never auto-replays ambiguous"
                                + " hand-offs; it records the decided"
                                + " outcome only");
            }
        }
    }

    /** A decided resolution that must stay blocked, with its reason. */
    public record Blocked(Source source, UUID id, ProposalKind kind,
                          String expectedState, BlockReason reason,
                          boolean mayAutoReplay) {
        public Blocked {
            Objects.requireNonNull(source, "source");
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(kind, "kind");
            Objects.requireNonNull(expectedState, "expectedState");
            Objects.requireNonNull(reason, "reason");
            if (mayAutoReplay) {
                throw new IllegalArgumentException(
                        "blocked resolutions never auto-replay ambiguous"
                                + " hand-offs");
            }
        }
    }

    /** Bounded plan; planning executes and replays nothing. */
    public record Plan(List<Step> steps, List<Blocked> blocked,
                       int omittedItems, int overdueSteps,
                       boolean executesApplication,
                       boolean mayAutoReplay) {
        public Plan {
            steps = List.copyOf(steps);
            blocked = List.copyOf(blocked);
            if (steps.size() + blocked.size() > MAX_ITEMS) {
                throw new IllegalArgumentException("plan exceeds MAX_ITEMS");
            }
            if (omittedItems < 0 || overdueSteps < 0
                    || overdueSteps > steps.size()) {
                throw new IllegalArgumentException(
                        "counts must be >= 0 and overdue within steps");
            }
            if (executesApplication) {
                throw new IllegalArgumentException(
                        "application plan is plan-only; the owning"
                                + " coordinator records the outcome");
            }
            if (mayAutoReplay) {
                throw new IllegalArgumentException(
                        "application plan never auto-replays ambiguous"
                                + " hand-offs");
            }
        }
    }

    public static final int MAX_ITEMS = 200;
    /** Approvals older than this are flagged overdue, not dropped. */
    public static final long OVERDUE_AFTER_MILLIS = 24L * 60L * 60L * 1000L;
    /** Future-dated approvals beyond this skew are untrustworthy. */
    public static final long MAX_CLOCK_SKEW_MILLIS = 60L * 1000L;

    private OperatorReviewApplicationPlan() {
    }

    /**
     * Build the step list from a startup report at {@code nowMillis}.
     * Deterministic order (source, then id); stale and orphaned
     * resolutions are blocked, never stepped. Inconsistent reports
     * (duplicate or doubly-classified entries, untrustworthy
     * approval times) fail closed by throwing.
     */
    public static Plan plan(Report report, long nowMillis) {
        Objects.requireNonNull(report, "report");
        if (nowMillis < 0L) {
            throw new IllegalArgumentException("now must be >= 0");
        }
        Set<String> seen = new HashSet<>();
        List<Step> steps = new ArrayList<>();
        for (PendingApplication pending : report.pendingApplications()) {
            claim(seen, pending, nowMillis);
            steps.add(new Step(pending.source(), pending.id(),
                    pending.kind(), pending.expectedState(),
                    pending.approvedAtMillis(),
                    nowMillis - pending.approvedAtMillis()
                            > OVERDUE_AFTER_MILLIS,
                    StepAction.RECORD_DECIDED_OUTCOME_ONLY, false));
        }
        List<Blocked> blocked = new ArrayList<>();
        for (PendingApplication stale : report.staleResolutions()) {
            claim(seen, stale, nowMillis);
            blocked.add(new Blocked(stale.source(), stale.id(),
                    stale.kind(), stale.expectedState(),
                    BlockReason.STALE_STATE, false));
        }
        for (PendingApplication orphaned : report.orphanedResolutions()) {
            claim(seen, orphaned, nowMillis);
            blocked.add(new Blocked(orphaned.source(), orphaned.id(),
                    orphaned.kind(), orphaned.expectedState(),
                    BlockReason.ORPHANED_NO_RECORD, false));
        }
        Comparator<Step> stepOrder = Comparator
                .comparing(Step::source).thenComparing(Step::id);
        steps.sort(stepOrder);
        blocked.sort(Comparator.comparing(Blocked::source)
                .thenComparing(Blocked::id));
        int omitted = Math.max(0, steps.size() + blocked.size() - MAX_ITEMS);
        int keepSteps = Math.min(steps.size(), MAX_ITEMS);
        int keepBlocked = Math.min(blocked.size(), MAX_ITEMS - keepSteps);
        List<Step> keptSteps = steps.subList(0, keepSteps);
        int overdue = 0;
        for (Step step : keptSteps) {
            if (step.overdue()) {
                overdue++;
            }
        }
        return new Plan(keptSteps, blocked.subList(0, keepBlocked),
                omitted, overdue, false, false);
    }

    /**
     * Re-check one step immediately before recording: the coordinator
     * re-reads the record and passes its current state ({@code null}
     * when the record is gone). Only an exact state match is ready;
     * anything else blocks and the entry returns to human review —
     * the decided outcome is never forced onto a moved record.
     */
    public static Precondition checkPrecondition(Step step,
                                                 String currentState) {
        Objects.requireNonNull(step, "step");
        if (currentState == null) {
            return Precondition.BLOCKED_RECORD_MISSING;
        }
        return currentState.equals(step.expectedState())
                ? Precondition.READY_TO_RECORD
                : Precondition.BLOCKED_STATE_MOVED;
    }

    private static void claim(Set<String> seen,
                              PendingApplication application,
                              long nowMillis) {
        Objects.requireNonNull(application, "application");
        if (!seen.add(application.source().name() + ":"
                + application.id())) {
            throw new IllegalArgumentException(
                    "entry classified more than once in startup report;"
                            + " refusing to plan an ambiguous application");
        }
        if (application.approvedAtMillis() < 0L
                || application.approvedAtMillis()
                        > nowMillis + MAX_CLOCK_SKEW_MILLIS) {
            throw new IllegalArgumentException(
                    "approval time is untrustworthy (negative or"
                            + " future-dated beyond clock skew)");
        }
    }
}
