package com.platinum.core.review;

import com.platinum.core.review.OperatorReviewApplicationLedger.AuditEntry;
import com.platinum.core.review.OperatorReviewApplicationLedger.Status;
import com.platinum.core.review.OperatorReviewApplicationReceiptArchivePlan.Plan;
import com.platinum.core.review.OperatorReviewApplicationReceiptArchiveVerification.Result;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Compaction plan prep over the slice-21 archive verification
 * (slice 22), so a future operator-driven executor has no
 * "what exactly becomes the new chain segment?" decision left
 * to invent after a verified archive.
 *
 * <ul>
 *   <li>Plan-bound and fail-closed: the verification is
 *       re-derived from the audit, plan and archived hashes
 *       through {@code ArchiveVerification.verify} (which
 *       re-validates the hash chain and receipt semantics) and
 *       must match the supplied verification exactly, and the
 *       operator must confirm the verification fingerprint.
 *       Any mismatch is a stale verification and fails closed
 *       by throwing, so compaction cannot be planned against a
 *       ledger that moved on since the archive was verified.</li>
 *   <li>Retained entries are exactly the audit minus the
 *       archived set, in original order; receipts and conflicts
 *       are always retained. The bounded step listing names
 *       retained entries by seq, status and hash (100 listed,
 *       omissions counted, counts exact), and the deterministic
 *       new-segment genesis hash (PB-ORAL-COMPACT/1) covers the
 *       full retained set including omitted steps, chained to
 *       the old head hash, plan fingerprint and verification
 *       fingerprint. An empty archive needs no compaction and
 *       is labelled as such, genesis equal to the head hash.</li>
 *   <li>Plan-only and HUMAN_REVIEW_ONLY: this class compacts,
 *       archives and deletes nothing, never edits the hash
 *       chain in place, and never auto-replays, auto-retries
 *       or auto-deletes (all enforced false). A future
 *       operator-driven executor must write the new segment,
 *       verify it against this plan, and only then retire the
 *       old segment.</li>
 * </ul>
 *
 * <p>Pure Java, no Bukkit/Paper types, no 5 Sleeves coupling.
 * Trading stays disabled for public use until full-tree acceptance.
 */
public final class OperatorReviewApplicationReceiptCompactionPlan {

    public static final int MAX_STEPS = 100;
    public static final int MAX_LINES = 128;
    public static final int MAX_LINE_CHARS = 200;
    private static final UUID NIL_OPERATOR = new UUID(0L, 0L);

    /** One retained entry carried into the new chain segment. */
    public record RetainStep(long seq, Status status,
                             String entryHash) {
        public RetainStep {
            Objects.requireNonNull(status, "status");
            Objects.requireNonNull(entryHash, "entryHash");
            if (seq < 1L || !isSha256Hex(entryHash)) {
                throw new IllegalArgumentException(
                        "retain step seq/hash out of bounds");
            }
        }
    }

    /** Bounded compaction plan; plans only, executes nothing. */
    public record CompactionPlan(List<String> lines,
                                 List<RetainStep> steps,
                                 int totalEntries, int archivedCount,
                                 int retainedCount, int omittedCount,
                                 UUID operatorId, UUID verifierId,
                                 String headHash,
                                 String planFingerprint,
                                 String verificationFingerprint,
                                 String newSegmentGenesisHash,
                                 String fingerprint,
                                 boolean emptyPlan,
                                 boolean humanReviewOnly,
                                 boolean executesArchive,
                                 boolean executesCompaction,
                                 boolean deletesAnything,
                                 boolean editsChainInPlace,
                                 boolean mayAutoReplay,
                                 boolean mayAutoRetry,
                                 boolean mayAutoDelete) {
        public CompactionPlan {
            Objects.requireNonNull(lines, "lines");
            Objects.requireNonNull(steps, "steps");
            Objects.requireNonNull(operatorId, "operatorId");
            Objects.requireNonNull(verifierId, "verifierId");
            Objects.requireNonNull(headHash, "headHash");
            Objects.requireNonNull(planFingerprint, "planFingerprint");
            Objects.requireNonNull(verificationFingerprint,
                    "verificationFingerprint");
            Objects.requireNonNull(newSegmentGenesisHash,
                    "newSegmentGenesisHash");
            Objects.requireNonNull(fingerprint, "fingerprint");
            lines = List.copyOf(lines);
            steps = List.copyOf(steps);
            if (lines.size() > MAX_LINES
                    || lines.stream().anyMatch(line -> line == null
                            || line.length() > MAX_LINE_CHARS)
                    || steps.size() > MAX_STEPS
                    || steps.stream().anyMatch(Objects::isNull)) {
                throw new IllegalArgumentException(
                        "compaction plan lines/steps must be bounded");
            }
            if (totalEntries < 0 || archivedCount < 0
                    || retainedCount != totalEntries - archivedCount
                    || omittedCount != retainedCount - steps.size()
                    || omittedCount < 0
                    || emptyPlan != (archivedCount == 0)) {
                throw new IllegalArgumentException(
                        "compaction plan counts must add up exactly");
            }
            if (operatorId.equals(NIL_OPERATOR)
                    || verifierId.equals(NIL_OPERATOR)) {
                throw new IllegalArgumentException(
                        "compaction plan requires operator identities");
            }
            if (!isSha256Hex(headHash)
                    || !isSha256Hex(planFingerprint)
                    || !isSha256Hex(verificationFingerprint)
                    || !isSha256Hex(newSegmentGenesisHash)
                    || !isSha256Hex(fingerprint)) {
                throw new IllegalArgumentException(
                        "head hash and fingerprints must be SHA-256 hex");
            }
            if (emptyPlan && !newSegmentGenesisHash.equals(headHash)) {
                throw new IllegalArgumentException(
                        "empty compaction plan keeps the head hash;"
                                + " no new segment is invented");
            }
            if (!humanReviewOnly || executesArchive
                    || executesCompaction || deletesAnything
                    || editsChainInPlace || mayAutoReplay
                    || mayAutoRetry || mayAutoDelete) {
                throw new IllegalArgumentException(
                        "compaction plan is HUMAN_REVIEW_ONLY and"
                                + " plan-only; it archives, compacts,"
                                + " deletes, edits the chain in place,"
                                + " replays, retries and auto-deletes"
                                + " nothing");
            }
        }
    }

    private OperatorReviewApplicationReceiptCompactionPlan() {
    }

    /**
     * Prepare a compaction plan bound to {@code verification}.
     * The operator confirms the verified archive via
     * {@code confirmVerificationFingerprint}. Stale/forged
     * verification, archived-set drift, or a missing operator
     * throw before any plan is produced. Nothing is compacted,
     * archived or deleted here.
     */
    public static CompactionPlan prepare(List<AuditEntry> audit,
                                         int maxAuditEntries,
                                         Plan plan,
                                         Result verification,
                                         List<String> archivedEntryHashes,
                                         UUID operatorId,
                                         String confirmVerificationFingerprint) {
        Objects.requireNonNull(audit, "audit");
        Objects.requireNonNull(plan, "plan");
        Objects.requireNonNull(verification, "verification");
        Objects.requireNonNull(archivedEntryHashes,
                "archivedEntryHashes");
        Objects.requireNonNull(confirmVerificationFingerprint,
                "confirmVerificationFingerprint");
        if (operatorId == null || operatorId.equals(NIL_OPERATOR)) {
            throw new IllegalArgumentException(
                    "compaction plan requires an operator identity;"
                            + " missing operator fails closed");
        }
        if (!confirmVerificationFingerprint
                .equals(verification.fingerprint())) {
            throw new IllegalArgumentException(
                    "confirmed verification fingerprint does not"
                            + " match the verification; stale"
                            + " verification fails closed");
        }
        // Re-derive the verification; a tampered audit, stale
        // plan or archived-set drift throws inside verify().
        Result rederived = OperatorReviewApplicationReceiptArchiveVerification
                .verify(audit, maxAuditEntries, plan,
                        archivedEntryHashes, verification.operatorId(),
                        plan.fingerprint());
        if (!rederived.fingerprint().equals(verification.fingerprint())
                || rederived.totalEntries() != verification.totalEntries()
                || rederived.archivedCount()
                        != verification.archivedCount()
                || rederived.retainedCount()
                        != verification.retainedCount()
                || !rederived.headHash().equals(verification.headHash())
                || !rederived.planFingerprint()
                        .equals(verification.planFingerprint())) {
            throw new IllegalArgumentException(
                    "verification does not match this ledger;"
                            + " stale verification fails closed");
        }
        Set<String> archived = new HashSet<>(archivedEntryHashes);
        List<AuditEntry> retained = new ArrayList<>();
        for (AuditEntry entry : audit) {
            if (!archived.contains(entry.hash())) {
                retained.add(entry);
            } else if (entry.status() == Status.RECEIPT_RECORDED
                    || entry.status()
                            == Status.CONFLICTING_VERIFICATION_FAIL_CLOSED) {
                // verify() already refuses this; belt and braces so
                // receipts and conflicts are never compacted away.
                throw new IllegalArgumentException(
                        "receipts and conflicts are always retained;"
                                + " compaction drift fails closed");
            }
        }
        if (retained.size() != verification.retainedCount()) {
            throw new IllegalArgumentException(
                    "retained count does not match the verification;"
                            + " compaction drift fails closed");
        }
        List<RetainStep> steps = new ArrayList<>();
        for (AuditEntry entry : retained) {
            if (steps.size() < MAX_STEPS) {
                steps.add(new RetainStep(entry.seq(), entry.status(),
                        entry.hash()));
            }
        }
        int omitted = retained.size() - steps.size();
        boolean emptyPlan = archived.isEmpty();
        String genesis;
        if (emptyPlan) {
            genesis = verification.headHash();
        } else {
            StringBuilder canonical = new StringBuilder(
                    "PB-ORAL-COMPACT/1\n")
                    .append(verification.headHash()).append('\n')
                    .append(plan.fingerprint()).append('\n')
                    .append(verification.fingerprint());
            for (AuditEntry entry : retained) {
                canonical.append('\n').append(entry.seq()).append(':')
                        .append(entry.status().name()).append(':')
                        .append(entry.hash());
            }
            genesis = OperatorReviewResolutionLedger
                    .sha256Hex(canonical.toString());
        }
        List<String> lines = new ArrayList<>();
        lines.add("application receipt compaction plan: retain "
                + retained.size() + " of " + audit.size()
                + " entries in a new chain segment, "
                + archived.size() + " archived");
        lines.add("operator " + operatorId
                + " confirmed verification fingerprint "
                + verification.fingerprint()
                + " (verified by " + verification.operatorId() + ")");
        lines.add("head hash " + verification.headHash());
        lines.add("new segment genesis hash " + genesis);
        if (omitted > 0) {
            lines.add("retain listing bounded: " + omitted
                    + " retained entries omitted from listing,"
                    + " counts and genesis cover all");
        }
        if (emptyPlan) {
            lines.add("empty compaction plan: nothing archived,"
                    + " no compaction needed, chain unchanged");
        }
        lines.add("plan only HUMAN_REVIEW_ONLY: executes nothing,"
                + " deletes nothing, hash chain never edited in"
                + " place; receipts and conflicts retained");
        lines.add("never auto-replay, never auto-retry,"
                + " never auto-delete");
        String fingerprint = OperatorReviewResolutionLedger
                .sha256Hex(String.join("\n", lines));
        lines.add("fingerprint " + fingerprint);
        return new CompactionPlan(lines, steps, audit.size(),
                archived.size(), retained.size(), omitted, operatorId,
                verification.operatorId(), verification.headHash(),
                plan.fingerprint(), verification.fingerprint(), genesis,
                fingerprint, emptyPlan, true,
                false, false, false, false, false, false, false);
    }

    private static boolean isSha256Hex(String text) {
        return text.length() == 64 && text.chars().allMatch(c ->
                (c >= '0' && c <= '9') || (c >= 'a' && c <= 'f'));
    }
}
