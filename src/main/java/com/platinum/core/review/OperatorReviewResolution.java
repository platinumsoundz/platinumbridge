package com.platinum.core.review;

import com.platinum.core.review.OperatorReviewQueue.Entry;
import com.platinum.core.review.OperatorReviewQueue.Severity;
import com.platinum.core.review.OperatorReviewQueue.Source;
import java.util.Objects;
import java.util.UUID;

/**
 * Resolution rules for one {@link OperatorReviewQueue} entry: how a human
 * operator may approve or reject a proposed resolution, and what the
 * owning coordinator is then allowed to do.
 *
 * <p>Safety contract, in order of importance:
 * <ul>
 *   <li><b>Never auto-replay.</b> An ambiguous hand-off may already have
 *       happened. Approving a resolution only ever authorises the owning
 *       coordinator to record an evidence-based outcome (confirm applied,
 *       or return to owner from evidence that it was not applied) — it
 *       never re-runs the hand-off. {@link ProposalKind#REPLAY_HANDOFF}
 *       exists so the request can be named and refused, not executed.</li>
 *   <li><b>Fail closed.</b> Stale state, expired proposals, untrusted
 *       clocks, missing evidence, and severity classes that evidence
 *       cannot settle (conflicting duplicates, clock skew) all stay in
 *       review.</li>
 *   <li><b>Four eyes for ambiguous outcomes.</b> The operator approving
 *       an {@link Severity#AMBIGUOUS} resolution must differ from the
 *       proposer.</li>
 *   <li><b>Rejection is not resolution.</b> Rejecting a proposal leaves
 *       the entry in review and does not consume its exactly-once
 *       resolution slot (see {@link OperatorReviewResolutionLedger}).</li>
 * </ul>
 *
 * <p>Pure Java, no Bukkit/Paper types, no 5 Sleeves coupling. This class
 * decides; it does not deliver, return, or mutate any record.
 */
public final class OperatorReviewResolution {

    public enum ProposalKind {
        /** Evidence shows the hand-off did happen: record it, do not redo it. */
        CONFIRM_APPLIED_FROM_EVIDENCE,
        /** Evidence shows the hand-off did not happen: return to owner. */
        RETURN_TO_OWNER_FROM_EVIDENCE,
        /** Explicitly leave the entry in review (non-terminal). */
        KEEP_IN_REVIEW,
        /** Hand the entry to a senior operator (non-terminal). */
        ESCALATE,
        /** Re-run the ambiguous hand-off. Always refused; see class doc. */
        REPLAY_HANDOFF
    }

    public enum Decision { APPROVE, REJECT }

    public enum Status {
        APPROVED_FOR_COORDINATOR,
        REJECTED_STAYS_IN_REVIEW,
        RULE_REJECTED_FAIL_CLOSED,
        ALREADY_RESOLVED_IDEMPOTENT,
        CONFLICTING_RESOLUTION_FAIL_CLOSED
    }

    /** A proposal is only decidable briefly, against the state it saw. */
    public static final long PROPOSAL_TTL_MILLIS = 15L * 60L * 1000L;
    /** Timestamps further than this ahead of {@code now} are untrusted. */
    public static final long MAX_CLOCK_SKEW_MILLIS = 60L * 1000L;
    public static final int MIN_REASON_LENGTH = 8;
    public static final int MAX_REASON_LENGTH = 280;

    /**
     * @param expectedState the queue entry state the proposer observed;
     *        approval against any other state is stale and refused
     * @param evidenceFingerprint SHA-256 hex of the evidence bundle the
     *        proposer inspected, or {@code null} for non-evidence kinds
     */
    public record Proposal(Source source, UUID id, String expectedState,
                           ProposalKind kind, UUID proposerId,
                           String evidenceFingerprint, String reason,
                           long proposedAtMillis) {
        public Proposal {
            Objects.requireNonNull(source, "source");
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(kind, "kind");
            Objects.requireNonNull(proposerId, "proposerId");
            requireState(expectedState);
            requireReason(reason);
            if (evidenceFingerprint != null
                    && !evidenceFingerprint.matches("[0-9a-f]{64}")) {
                throw new IllegalArgumentException(
                        "evidenceFingerprint must be lowercase SHA-256 hex");
            }
            if (proposedAtMillis < 0L) {
                throw new IllegalArgumentException("proposedAtMillis must be >= 0");
            }
        }

        public boolean isEvidenceBased() {
            return kind == ProposalKind.CONFIRM_APPLIED_FROM_EVIDENCE
                    || kind == ProposalKind.RETURN_TO_OWNER_FROM_EVIDENCE;
        }
    }

    public record DecisionRequest(Decision decision, UUID operatorId,
                                  String reason, long decidedAtMillis) {
        public DecisionRequest {
            Objects.requireNonNull(decision, "decision");
            Objects.requireNonNull(operatorId, "operatorId");
            requireReason(reason);
            if (decidedAtMillis < 0L) {
                throw new IllegalArgumentException("decidedAtMillis must be >= 0");
            }
        }
    }

    /**
     * @param mayAutoReplay always {@code false}; enforced in the compact
     *        constructor so no future caller can construct a replay permit
     * @param terminalResolution true only for an approved evidence-based
     *        outcome, which consumes the entry's exactly-once slot
     */
    public record Outcome(Status status, String code, boolean mayAutoReplay,
                          boolean coordinatorMustApply, boolean staysInReview,
                          boolean terminalResolution) {
        public Outcome {
            Objects.requireNonNull(status, "status");
            Objects.requireNonNull(code, "code");
            if (mayAutoReplay) {
                throw new IllegalArgumentException(
                        "ambiguous hand-offs are never auto-replayed");
            }
            if (terminalResolution && staysInReview) {
                throw new IllegalArgumentException(
                        "a terminal resolution cannot stay in review");
            }
        }
    }

    private OperatorReviewResolution() {
    }

    public static Outcome evaluate(Entry entry, Proposal proposal,
                                   DecisionRequest request, long nowMillis) {
        Objects.requireNonNull(entry, "entry");
        Objects.requireNonNull(proposal, "proposal");
        Objects.requireNonNull(request, "request");
        if (nowMillis < 0L) {
            throw new IllegalArgumentException("nowMillis must be >= 0");
        }
        if (proposal.source() != entry.source() || !proposal.id().equals(entry.id())) {
            return failClosed("proposal-entry-mismatch");
        }
        if (!proposal.expectedState().equals(entry.state())) {
            return failClosed("stale-state");
        }
        if (proposal.proposedAtMillis() > nowMillis + MAX_CLOCK_SKEW_MILLIS
                || request.decidedAtMillis() > nowMillis + MAX_CLOCK_SKEW_MILLIS
                || request.decidedAtMillis() < proposal.proposedAtMillis()) {
            return failClosed("clock-untrusted");
        }
        if (nowMillis - proposal.proposedAtMillis() > PROPOSAL_TTL_MILLIS
                || request.decidedAtMillis() - proposal.proposedAtMillis()
                        > PROPOSAL_TTL_MILLIS) {
            return failClosed("proposal-expired");
        }
        if (request.decision() == Decision.REJECT) {
            return new Outcome(Status.REJECTED_STAYS_IN_REVIEW, "operator-rejected",
                    false, false, true, false);
        }
        // From here the operator approved; the rules may still refuse.
        if (proposal.kind() == ProposalKind.REPLAY_HANDOFF) {
            return failClosed("never-auto-replay-ambiguous");
        }
        if (!proposal.isEvidenceBased()) {
            // KEEP_IN_REVIEW / ESCALATE: approved, audited, non-terminal.
            return new Outcome(Status.APPROVED_FOR_COORDINATOR,
                    proposal.kind() == ProposalKind.ESCALATE
                            ? "escalated" : "kept-in-review",
                    false, false, true, false);
        }
        if (entry.severity() == Severity.CONFLICT
                || entry.severity() == Severity.CLOCK_SKEW) {
            // Conflicting duplicates must be reconciled at the source and
            // a skewed clock fixed first; evidence about the hand-off
            // cannot settle either.
            return failClosed("severity-not-resolvable-by-evidence");
        }
        if (proposal.evidenceFingerprint() == null) {
            return failClosed("evidence-required");
        }
        if (entry.severity() == Severity.AMBIGUOUS
                && proposal.proposerId().equals(request.operatorId())) {
            return failClosed("four-eyes-required");
        }
        return new Outcome(Status.APPROVED_FOR_COORDINATOR,
                "approved-evidence-resolution", false, true, false, true);
    }

    static Outcome failClosed(String code) {
        return new Outcome(Status.RULE_REJECTED_FAIL_CLOSED, code,
                false, false, true, false);
    }

    private static void requireState(String state) {
        Objects.requireNonNull(state, "expectedState");
        if (state.isBlank() || state.length() > 128 || state.indexOf('|') >= 0
                || state.chars().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException("expectedState is not a clean state label");
        }
    }

    private static void requireReason(String reason) {
        Objects.requireNonNull(reason, "reason");
        if (reason.length() < MIN_REASON_LENGTH
                || reason.length() > MAX_REASON_LENGTH
                || reason.indexOf('|') >= 0
                || reason.chars().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException(
                    "reason must be " + MIN_REASON_LENGTH + ".." + MAX_REASON_LENGTH
                            + " clean characters (audited verbatim)");
        }
    }
}
