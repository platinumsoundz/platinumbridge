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
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Authored tests for the operator-review resolution ledger file store.
 * Pure Java; evidence level implemented (unverified) until run on a
 * Java 25 host (no JDK locally).
 */
class OperatorReviewResolutionLedgerStoreTest {

    private static final String HASH = "b".repeat(64);
    private static final long NOW = 10_000_000L;

    @TempDir
    Path dir;

    private Path file() {
        return dir.resolve("resolution-ledger.txt");
    }

    private Path backup() {
        return dir.resolve("resolution-ledger.txt.bak");
    }

    private static UUID id(int n) {
        return UUID.fromString(String.format("00000000-0000-4000-8000-%012d", n));
    }

    private static Entry entry() {
        return new Entry(Source.TRADE_ESCROW, id(1), Severity.AMBIGUOUS,
                "REVIEW_REQUIRED", 60_000L, Action.HUMAN_REVIEW_ONLY);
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
    void approvedResolutionPersistsExactlyOnceAcrossRestart() throws IOException {
        var store = new OperatorReviewResolutionLedgerStore(file());
        Outcome outcome = store.resolve(entry(),
                proposal(ProposalKind.CONFIRM_APPLIED_FROM_EVIDENCE, id(10), HASH),
                approve(id(11)), NOW);
        assertEquals(Status.APPROVED_FOR_COORDINATOR, outcome.status());
        assertTrue(outcome.coordinatorMustApply());
        assertFalse(outcome.mayAutoReplay());

        var reopened = new OperatorReviewResolutionLedgerStore(file());
        assertEquals(1, reopened.size());
        assertEquals(store.audit(), reopened.audit());
        assertTrue(OperatorReviewResolutionLedger.verifyChain(reopened.audit()));
        assertEquals(ProposalKind.CONFIRM_APPLIED_FROM_EVIDENCE,
                reopened.terminalResolution(Source.TRADE_ESCROW, id(1))
                        .orElseThrow().kind());

        // Exact retry after restart appends and applies nothing again.
        Outcome retry = reopened.resolve(entry(),
                proposal(ProposalKind.CONFIRM_APPLIED_FROM_EVIDENCE, id(10), HASH),
                approve(id(12)), NOW);
        assertEquals(Status.ALREADY_RESOLVED_IDEMPOTENT, retry.status());
        assertFalse(retry.coordinatorMustApply());
        assertEquals(1, reopened.size());

        // A different resolution conflicts; the attempt is persisted and
        // the original terminal still stands after another restart.
        Outcome conflict = reopened.resolve(entry(),
                proposal(ProposalKind.RETURN_TO_OWNER_FROM_EVIDENCE, id(10), HASH),
                approve(id(11)), NOW);
        assertEquals(Status.CONFLICTING_RESOLUTION_FAIL_CLOSED, conflict.status());
        var again = new OperatorReviewResolutionLedgerStore(file());
        assertEquals(2, again.size());
        assertEquals(ProposalKind.CONFIRM_APPLIED_FROM_EVIDENCE,
                again.terminalResolution(Source.TRADE_ESCROW, id(1))
                        .orElseThrow().kind());
    }

    @Test
    void replayRefusalAndRejectionPersistWithoutConsumingSlot() throws IOException {
        var store = new OperatorReviewResolutionLedgerStore(file());
        Outcome replay = store.resolve(entry(),
                proposal(ProposalKind.REPLAY_HANDOFF, id(10), HASH),
                approve(id(11)), NOW);
        assertEquals("never-auto-replay-ambiguous", replay.code());
        Outcome rejected = store.resolve(entry(),
                proposal(ProposalKind.CONFIRM_APPLIED_FROM_EVIDENCE, id(10), HASH),
                new DecisionRequest(Decision.REJECT, id(11),
                        "evidence is not convincing yet", NOW), NOW);
        assertEquals(Status.REJECTED_STAYS_IN_REVIEW, rejected.status());
        // Four-eyes refusal is audited too, slot still open.
        Outcome sameOperator = store.resolve(entry(),
                proposal(ProposalKind.CONFIRM_APPLIED_FROM_EVIDENCE, id(10), HASH),
                approve(id(10)), NOW);
        assertEquals("four-eyes-required", sameOperator.code());

        var reopened = new OperatorReviewResolutionLedgerStore(file());
        assertEquals(3, reopened.size());
        assertTrue(reopened.terminalResolution(Source.TRADE_ESCROW, id(1)).isEmpty());
        Outcome approved = reopened.resolve(entry(),
                proposal(ProposalKind.CONFIRM_APPLIED_FROM_EVIDENCE, id(10), HASH),
                approve(id(11)), NOW);
        assertEquals(Status.APPROVED_FOR_COORDINATOR, approved.status());
        assertEquals(4, new OperatorReviewResolutionLedgerStore(file()).size());
    }

    @Test
    void corruptMissingOrRolledBackPrimaryRecoversBackup() throws IOException {
        var store = new OperatorReviewResolutionLedgerStore(file());
        store.resolve(entry(), proposal(ProposalKind.KEEP_IN_REVIEW, id(10), null),
                approve(id(10)), NOW);
        store.resolve(entry(),
                proposal(ProposalKind.CONFIRM_APPLIED_FROM_EVIDENCE, id(10), HASH),
                approve(id(11)), NOW);
        // .bak now holds the one-entry (pre-terminal) history.
        String twoEntries = Files.readString(file(), StandardCharsets.UTF_8);
        String oneEntry = Files.readString(backup(), StandardCharsets.UTF_8);

        Files.writeString(file(), "PB-ORRL/1|tampered\n", StandardCharsets.UTF_8);
        var recovered = new OperatorReviewResolutionLedgerStore(file());
        assertTrue(recovered.recoveredFromBackup());
        assertEquals(1, recovered.size());

        // Restore the two-entry primary (backup is its prefix), then
        // simulate deletion and rollback/truncation of the primary:
        // neither may resurrect the resolved entry as unresolved
        // beyond what the backup itself holds.
        Files.writeString(file(), twoEntries, StandardCharsets.UTF_8);
        Files.delete(file());
        var missing = new OperatorReviewResolutionLedgerStore(file());
        assertTrue(missing.recoveredFromBackup());
        assertEquals(1, missing.size());

        Files.writeString(file(), "", StandardCharsets.UTF_8);
        var truncated = new OperatorReviewResolutionLedgerStore(file());
        assertTrue(truncated.recoveredFromBackup());
        assertEquals(1, truncated.size());

        // Rolled back to the one-entry prefix while .bak holds two:
        // the newer backup wins.
        Files.writeString(backup(), twoEntries, StandardCharsets.UTF_8);
        Files.writeString(file(), oneEntry, StandardCharsets.UTF_8);
        var rolledBack = new OperatorReviewResolutionLedgerStore(file());
        assertTrue(rolledBack.recoveredFromBackup());
        assertEquals(2, rolledBack.size());
        assertTrue(rolledBack.terminalResolution(Source.TRADE_ESCROW, id(1))
                .isPresent());

        // Both corrupt fails closed instead of starting empty.
        Files.writeString(file(), "garbage\n", StandardCharsets.UTF_8);
        Files.writeString(backup(), "garbage\n", StandardCharsets.UTF_8);
        assertThrows(IOException.class,
                () -> new OperatorReviewResolutionLedgerStore(file()));
    }

    @Test
    void divergentPrimaryAndBackupFailClosed() throws IOException {
        var store = new OperatorReviewResolutionLedgerStore(file());
        store.resolve(entry(), proposal(ProposalKind.KEEP_IN_REVIEW, id(10), null),
                approve(id(10)), NOW);
        String primary = Files.readString(file(), StandardCharsets.UTF_8);
        // A different, internally valid one-entry history as backup:
        // neither is a prefix of the other.
        Path other = dir.resolve("other-ledger.txt");
        var otherStore = new OperatorReviewResolutionLedgerStore(other);
        otherStore.resolve(entry(), proposal(ProposalKind.ESCALATE, id(10), null),
                approve(id(10)), NOW);
        Files.writeString(backup(), Files.readString(other, StandardCharsets.UTF_8),
                StandardCharsets.UTF_8);
        assertEquals(primary, Files.readString(file(), StandardCharsets.UTF_8));
        assertThrows(IOException.class,
                () -> new OperatorReviewResolutionLedgerStore(file()));
    }

    @Test
    void tamperedReorderedOrForgedEntriesFailClosed() throws IOException {
        var store = new OperatorReviewResolutionLedgerStore(file());
        store.resolve(entry(), proposal(ProposalKind.KEEP_IN_REVIEW, id(10), null),
                approve(id(10)), NOW);
        store.resolve(entry(),
                proposal(ProposalKind.CONFIRM_APPLIED_FROM_EVIDENCE, id(10), HASH),
                approve(id(11)), NOW);
        String[] lines = Files.readString(file(), StandardCharsets.UTF_8).split("\n");
        Files.deleteIfExists(backup());

        Files.writeString(file(), lines[1] + "\n" + lines[0] + "\n",
                StandardCharsets.UTF_8);
        assertThrows(IOException.class,
                () -> new OperatorReviewResolutionLedgerStore(file()));

        // Editing the audited reason breaks the hash chain.
        Files.writeString(file(),
                (lines[0] + "\n" + lines[1] + "\n")
                        .replace("evidence checked independently",
                                "evidence checked dependentlx"),
                StandardCharsets.UTF_8);
        assertThrows(IOException.class,
                () -> new OperatorReviewResolutionLedgerStore(file()));

        // A forged approved REPLAY_HANDOFF with a correctly recomputed
        // hash is still refused: the chain is not a MAC, semantics are
        // re-validated on load.
        AuditEntry forged = signed(1L, ProposalKind.REPLAY_HANDOFF,
                Status.APPROVED_FOR_COORDINATOR, "approved-evidence-resolution",
                OperatorReviewResolutionLedger.GENESIS_HASH);
        Files.writeString(file(),
                OperatorReviewResolutionLedgerStore.encode(forged) + "\n",
                StandardCharsets.UTF_8);
        assertThrows(IOException.class,
                () -> new OperatorReviewResolutionLedgerStore(file()));

        // A second terminal resolution for the same entry, also with
        // correct hashes, is refused.
        AuditEntry first = signed(1L, ProposalKind.CONFIRM_APPLIED_FROM_EVIDENCE,
                Status.APPROVED_FOR_COORDINATOR, "approved-evidence-resolution",
                OperatorReviewResolutionLedger.GENESIS_HASH);
        AuditEntry second = signed(2L, ProposalKind.RETURN_TO_OWNER_FROM_EVIDENCE,
                Status.APPROVED_FOR_COORDINATOR, "approved-evidence-resolution",
                first.hash());
        Files.writeString(file(),
                OperatorReviewResolutionLedgerStore.encode(first) + "\n"
                        + OperatorReviewResolutionLedgerStore.encode(second) + "\n",
                StandardCharsets.UTF_8);
        assertThrows(IOException.class,
                () -> new OperatorReviewResolutionLedgerStore(file()));
    }

    private static AuditEntry signed(long seq, ProposalKind kind, Status status,
                                     String code, String prevHash) {
        AuditEntry unsigned = new AuditEntry(seq, Source.TRADE_ESCROW, id(1),
                "REVIEW_REQUIRED", kind, Decision.APPROVE, id(10), id(11), HASH,
                status, code, "evidence checked independently", NOW, prevHash,
                OperatorReviewResolutionLedger.GENESIS_HASH);
        return new AuditEntry(seq, Source.TRADE_ESCROW, id(1), "REVIEW_REQUIRED",
                kind, Decision.APPROVE, id(10), id(11), HASH, status, code,
                "evidence checked independently", NOW, prevHash,
                OperatorReviewResolutionLedger.sha256Hex(unsigned.canonical()));
    }

    @Test
    void writeFailureRollsBackAndReportsNoOutcome() throws IOException {
        // Parent path is a regular file: persist cannot create the dir.
        Path blocker = dir.resolve("blocker");
        Files.writeString(blocker, "not a directory", StandardCharsets.UTF_8);
        var store = new OperatorReviewResolutionLedgerStore(
                blocker.resolve("resolution-ledger.txt"));
        assertThrows(IOException.class, () -> store.resolve(entry(),
                proposal(ProposalKind.CONFIRM_APPLIED_FROM_EVIDENCE, id(10), HASH),
                approve(id(11)), NOW));
        // The unpersisted approval consumed neither audit nor slot.
        assertEquals(0, store.size());
        assertTrue(store.terminalResolution(Source.TRADE_ESCROW, id(1)).isEmpty());
    }

    @Test
    void symlinkPrimaryFailsClosed() throws IOException {
        Path target = dir.resolve("target.txt");
        Files.writeString(target, "", StandardCharsets.UTF_8);
        Files.createSymbolicLink(file(), target);
        assertThrows(IOException.class,
                () -> new OperatorReviewResolutionLedgerStore(file()));
    }

    @Test
    void auditCapFailsClosedAndLoadBeyondCapRefused() throws IOException {
        var store = new OperatorReviewResolutionLedgerStore(file(), 1);
        store.resolve(entry(), proposal(ProposalKind.KEEP_IN_REVIEW, id(10), null),
                approve(id(10)), NOW);
        Outcome full = store.resolve(entry(),
                proposal(ProposalKind.CONFIRM_APPLIED_FROM_EVIDENCE, id(10), HASH),
                approve(id(11)), NOW);
        assertEquals("audit-full-fail-closed", full.code());
        assertFalse(full.coordinatorMustApply());
        var reopened = new OperatorReviewResolutionLedgerStore(file(), 1);
        assertEquals(1, reopened.size());
        assertTrue(reopened.terminalResolution(Source.TRADE_ESCROW, id(1)).isEmpty());

        // A file holding more entries than the configured cap is
        // refused, never truncated (backup removed so no fallback).
        var bigger = new OperatorReviewResolutionLedgerStore(
                dir.resolve("bigger.txt"), 10);
        bigger.resolve(entry(), proposal(ProposalKind.KEEP_IN_REVIEW, id(10), null),
                approve(id(10)), NOW);
        bigger.resolve(entry(), proposal(ProposalKind.ESCALATE, id(10), null),
                approve(id(10)), NOW);
        Files.deleteIfExists(dir.resolve("bigger.txt.bak"));
        assertThrows(IOException.class, () -> new OperatorReviewResolutionLedgerStore(
                dir.resolve("bigger.txt"), 1));
        assertThrows(IllegalArgumentException.class,
                () -> new OperatorReviewResolutionLedgerStore(file(), 0));
    }

    @Test
    void encodeDecodeRoundTripAndStrictRejection() throws IOException {
        var store = new OperatorReviewResolutionLedgerStore(file());
        store.resolve(entry(),
                proposal(ProposalKind.CONFIRM_APPLIED_FROM_EVIDENCE, id(10), HASH),
                approve(id(11)), NOW);
        AuditEntry entry = store.audit().get(0);
        String line = OperatorReviewResolutionLedgerStore.encode(entry);
        assertEquals(entry, OperatorReviewResolutionLedgerStore.decode(line));
        assertTrue(line.startsWith("PB-ORRL/1|1|TRADE_ESCROW|"));

        List<String> corrupt = List.of(
                line + "|extra",
                line.replace("PB-ORRL/1", "PB-ORRL/2"),
                line.replace(id(1).toString(),
                        "00000000-0000-4000-8000-00000000000A"),
                line.replace(HASH, HASH.toUpperCase()),
                line.replace("|1|", "|01|"),
                line.replace("APPROVED_FOR_COORDINATOR", "APPROVED"),
                "not a ledger record");
        for (String bad : corrupt) {
            assertThrows(IllegalArgumentException.class,
                    () -> OperatorReviewResolutionLedgerStore.decode(bad), bad);
        }
    }
}
