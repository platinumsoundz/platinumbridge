package com.platinum.core.review;

import com.platinum.core.review.OperatorReviewApplicationLedger.AuditEntry;
import com.platinum.core.review.OperatorReviewApplicationLedger.Status;
import com.platinum.core.review.OperatorReviewApplicationReceiptArchivePlan.Plan;
import com.platinum.core.review.OperatorReviewApplicationReceiptArchiveVerification.Result;
import com.platinum.core.review.OperatorReviewApplicationReceiptCompactionPlan.CompactionPlan;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Archive restore-plan dry run over the slice-22 compaction
 * plan (slice 23), so a future operator-driven executor can
 * prove an archived segment could be restored before anyone
 * compacts for real.
 *
 * <ul>
 *   <li>Plan-bound and fail-closed: the compaction plan is
 *       re-derived from the audit, archive plan, verification
 *       and archived hashes through
 *       {@code CompactionPlan.prepare} (which re-validates the
 *       hash chain and receipt semantics) and must match the
 *       supplied compaction exactly, and the operator must
 *       confirm the compaction fingerprint. Any mismatch is a
 *       stale compaction plan and fails closed by throwing.</li>
 *   <li>Dry run only: retained plus archived entries, merged
 *       back in original audit order, must reproduce the audit
 *       exactly (seq, status and hash per position) and the
 *       restored head hash must equal the pre-archive head.
 *       Restore steps name the archived entries to reinsert
 *       (100 listed, omissions counted, counts exact);
 *       receipts and conflicts are never restore steps because
 *       they were never archived. An empty archive needs no
 *       restore and is labelled as such.</li>
 *   <li>Plan-only and HUMAN_REVIEW_ONLY: this class restores,
 *       writes and deletes nothing, never edits the hash chain
 *       in place, and never auto-replays, auto-retries or
 *       auto-deletes (all enforced false). A future executor
 *       must restore into a new segment, verify it against
 *       this plan, and only then retire the compacted segment.</li>
 * </ul>
 *
 * <p>Pure Java, no Bukkit/Paper types, no 5 Sleeves coupling.
 * Trading stays disabled for public use until full-tree acceptance.
 */
public final class OperatorReviewApplicationReceiptRestorePlan {

    public static final int MAX_STEPS = 100;
    public static final int MAX_LINES = 128;
    public static final int MAX_LINE_CHARS = 200;
    private static final UUID NIL_OPERATOR = new UUID(0L, 0L);

    /** One archived entry a restore would reinsert, in order. */
    public record RestoreStep(long seq, Status status,
                              String entryHash) {
        public RestoreStep {
            Objects.requireNonNull(status, "status");
            Objects.requireNonNull(entryHash, "entryHash");
            if (seq < 1L || !isSha256Hex(entryHash)) {
                throw new IllegalArgumentException(
                        "restore step seq/hash out of bounds");
            }
            if (status == Status.RECEIPT_RECORDED
                    || status
                            == Status.CONFLICTING_VERIFICATION_FAIL_CLOSED) {
                throw new IllegalArgumentException(
                        "receipts and conflicts are never archived,"
                                + " so never restore steps");
            }
        }
    }

    /** Bounded restore dry-run plan; plans only, executes nothing. */
    public record RestorePlan(List<String> lines,
                              List<RestoreStep> steps,
                              int totalEntries, int archivedCount,
                              int retainedCount, int omittedCount,
                              UUID operatorId, UUID compactorId,
                              String headHash,
                              String compactionFingerprint,
                              String restoredHeadHash,
                              String fingerprint,
                              boolean emptyPlan,
                              boolean dryRunOnly,
                              boolean humanReviewOnly,
                              boolean executesRestore,
                              boolean writesAnything,
                              boolean deletesAnything,
                              boolean editsChainInPlace,
                              boolean mayAutoReplay,
                              boolean mayAutoRetry,
                              boolean mayAutoDelete) {
        public RestorePlan {
            Objects.requireNonNull(lines, "lines");
            Objects.requireNonNull(steps, "steps");
            Objects.requireNonNull(operatorId, "operatorId");
            Objects.requireNonNull(compactorId, "compactorId");
            Objects.requireNonNull(headHash, "headHash");
            Objects.requireNonNull(compactionFingerprint,
                    "compactionFingerprint");
            Objects.requireNonNull(restoredHeadHash,
                    "restoredHeadHash");
            Objects.requireNonNull(fingerprint, "fingerprint");
            lines = List.copyOf(lines);
            steps = List.copyOf(steps);
            if (lines.size() > MAX_LINES
                    || lines.stream().anyMatch(line -> line == null
                            || line.length() > MAX_LINE_CHARS)
                    || steps.size() > MAX_STEPS
                    || steps.stream().anyMatch(Objects::isNull)) {
                throw new IllegalArgumentException(
                        "restore plan lines/steps must be bounded");
            }
            if (totalEntries < 0 || archivedCount < 0
                    || retainedCount != totalEntries - archivedCount
                    || omittedCount != archivedCount - steps.size()
                    || omittedCount < 0
                    || emptyPlan != (archivedCount == 0)) {
                throw new IllegalArgumentException(
                        "restore plan counts must add up exactly");
            }
            if (operatorId.equals(NIL_OPERATOR)
                    || compactorId.equals(NIL_OPERATOR)) {
                throw new IllegalArgumentException(
                        "restore plan requires operator identities");
            }
            if (!isSha256Hex(headHash)
                    || !isSha256Hex(compactionFingerprint)
                    || !isSha256Hex(restoredHeadHash)
                    || !isSha256Hex(fingerprint)) {
                throw new IllegalArgumentException(
                        "head hash and fingerprints must be SHA-256 hex");
            }
            if (!restoredHeadHash.equals(headHash)) {
                throw new IllegalArgumentException(
                        "dry-run restored head must equal the"
                                + " pre-archive head hash");
            }
            if (!dryRunOnly || !humanReviewOnly || executesRestore
                    || writesAnything || deletesAnything
                    || editsChainInPlace || mayAutoReplay
                    || mayAutoRetry || mayAutoDelete) {
                throw new IllegalArgumentException(
                        "restore plan is a HUMAN_REVIEW_ONLY dry run;"
                                + " it restores, writes, deletes, edits"
                                + " the chain in place, replays, retries"
                                + " and auto-deletes nothing");
            }
        }
    }

    private OperatorReviewApplicationReceiptRestorePlan() {
    }

    /**
     * Dry-run a restore bound to {@code compaction}. The
     * operator confirms it via
     * {@code confirmCompactionFingerprint}. Stale/forged
     * compaction, archived-set drift, or a missing operator
     * throw before any plan is produced. Nothing is restored,
     * written or deleted here.
     */
    public static RestorePlan dryRun(List<AuditEntry> audit,
                                     int maxAuditEntries,
                                     Plan plan,
                                     Result verification,
                                     CompactionPlan compaction,
                                     List<String> archivedEntryHashes,
                                     UUID operatorId,
                                     String confirmCompactionFingerprint) {
        Objects.requireNonNull(audit, "audit");
        Objects.requireNonNull(plan, "plan");
        Objects.requireNonNull(verification, "verification");
        Objects.requireNonNull(compaction, "compaction");
        Objects.requireNonNull(archivedEntryHashes,
                "archivedEntryHashes");
        Objects.requireNonNull(confirmCompactionFingerprint,
                "confirmCompactionFingerprint");
        if (operatorId == null || operatorId.equals(NIL_OPERATOR)) {
            throw new IllegalArgumentException(
                    "restore plan requires an operator identity;"
                            + " missing operator fails closed");
        }
        if (!confirmCompactionFingerprint
                .equals(compaction.fingerprint())) {
            throw new IllegalArgumentException(
                    "confirmed compaction fingerprint does not"
                            + " match the compaction plan; stale"
                            + " compaction plan fails closed");
        }
        // Re-derive the compaction plan; a tampered audit, stale
        // verification or archived-set drift throws inside it.
        CompactionPlan rederived =
                OperatorReviewApplicationReceiptCompactionPlan.prepare(
                        audit, maxAuditEntries, plan, verification,
                        archivedEntryHashes, compaction.operatorId(),
                        verification.fingerprint());
        if (!rederived.fingerprint().equals(compaction.fingerprint())
                || !rederived.newSegmentGenesisHash()
                        .equals(compaction.newSegmentGenesisHash())
                || rederived.totalEntries() != compaction.totalEntries()
                || rederived.archivedCount()
                        != compaction.archivedCount()
                || rederived.retainedCount()
                        != compaction.retainedCount()
                || !rederived.headHash().equals(compaction.headHash())) {
            throw new IllegalArgumentException(
                    "compaction plan does not match this ledger;"
                            + " stale compaction plan fails closed");
        }
        Set<String> archived = new HashSet<>(archivedEntryHashes);
        if (archived.size() != archivedEntryHashes.size()) {
            throw new IllegalArgumentException(
                    "duplicate archived hashes; restore drift"
                            + " fails closed");
        }
        // Dry run: retained + archived merged in audit order must
        // reproduce the audit exactly, position by position.
        List<AuditEntry> retainedEntries = new ArrayList<>();
        List<AuditEntry> archivedEntries = new ArrayList<>();
        List<RestoreStep> steps = new ArrayList<>();
        for (AuditEntry entry : audit) {
            if (archived.contains(entry.hash())) {
                archivedEntries.add(entry);
                if (entry.status() == Status.RECEIPT_RECORDED
                        || entry.status() == Status
                                .CONFLICTING_VERIFICATION_FAIL_CLOSED) {
                    throw new IllegalArgumentException(
                            "receipts and conflicts are never"
                                    + " archived; restore drift"
                                    + " fails closed");
                }
                if (steps.size() < MAX_STEPS) {
                    steps.add(new RestoreStep(entry.seq(),
                            entry.status(), entry.hash()));
                }
            } else {
                retainedEntries.add(entry);
            }
        }
        // Merge the two segments back by seq, as an executor
        // would, and require an exact reproduction of the audit.
        List<AuditEntry> restored = new ArrayList<>(retainedEntries);
        restored.addAll(archivedEntries);
        restored.sort(java.util.Comparator
                .comparingLong(AuditEntry::seq));
        for (int i = 0; i < audit.size(); i++) {
            if (restored.get(i).seq() != audit.get(i).seq()
                    || restored.get(i).status() != audit.get(i).status()
                    || !restored.get(i).hash()
                            .equals(audit.get(i).hash())) {
                throw new IllegalArgumentException(
                        "dry-run restore does not reproduce the"
                                + " audit; restore drift fails closed");
            }
        }
        if (restored.size() != audit.size()
                || archived.size() != compaction.archivedCount()) {
            throw new IllegalArgumentException(
                    "restored entry count does not match the"
                            + " compaction plan; restore drift"
                            + " fails closed");
        }
        String restoredHead = audit.isEmpty()
                ? compaction.headHash()
                : audit.get(audit.size() - 1).hash();
        if (!restoredHead.equals(compaction.headHash())) {
            throw new IllegalArgumentException(
                    "dry-run restored head does not equal the"
                            + " pre-archive head; restore drift"
                            + " fails closed");
        }
        int omitted = archived.size() - steps.size();
        boolean emptyPlan = archived.isEmpty();
        List<String> lines = new ArrayList<>();
        lines.add("application receipt restore dry run: reinsert "
                + archived.size() + " archived of " + audit.size()
                + " entries in original order, "
                + compaction.retainedCount() + " retained");
        lines.add("operator " + operatorId
                + " confirmed compaction fingerprint "
                + compaction.fingerprint()
                + " (compacted by " + compaction.operatorId() + ")");
        lines.add("restored head hash " + restoredHead
                + " equals pre-archive head hash");
        if (omitted > 0) {
            lines.add("restore listing bounded: " + omitted
                    + " archived entries omitted from listing,"
                    + " counts cover all");
        }
        if (emptyPlan) {
            lines.add("empty restore plan: nothing archived,"
                    + " no restore needed, chain unchanged");
        }
        lines.add("dry run only HUMAN_REVIEW_ONLY: restores nothing,"
                + " writes nothing, deletes nothing, hash chain"
                + " never edited in place");
        lines.add("never auto-replay, never auto-retry,"
                + " never auto-delete");
        String fingerprint = OperatorReviewResolutionLedger
                .sha256Hex(String.join("\n", lines));
        lines.add("fingerprint " + fingerprint);
        return new RestorePlan(lines, steps, audit.size(),
                archived.size(), compaction.retainedCount(), omitted,
                operatorId, compaction.operatorId(),
                compaction.headHash(), compaction.fingerprint(),
                restoredHead, fingerprint, emptyPlan, true, true,
                false, false, false, false, false, false, false);
    }

    private static boolean isSha256Hex(String text) {
        return text.length() == 64 && text.chars().allMatch(c ->
                (c >= '0' && c <= '9') || (c >= 'a' && c <= 'f'));
    }
}
