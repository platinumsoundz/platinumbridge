package com.platinum.core.review;

import com.platinum.core.review.OperatorReviewApplicationPlan.Plan;
import com.platinum.core.review.OperatorReviewApplicationPlan.Step;
import com.platinum.core.review.OperatorReviewQueue.Source;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Post-application verification for an
 * {@link OperatorReviewApplicationPlan} (slice 17): after the owning
 * coordinator was asked to RECORD a decided outcome, this checks —
 * read-only — whether each step actually closed. It applies, retries
 * and replays nothing itself.
 *
 * <p>Safety shape: a step counts as {@code CLOSED_CONFIRMED} only
 * when the record is no longer queued AND its state has moved on
 * from the state the resolution was approved against. Every other
 * shape stays with a human: still queued (the recording may not have
 * happened — never auto-retry it, because a retry could double-record
 * or, worse, be mistaken for re-running the hand-off), record missing
 * (disappearance is not proof of closure), state unchanged but no
 * longer queued (inconsistent snapshot), or simply not observed yet.
 * Blocked and omitted plan items keep operator attention required:
 * verification of the kept steps never silently closes them.
 * Duplicate observations, observations for entries that were not
 * steps, and future-dated observations beyond a small clock-skew
 * allowance are inconsistent snapshots and fail closed.
 * {@code mayAutoReplay} and {@code mayAutoRetry} are enforced false
 * throughout: the only next actions are {@code NONE_CLOSED} and
 * {@code HUMAN_REVIEW_ONLY}.
 *
 * <p>Pure Java, no Bukkit/Paper types, no 5 Sleeves coupling. Trading
 * stays disabled for public use until full-tree acceptance.
 */
public final class OperatorReviewApplicationVerification {

    /** What verification found for one planned step. */
    public enum Finding {
        CLOSED_CONFIRMED,
        STILL_QUEUED,
        RECORD_MISSING_UNCONFIRMED,
        STATE_UNCHANGED_NOT_QUEUED,
        NOT_OBSERVED
    }

    /** The only things a finding may ask for next. */
    public enum NextAction { NONE_CLOSED, HUMAN_REVIEW_ONLY }

    /** One read-only look at a step's record after application. */
    public record Observation(Source source, UUID id,
                              String currentState, boolean stillQueued,
                              long observedAtMillis) {
        public Observation {
            Objects.requireNonNull(source, "source");
            Objects.requireNonNull(id, "id");
            if (currentState != null && currentState.isBlank()) {
                throw new IllegalArgumentException(
                        "currentState must be null (record gone) or"
                                + " non-blank");
            }
            if (observedAtMillis < 0L) {
                throw new IllegalArgumentException(
                        "observedAtMillis must be >= 0");
            }
        }
    }

    /** Verification outcome for one step; never a retry instruction. */
    public record Outcome(Source source, UUID id, Finding finding,
                          NextAction nextAction, boolean mayAutoReplay,
                          boolean mayAutoRetry) {
        public Outcome {
            Objects.requireNonNull(source, "source");
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(finding, "finding");
            Objects.requireNonNull(nextAction, "nextAction");
            boolean closed = finding == Finding.CLOSED_CONFIRMED;
            if (closed != (nextAction == NextAction.NONE_CLOSED)) {
                throw new IllegalArgumentException(
                        "only a confirmed closure needs no next action;"
                                + " everything else is human review only");
            }
            if (mayAutoReplay || mayAutoRetry) {
                throw new IllegalArgumentException(
                        "application verification never auto-replays or"
                                + " auto-retries ambiguous hand-offs");
            }
        }
    }

    /** Bounded verification summary; verifies and applies nothing. */
    public record Report(List<Outcome> outcomes, int closedConfirmed,
                         int needsHumanReview, int blockedItems,
                         int omittedItems,
                         boolean requiresOperatorAttention,
                         boolean mayAutoReplay, boolean mayAutoRetry) {
        public Report {
            outcomes = List.copyOf(outcomes);
            if (outcomes.size() > OperatorReviewApplicationPlan.MAX_ITEMS) {
                throw new IllegalArgumentException(
                        "report exceeds MAX_ITEMS");
            }
            if (closedConfirmed < 0 || needsHumanReview < 0
                    || blockedItems < 0 || omittedItems < 0
                    || closedConfirmed + needsHumanReview
                            != outcomes.size()) {
                throw new IllegalArgumentException(
                        "counts must be >= 0 and cover every outcome");
            }
            long closed = outcomes.stream()
                    .filter(o -> o.finding() == Finding.CLOSED_CONFIRMED)
                    .count();
            if (closed != closedConfirmed) {
                throw new IllegalArgumentException(
                        "closedConfirmed must match the outcomes");
            }
            boolean attention = needsHumanReview > 0 || blockedItems > 0
                    || omittedItems > 0;
            if (attention != requiresOperatorAttention) {
                throw new IllegalArgumentException(
                        "requiresOperatorAttention must match the"
                                + " report contents");
            }
            if (mayAutoReplay || mayAutoRetry) {
                throw new IllegalArgumentException(
                        "application verification never auto-replays or"
                                + " auto-retries ambiguous hand-offs");
            }
        }
    }

    /** Future-dated observations beyond this skew are untrustworthy. */
    public static final long MAX_CLOCK_SKEW_MILLIS = 60L * 1000L;

    private OperatorReviewApplicationVerification() {
    }

    /**
     * Verify {@code plan}'s steps against post-application
     * {@code observations} at {@code nowMillis}, in plan order.
     * Steps without an observation are {@code NOT_OBSERVED}, never
     * assumed closed. Inconsistent snapshots (duplicate or non-step
     * observations, untrustworthy observation times) fail closed by
     * throwing.
     */
    public static Report verify(Plan plan,
                                List<Observation> observations,
                                long nowMillis) {
        Objects.requireNonNull(plan, "plan");
        Objects.requireNonNull(observations, "observations");
        if (nowMillis < 0L) {
            throw new IllegalArgumentException("now must be >= 0");
        }
        Map<String, Step> stepsByKey = new HashMap<>();
        for (Step step : plan.steps()) {
            stepsByKey.put(key(step.source(), step.id()), step);
        }
        Map<String, Observation> byKey = new HashMap<>();
        for (Observation observation : observations) {
            Objects.requireNonNull(observation, "observation");
            String key = key(observation.source(), observation.id());
            if (!stepsByKey.containsKey(key)) {
                throw new IllegalArgumentException(
                        "observation for an entry that was not a plan"
                                + " step; refusing to verify an"
                                + " inconsistent snapshot");
            }
            if (byKey.putIfAbsent(key, observation) != null) {
                throw new IllegalArgumentException(
                        "duplicate observation for one step; refusing"
                                + " to verify an inconsistent snapshot");
            }
            if (observation.observedAtMillis()
                    > nowMillis + MAX_CLOCK_SKEW_MILLIS) {
                throw new IllegalArgumentException(
                        "observation time is untrustworthy"
                                + " (future-dated beyond clock skew)");
            }
        }
        List<Outcome> outcomes = new ArrayList<>();
        int closed = 0;
        for (Step step : plan.steps()) {
            Observation observation =
                    byKey.get(key(step.source(), step.id()));
            Finding finding = finding(step, observation);
            if (finding == Finding.CLOSED_CONFIRMED) {
                closed++;
            }
            outcomes.add(new Outcome(step.source(), step.id(), finding,
                    finding == Finding.CLOSED_CONFIRMED
                            ? NextAction.NONE_CLOSED
                            : NextAction.HUMAN_REVIEW_ONLY,
                    false, false));
        }
        int needsHuman = outcomes.size() - closed;
        boolean attention = needsHuman > 0 || !plan.blocked().isEmpty()
                || plan.omittedItems() > 0;
        return new Report(outcomes, closed, needsHuman,
                plan.blocked().size(), plan.omittedItems(), attention,
                false, false);
    }

    private static Finding finding(Step step, Observation observation) {
        if (observation == null) {
            return Finding.NOT_OBSERVED;
        }
        if (observation.stillQueued()) {
            return Finding.STILL_QUEUED;
        }
        if (observation.currentState() == null) {
            return Finding.RECORD_MISSING_UNCONFIRMED;
        }
        return observation.currentState().equals(step.expectedState())
                ? Finding.STATE_UNCHANGED_NOT_QUEUED
                : Finding.CLOSED_CONFIRMED;
    }

    private static String key(Source source, UUID id) {
        return source.name() + ":" + id;
    }
}
