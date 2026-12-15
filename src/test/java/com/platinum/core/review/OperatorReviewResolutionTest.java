package com.platinum.core.review;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.platinum.core.review.OperatorReviewQueue.Action;
import com.platinum.core.review.OperatorReviewQueue.Entry;
import com.platinum.core.review.OperatorReviewQueue.Severity;
import com.platinum.core.review.OperatorReviewQueue.Source;
import com.platinum.core.review.OperatorReviewResolution.Decision;
import com.platinum.core.review.OperatorReviewResolution.DecisionRequest;
import com.platinum.core.review.OperatorReviewResolution.Outcome;
import com.platinum.core.review.OperatorReviewResolution.Proposal;
import com.platinum.core.review.OperatorReviewResolution.ProposalKind;
import com.platinum.core.review.OperatorReviewResolution.Status;
import com.platinum.core.review.OperatorReviewResolutionLedger.AuditEntry;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * Authored tests for operator review resolution rules + ledger. Pure
 * Java; evidence level implemented (unverified) until run on a Java 25
 * host (no JDK locally).
 */
class OperatorReviewResolutionTest {

    private static final String HASH = "b".repeat(64);
    private static final long NOW = 10_000_000L;

    private static UUID id(int n) {
        return UUID.fromString(String.format("00000000-0000-4000-8000-%012d", n));
    }

    private static Entry entry(Severity severity, String state) {
        return new Entry(Source.TRADE_ESCROW, id(1), severity, state, 60_000L,
                Action.HUMAN_REVIEW_ONLY);
    }

    private static Proposal proposal(ProposalKind kind, UUID proposer, String evidence) {
        return new Proposal(Source.TRADE_ESCROW, id(1), "REVIEW_REQUIRED", kind,
                proposer, evidence, "inspected the escrow journal and inventory",
                NOW - 1_000L);
    }

    private static DecisionRequest approve(UUID operator) {
        return new DecisionRequest(Decision.APPROVE, operator,
                "evidence checked independently", NOW);
    }

    @Test
    void ambiguousEvidenceResolutionApprovedFourEyesNeverReplay() {
        var ledger = new OperatorReviewResolutionLedger();
        Outcome outcome = ledger.resolve(entry(Severity.AMBIGUOUS, "REVIEW_REQUIRED"),
                proposal(ProposalKind.CONFIRM_APPLIED_FROM_EVIDENCE, id(10), HASH),
                approve(id(11)), NOW);
        assertEquals(Status.APPROVED_FOR_COORDINATOR, outcome.status());
        assertTrue(outcome.coordinatorMustApply());
        assertTrue(outcome.terminalResolution());
        assertFalse(outcome.mayAutoReplay());
        assertFalse(outcome.staysInReview());
        assertTrue(ledger.terminalResolution(Source.TRADE_ESCROW, id(1)).isPresent());
        assertTrue(OperatorReviewResolutionLedger.verifyChain(ledger.audit()));
    }

    @Test
    void replayProposalIsAlwaysRefusedEvenWhenApproved() {
        var ledger = new OperatorReviewResolutionLedger();
        Outcome outcome = ledger.resolve(entry(Severity.AMBIGUOUS, "REVIEW_REQUIRED"),
                proposal(ProposalKind.REPLAY_HANDOFF, id(10), HASH),
                approve(id(11)), NOW);
        assertEquals(Status.RULE_REJECTED_FAIL_CLOSED, outcome.status());
        assertEquals("never-auto-replay-ambiguous", outcome.code());
        assertTrue(outcome.staysInReview());
        assertTrue(ledger.terminalResolution(Source.TRADE_ESCROW, id(1)).isEmpty());
    }

    @Test
    void ambiguousNeedsFourEyesAndEvidenceStuckNeedsEvidenceOnly() {
        var ledger = new OperatorReviewResolutionLedger();
        Outcome sameOperator = ledger.resolve(
                entry(Severity.AMBIGUOUS, "REVIEW_REQUIRED"),
                proposal(ProposalKind.RETURN_TO_OWNER_FROM_EVIDENCE, id(10), HASH),
                approve(id(10)), NOW);
        assertEquals("four-eyes-required", sameOperator.code());

        Outcome noEvidence = ledger.resolve(
                entry(Severity.AMBIGUOUS, "REVIEW_REQUIRED"),
                proposal(ProposalKind.RETURN_TO_OWNER_FROM_EVIDENCE, id(10), null),
                approve(id(11)), NOW);
        assertEquals("evidence-required", noEvidence.code());

        var stuck = new Entry(Source.TRADE_ESCROW, id(1), Severity.STUCK,
                "REVIEW_REQUIRED", 3_600_000L, Action.HUMAN_REVIEW_ONLY);
        Outcome stuckSameOperator = ledger.resolve(stuck,
                proposal(ProposalKind.RETURN_TO_OWNER_FROM_EVIDENCE, id(10), HASH),
                approve(id(10)), NOW);
        assertEquals(Status.APPROVED_FOR_COORDINATOR, stuckSameOperator.status());
    }

    @Test
    void rejectionStaysInReviewAndDoesNotConsumeExactlyOnceSlot() {
        var ledger = new OperatorReviewResolutionLedger();
        Outcome rejected = ledger.resolve(entry(Severity.AMBIGUOUS, "REVIEW_REQUIRED"),
                proposal(ProposalKind.CONFIRM_APPLIED_FROM_EVIDENCE, id(10), HASH),
                new DecisionRequest(Decision.REJECT, id(11),
                        "evidence is not convincing yet", NOW), NOW);
        assertEquals(Status.REJECTED_STAYS_IN_REVIEW, rejected.status());
        assertTrue(rejected.staysInReview());

        Outcome approved = ledger.resolve(entry(Severity.AMBIGUOUS, "REVIEW_REQUIRED"),
                proposal(ProposalKind.CONFIRM_APPLIED_FROM_EVIDENCE, id(10), HASH),
                approve(id(11)), NOW);
        assertEquals(Status.APPROVED_FOR_COORDINATOR, approved.status());
        assertEquals(2, ledger.audit().size());
    }

    @Test
    void exactlyOnceExactRetryIdempotentDifferentResolutionConflicts() {
        var ledger = new OperatorReviewResolutionLedger();
        var e = entry(Severity.AMBIGUOUS, "REVIEW_REQUIRED");
        ledger.resolve(e,
                proposal(ProposalKind.CONFIRM_APPLIED_FROM_EVIDENCE, id(10), HASH),
                approve(id(11)), NOW);

        Outcome retry = ledger.resolve(e,
                proposal(ProposalKind.CONFIRM_APPLIED_FROM_EVIDENCE, id(10), HASH),
                approve(id(12)), NOW);
        assertEquals(Status.ALREADY_RESOLVED_IDEMPOTENT, retry.status());
        assertFalse(retry.coordinatorMustApply());
        assertEquals(1, ledger.audit().size()); // exact retry appends nothing

        Outcome conflict = ledger.resolve(e,
                proposal(ProposalKind.RETURN_TO_OWNER_FROM_EVIDENCE, id(10), HASH),
                approve(id(11)), NOW);
        assertEquals(Status.CONFLICTING_RESOLUTION_FAIL_CLOSED, conflict.status());
        assertFalse(conflict.coordinatorMustApply());
        assertEquals(ProposalKind.CONFIRM_APPLIED_FROM_EVIDENCE,
                ledger.terminalResolution(Source.TRADE_ESCROW, id(1))
                        .orElseThrow().kind());
        assertEquals(2, ledger.audit().size()); // conflict attempt audited
        assertTrue(OperatorReviewResolutionLedger.verifyChain(ledger.audit()));
    }

    @Test
    void staleExpiredAndClockSkewedProposalsFailClosed() {
        var ledger = new OperatorReviewResolutionLedger();
        Outcome stale = ledger.resolve(entry(Severity.AMBIGUOUS, "COMMITTING"),
                proposal(ProposalKind.CONFIRM_APPLIED_FROM_EVIDENCE, id(10), HASH),
                approve(id(11)), NOW);
        assertEquals("stale-state", stale.code());

        var expired = new Proposal(Source.TRADE_ESCROW, id(1), "REVIEW_REQUIRED",
                ProposalKind.CONFIRM_APPLIED_FROM_EVIDENCE, id(10), HASH,
                "inspected the escrow journal and inventory",
                NOW - OperatorReviewResolution.PROPOSAL_TTL_MILLIS - 1L);
        assertEquals("proposal-expired", ledger.resolve(
                entry(Severity.AMBIGUOUS, "REVIEW_REQUIRED"), expired,
                approve(id(11)), NOW).code());

        var future = new Proposal(Source.TRADE_ESCROW, id(1), "REVIEW_REQUIRED",
                ProposalKind.CONFIRM_APPLIED_FROM_EVIDENCE, id(10), HASH,
                "inspected the escrow journal and inventory",
                NOW + OperatorReviewResolution.MAX_CLOCK_SKEW_MILLIS + 1L);
        assertEquals("clock-untrusted", ledger.resolve(
                entry(Severity.AMBIGUOUS, "REVIEW_REQUIRED"), future,
                approve(id(11)), NOW).code());
        assertTrue(ledger.terminalResolution(Source.TRADE_ESCROW, id(1)).isEmpty());
    }

    @Test
    void conflictAndClockSkewSeveritiesCannotBeSettledByEvidence() {
        var ledger = new OperatorReviewResolutionLedger();
        for (Severity severity : List.of(Severity.CONFLICT, Severity.CLOCK_SKEW)) {
            Outcome outcome = ledger.resolve(entry(severity, "REVIEW_REQUIRED"),
                    proposal(ProposalKind.CONFIRM_APPLIED_FROM_EVIDENCE, id(10), HASH),
                    approve(id(11)), NOW);
            assertEquals("severity-not-resolvable-by-evidence", outcome.code());
        }
        Outcome escalated = ledger.resolve(entry(Severity.CONFLICT, "REVIEW_REQUIRED"),
                proposal(ProposalKind.ESCALATE, id(10), null), approve(id(10)), NOW);
        assertEquals(Status.APPROVED_FOR_COORDINATOR, escalated.status());
        assertTrue(escalated.staysInReview());
        assertFalse(escalated.terminalResolution());
        assertTrue(ledger.terminalResolution(Source.TRADE_ESCROW, id(1)).isEmpty());
    }

    @Test
    void auditChainDetectsTamperingAndFullAuditFailsClosed() {
        var ledger = new OperatorReviewResolutionLedger(1);
        var e = entry(Severity.AMBIGUOUS, "REVIEW_REQUIRED");
        ledger.resolve(e, proposal(ProposalKind.KEEP_IN_REVIEW, id(10), null),
                approve(id(10)), NOW);
        Outcome full = ledger.resolve(e,
                proposal(ProposalKind.CONFIRM_APPLIED_FROM_EVIDENCE, id(10), HASH),
                approve(id(11)), NOW);
        assertEquals("audit-full-fail-closed", full.code());
        assertTrue(ledger.terminalResolution(Source.TRADE_ESCROW, id(1)).isEmpty());

        List<AuditEntry> tampered = new ArrayList<>(ledger.audit());
        AuditEntry first = tampered.get(0);
        tampered.set(0, new AuditEntry(first.seq(), first.source(), first.id(),
                first.expectedState(), ProposalKind.CONFIRM_APPLIED_FROM_EVIDENCE,
                first.decision(), first.proposerId(), first.operatorId(),
                first.evidenceFingerprint(), first.status(), first.code(),
                first.reason(), first.atMillis(), first.prevHash(), first.hash()));
        assertTrue(OperatorReviewResolutionLedger.verifyChain(ledger.audit()));
        assertFalse(OperatorReviewResolutionLedger.verifyChain(tampered));
    }

    @Test
    void malformedProposalsAndReplayOutcomesCannotBeConstructed() {
        assertThrows(IllegalArgumentException.class, () -> new Proposal(
                Source.TRADE_ESCROW, id(1), "REVIEW_REQUIRED",
                ProposalKind.CONFIRM_APPLIED_FROM_EVIDENCE, id(10), "not-a-hash",
                "inspected the escrow journal and inventory", NOW));
        assertThrows(IllegalArgumentException.class, () -> new Proposal(
                Source.TRADE_ESCROW, id(1), "REVIEW_REQUIRED",
                ProposalKind.CONFIRM_APPLIED_FROM_EVIDENCE, id(10), HASH,
                "short", NOW));
        assertThrows(IllegalArgumentException.class, () -> new Outcome(
                Status.APPROVED_FOR_COORDINATOR, "replay", true, true, false, true));
    }
}
