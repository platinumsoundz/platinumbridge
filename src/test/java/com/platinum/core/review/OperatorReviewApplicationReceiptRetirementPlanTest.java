package com.platinum.core.review;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.platinum.core.review.OperatorReviewApplicationPlan.Step;
import com.platinum.core.review.OperatorReviewApplicationPlan.StepAction;
import com.platinum.core.review.OperatorReviewApplicationReceiptArchivePlan.Plan;
import com.platinum.core.review.OperatorReviewApplicationReceiptArchiveVerification.Result;
import com.platinum.core.review.OperatorReviewApplicationReceiptCompactionPlan.CompactionPlan;
import com.platinum.core.review.OperatorReviewApplicationReceiptCompactionVerification.Verification;
import com.platinum.core.review.OperatorReviewApplicationReceiptExport.Export;
import com.platinum.core.review.OperatorReviewApplicationReceiptRestorePlan.RestorePlan;
import com.platinum.core.review.OperatorReviewApplicationReceiptRetirementPlan.RetirementPlan;
import com.platinum.core.review.OperatorReviewApplicationVerification.Observation;
import com.platinum.core.review.OperatorReviewQueue.Source;
import com.platinum.core.review.OperatorReviewResolution.ProposalKind;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * Authored tests for the slice-25 retirement-plan prep.
 * Pure Java; evidence level implemented (unverified) until run on
 * a Java 25 host (no JDK locally).
 */
class OperatorReviewApplicationReceiptRetirementPlanTest {

    private static final long HOUR = 60L * 60L * 1000L;
    private static final long DAY = 24L * HOUR;
    private static final long NOW = 90L * DAY;
    private static final long RETENTION = 30L * DAY;
    private static final UUID OPERATOR = UUID.fromString(
            "00000000-0000-4000-8000-000000000999");
    private static final UUID VERIFIER = UUID.fromString(
            "00000000-0000-4000-8000-000000000998");
    private static final UUID COMPACTOR = UUID.fromString(
            "00000000-0000-4000-8000-000000000997");
    private static final UUID RESTORER = UUID.fromString(
            "00000000-0000-4000-8000-000000000996");
    private static final UUID COMPACTION_VERIFIER = UUID.fromString(
            "00000000-0000-4000-8000-000000000995");
    private static final UUID RETIRER = UUID.fromString(
            "00000000-0000-4000-8000-000000000994");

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

    /** Two old stuck-then-receipted records; nothing unresolved. */
    private static OperatorReviewApplicationLedger cleanLedger() {
        var ledger = new OperatorReviewApplicationLedger();
        for (int n = 1; n <= 2; n++) {
            ledger.recordVerification(step(n, NOW - 40L * DAY),
                    observed(n, "COMMITTING", true, NOW - 40L * DAY),
                    NOW - 40L * DAY);
        }
        for (int n = 1; n <= 2; n++) {
            ledger.recordVerification(step(n, NOW - 40L * DAY),
                    observed(n, "COMMITTED", false, NOW - 39L * DAY),
                    NOW - 39L * DAY);
        }
        return ledger;
    }

    private record Chain(Plan plan, Result archiveVerification,
                         List<String> archived, CompactionPlan compaction,
                         List<String> segment, Verification verification,
                         RestorePlan restore) {
    }

    private static Chain chainOf(
            OperatorReviewApplicationLedger ledger) {
        Export export = OperatorReviewApplicationReceiptExport.summarize(
                ledger.audit(), ledger.maxAuditEntries(), NOW, RETENTION);
        Plan plan = OperatorReviewApplicationReceiptArchivePlan.prepare(
                ledger.audit(), ledger.maxAuditEntries(), export, NOW,
                RETENTION, OPERATOR, export.fingerprint(),
                export.headHash());
        List<String> archived = plan.steps().stream()
                .map(step -> step.entryHash()).toList();
        Result archiveVerification =
                OperatorReviewApplicationReceiptArchiveVerification.verify(
                        ledger.audit(), ledger.maxAuditEntries(), plan,
                        archived, VERIFIER, plan.fingerprint());
        CompactionPlan compaction =
                OperatorReviewApplicationReceiptCompactionPlan.prepare(
                        ledger.audit(), ledger.maxAuditEntries(), plan,
                        archiveVerification, archived, COMPACTOR,
                        archiveVerification.fingerprint());
        List<String> segment = ledger.audit().stream()
                .map(entry -> entry.hash())
                .filter(hash -> !archived.contains(hash)).toList();
        Verification verification =
                OperatorReviewApplicationReceiptCompactionVerification
                        .verify(ledger.audit(), ledger.maxAuditEntries(),
                                plan, archiveVerification, archived,
                                compaction, segment,
                                compaction.newSegmentGenesisHash(),
                                COMPACTION_VERIFIER,
                                compaction.fingerprint());
        RestorePlan restore =
                OperatorReviewApplicationReceiptRestorePlan.dryRun(
                        ledger.audit(), ledger.maxAuditEntries(), plan,
                        archiveVerification, compaction, archived,
                        RESTORER, compaction.fingerprint());
        return new Chain(plan, archiveVerification, archived, compaction,
                segment, verification, restore);
    }

    private static RetirementPlan prepare(
            OperatorReviewApplicationLedger ledger, Chain chain,
            UUID retirer) {
        return OperatorReviewApplicationReceiptRetirementPlan.prepare(
                ledger.audit(), ledger.maxAuditEntries(), chain.plan(),
                chain.archiveVerification(), chain.archived(),
                chain.compaction(), chain.segment(),
                chain.compaction().newSegmentGenesisHash(),
                chain.verification(), chain.restore(), retirer,
                chain.verification().fingerprint(),
                chain.restore().fingerprint());
    }

    @Test
    void verifiedCompactionAndRestorePlanRetirement() {
        var ledger = cleanLedger();
        Chain chain = chainOf(ledger);
        RetirementPlan retirement = prepare(ledger, chain, RETIRER);
        assertFalse(retirement.emptyPlan());
        assertEquals(4, retirement.totalEntries());
        assertEquals(2, retirement.archivedCount());
        assertEquals(2, retirement.retainedCount());
        assertEquals(RETIRER, retirement.operatorId());
        assertEquals(COMPACTOR, retirement.compactorId());
        assertEquals(COMPACTION_VERIFIER, retirement.verifierId());
        assertEquals(RESTORER, retirement.restorerId());
        assertEquals(chain.compaction().headHash(),
                retirement.headHash());
        assertEquals(chain.compaction().newSegmentGenesisHash(),
                retirement.newSegmentGenesisHash());
        assertEquals(chain.verification().fingerprint(),
                retirement.verificationFingerprint());
        assertEquals(chain.restore().fingerprint(),
                retirement.restoreFingerprint());
        assertEquals(retirement.fingerprint(),
                prepare(ledger, chain, RETIRER).fingerprint());
        assertTrue(retirement.planOnly());
        assertTrue(retirement.humanReviewOnly());
        assertFalse(retirement.executesRetirement());
        assertFalse(retirement.deletesAnything());
        assertFalse(retirement.editsChainInPlace());
        assertFalse(retirement.mayAutoReplay());
        assertFalse(retirement.mayAutoRetry());
        assertFalse(retirement.mayAutoDelete());
        assertFalse(retirement.mayAutoRetire());
    }

    @Test
    void emptyCompactionNeedsNoRetirement() {
        var ledger = new OperatorReviewApplicationLedger();
        ledger.recordVerification(step(1, NOW - HOUR),
                observed(1, "COMMITTED", false, NOW), NOW);
        Chain chain = chainOf(ledger);
        RetirementPlan retirement = prepare(ledger, chain, RETIRER);
        assertTrue(retirement.emptyPlan());
        assertEquals(0, retirement.archivedCount());
        assertEquals(retirement.headHash(),
                retirement.newSegmentGenesisHash());
        assertTrue(retirement.lines().stream()
                .anyMatch(line -> line.contains(
                        "no-retirement-needed")));
    }

    @Test
    void fourEyesRetirementFailsClosed() {
        var ledger = cleanLedger();
        Chain chain = chainOf(ledger);
        assertThrows(IllegalArgumentException.class, () ->
                prepare(ledger, chain, COMPACTOR));
        assertThrows(IllegalArgumentException.class, () ->
                prepare(ledger, chain, COMPACTION_VERIFIER));
        assertThrows(IllegalArgumentException.class, () ->
                prepare(ledger, chain, null));
        assertThrows(IllegalArgumentException.class, () ->
                prepare(ledger, chain, new UUID(0L, 0L)));
    }

    @Test
    void confirmMismatchFailsClosed() {
        var ledger = cleanLedger();
        Chain chain = chainOf(ledger);
        assertThrows(IllegalArgumentException.class, () ->
                OperatorReviewApplicationReceiptRetirementPlan.prepare(
                        ledger.audit(), ledger.maxAuditEntries(),
                        chain.plan(), chain.archiveVerification(),
                        chain.archived(), chain.compaction(),
                        chain.segment(),
                        chain.compaction().newSegmentGenesisHash(),
                        chain.verification(), chain.restore(), RETIRER,
                        "0".repeat(64), chain.restore().fingerprint()));
        assertThrows(IllegalArgumentException.class, () ->
                OperatorReviewApplicationReceiptRetirementPlan.prepare(
                        ledger.audit(), ledger.maxAuditEntries(),
                        chain.plan(), chain.archiveVerification(),
                        chain.archived(), chain.compaction(),
                        chain.segment(),
                        chain.compaction().newSegmentGenesisHash(),
                        chain.verification(), chain.restore(), RETIRER,
                        chain.verification().fingerprint(),
                        "0".repeat(64)));
    }

    @Test
    void staleLedgerFailsClosed() {
        var ledger = cleanLedger();
        Chain chain = chainOf(ledger);
        // Ledger moved on after verification/restore: re-derivation
        // of both proofs must throw, never plan on stale evidence.
        ledger.recordVerification(step(3, NOW - HOUR),
                observed(3, "COMMITTED", false, NOW), NOW);
        assertThrows(IllegalArgumentException.class, () ->
                prepare(ledger, chain, RETIRER));
    }

    @Test
    void forgedVerificationFingerprintFailsClosed() {
        var ledger = cleanLedger();
        Chain chain = chainOf(ledger);
        Verification v = chain.verification();
        Verification forged = new Verification(v.lines(),
                v.totalEntries(), v.archivedCount(), v.retainedCount(),
                v.operatorId(), v.compactorId(), v.headHash(),
                v.compactionFingerprint(), v.newSegmentGenesisHash(),
                "f".repeat(64), v.emptyPlan(), true,
                false, false, false, false, false, false, false, false);
        assertThrows(IllegalArgumentException.class, () ->
                OperatorReviewApplicationReceiptRetirementPlan.prepare(
                        ledger.audit(), ledger.maxAuditEntries(),
                        chain.plan(), chain.archiveVerification(),
                        chain.archived(), chain.compaction(),
                        chain.segment(),
                        chain.compaction().newSegmentGenesisHash(),
                        forged, chain.restore(), RETIRER,
                        forged.fingerprint(),
                        chain.restore().fingerprint()));
    }

    @Test
    void forgedPlanInvariantsAreEnforced() {
        var ledger = cleanLedger();
        Chain chain = chainOf(ledger);
        RetirementPlan retirement = prepare(ledger, chain, RETIRER);
        // executesRetirement=true is refused by the record itself.
        assertThrows(IllegalArgumentException.class, () ->
                new RetirementPlan(retirement.lines(), 4, 2, 2,
                        RETIRER, COMPACTOR, COMPACTION_VERIFIER,
                        RESTORER, retirement.headHash(),
                        retirement.newSegmentGenesisHash(),
                        retirement.compactionFingerprint(),
                        retirement.verificationFingerprint(),
                        retirement.restoreFingerprint(),
                        retirement.fingerprint(), false, true, true,
                        true, false, false, false, false, false, false));
        // Counts that do not add up are refused.
        assertThrows(IllegalArgumentException.class, () ->
                new RetirementPlan(retirement.lines(), 4, 2, 1,
                        RETIRER, COMPACTOR, COMPACTION_VERIFIER,
                        RESTORER, retirement.headHash(),
                        retirement.newSegmentGenesisHash(),
                        retirement.compactionFingerprint(),
                        retirement.verificationFingerprint(),
                        retirement.restoreFingerprint(),
                        retirement.fingerprint(), false, true, true,
                        false, false, false, false, false, false,
                        false));
        // Retirer == compactor is refused by the record itself.
        assertThrows(IllegalArgumentException.class, () ->
                new RetirementPlan(retirement.lines(), 4, 2, 2,
                        COMPACTOR, COMPACTOR, COMPACTION_VERIFIER,
                        RESTORER, retirement.headHash(),
                        retirement.newSegmentGenesisHash(),
                        retirement.compactionFingerprint(),
                        retirement.verificationFingerprint(),
                        retirement.restoreFingerprint(),
                        retirement.fingerprint(), false, true, true,
                        false, false, false, false, false, false,
                        false));
    }
}
