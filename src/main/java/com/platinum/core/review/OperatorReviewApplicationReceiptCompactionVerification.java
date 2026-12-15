package com.platinum.core.review;

import com.platinum.core.review.OperatorReviewApplicationLedger.AuditEntry;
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
 * Post-compaction verification prep over the slice-22 compaction
 * plan (slice 23), so a future operator-driven executor has no
 * "did the new segment match the plan?" decision left to invent
 * before the old segment may be retired.
 *
 * <ul>
 *   <li>Plan-bound and fail-closed: the compaction plan is
 *       re-derived from the audit, archive plan, archive
 *       verification and archived hashes through
 *       {@code CompactionPlan.prepare} (which re-validates the
 *       hash chain and receipt semantics) and must match the
 *       supplied plan exactly, and the operator must confirm
 *       the compaction plan fingerprint. Any mismatch is a
 *       stale compaction plan and fails closed by throwing.</li>
 *   <li>The claimed new segment, named by entry hash in order,
 *       must equal the retained set exactly (audit minus
 *       archived, original order; receipts and conflicts are always retained), and the claimed genesis hash must
 *       equal the plan's PB-ORAL-COMPACT/1 genesis. Reordered,
 *       duplicated, missing or extra segment entries are
 *       compaction drift and fail closed. An empty plan
 *       verifies only against the unchanged full audit with
 *       genesis equal to the head hash.</li>
 *   <li>Verification-only and HUMAN_REVIEW_ONLY: this class
 *       compacts, archives, deletes and retires nothing, never
 *       edits the hash chain in place, and never auto-replays,
 *       auto-retries, auto-deletes or auto-retires the old
 *       segment (all enforced false). Retirement stays a
 *       separate operator decision after this verification.</li>
 * </ul>
 *
 * <p>Pure Java, no Bukkit/Paper types, no 5 Sleeves coupling.
 * Trading stays disabled for public use until full-tree acceptance.
 */
public final class OperatorReviewApplicationReceiptCompactionVerification {

    public static final int MAX_LINES = 128;
    public static final int MAX_LINE_CHARS = 200;
    private static final UUID NIL_OPERATOR = new UUID(0L, 0L);

    /** Bounded verification result; verifies only, retires nothing. */
    public record Verification(List<String> lines, int totalEntries,
                               int archivedCount, int retainedCount,
                               UUID operatorId, UUID compactorId,
                               String headHash,
                               String compactionFingerprint,
                               String newSegmentGenesisHash,
                               String fingerprint, boolean emptyPlan,
                               boolean humanReviewOnly,
                               boolean executesCompaction,
                               boolean deletesAnything,
                               boolean retiresOldSegment,
                               boolean editsChainInPlace,
                               boolean mayAutoReplay,
                               boolean mayAutoRetry,
                               boolean mayAutoDelete,
                               boolean mayAutoRetire) {
        public Verification {
            Objects.requireNonNull(lines, "lines");
            Objects.requireNonNull(operatorId, "operatorId");
            Objects.requireNonNull(compactorId, "compactorId");
            Objects.requireNonNull(headHash, "headHash");
            Objects.requireNonNull(compactionFingerprint,
                    "compactionFingerprint");
            Objects.requireNonNull(newSegmentGenesisHash,
                    "newSegmentGenesisHash");
            Objects.requireNonNull(fingerprint, "fingerprint");
            lines = List.copyOf(lines);
            if (lines.size() > MAX_LINES
                    || lines.stream().anyMatch(line -> line == null
                            || line.length() > MAX_LINE_CHARS)) {
                throw new IllegalArgumentException(
                        "compaction verification lines must be bounded");
            }
            if (totalEntries < 0 || archivedCount < 0
                    || retainedCount != totalEntries - archivedCount
                    || emptyPlan != (archivedCount == 0)) {
                throw new IllegalArgumentException(
                        "compaction verification counts must add up");
            }
            if (operatorId.equals(NIL_OPERATOR)
                    || compactorId.equals(NIL_OPERATOR)) {
                throw new IllegalArgumentException(
                        "compaction verification requires operators");
            }
            if (!isSha256Hex(headHash)
                    || !isSha256Hex(compactionFingerprint)
                    || !isSha256Hex(newSegmentGenesisHash)
                    || !isSha256Hex(fingerprint)) {
                throw new IllegalArgumentException(
                        "hashes and fingerprints must be SHA-256 hex");
            }
            if (emptyPlan && !newSegmentGenesisHash.equals(headHash)) {
                throw new IllegalArgumentException(
                        "empty compaction keeps the head hash");
            }
            if (!humanReviewOnly || executesCompaction
                    || deletesAnything || retiresOldSegment
                    || editsChainInPlace || mayAutoReplay
                    || mayAutoRetry || mayAutoDelete || mayAutoRetire) {
                throw new IllegalArgumentException(
                        "compaction verification is HUMAN_REVIEW_ONLY"
                                + " and verification-only; it compacts,"
                                + " deletes, retires, edits the chain"
                                + " in place, replays, retries and"
                                + " auto-deletes nothing");
            }
        }
    }

    private OperatorReviewApplicationReceiptCompactionVerification() {
    }

    /**
     * Verify a claimed new segment against {@code compaction}.
     * Stale/forged plan, segment drift, wrong genesis or a
     * missing operator throw before any result is produced.
     * Nothing is compacted, deleted or retired here.
     */
    public static Verification verify(List<AuditEntry> audit,
                                      int maxAuditEntries, Plan plan,
                                      Result archiveVerification,
                                      List<String> archivedEntryHashes,
                                      CompactionPlan compaction,
                                      List<String> claimedSegmentHashes,
                                      String claimedGenesisHash,
                                      UUID operatorId,
                                      String confirmCompactionFingerprint) {
        Objects.requireNonNull(audit, "audit");
        Objects.requireNonNull(plan, "plan");
        Objects.requireNonNull(archiveVerification,
                "archiveVerification");
        Objects.requireNonNull(archivedEntryHashes,
                "archivedEntryHashes");
        Objects.requireNonNull(compaction, "compaction");
        Objects.requireNonNull(claimedSegmentHashes,
                "claimedSegmentHashes");
        Objects.requireNonNull(claimedGenesisHash, "claimedGenesisHash");
        Objects.requireNonNull(confirmCompactionFingerprint,
                "confirmCompactionFingerprint");
        if (operatorId == null || operatorId.equals(NIL_OPERATOR)) {
            throw new IllegalArgumentException(
                    "compaction verification requires an operator"
                            + " identity; missing operator fails closed");
        }
        if (!confirmCompactionFingerprint
                .equals(compaction.fingerprint())) {
            throw new IllegalArgumentException(
                    "confirmed compaction fingerprint does not match"
                            + " the plan; stale compaction plan fails"
                            + " closed");
        }
        // Re-derive the plan; tampered audit or drift throws inside.
        CompactionPlan rederived = OperatorReviewApplicationReceiptCompactionPlan
                .prepare(audit, maxAuditEntries, plan,
                        archiveVerification, archivedEntryHashes,
                        compaction.operatorId(),
                        archiveVerification.fingerprint());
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
        if (!claimedGenesisHash
                .equals(compaction.newSegmentGenesisHash())) {
            throw new IllegalArgumentException(
                    "claimed genesis hash does not match the plan;"
                            + " compaction drift fails closed");
        }
        Set<String> archived = new HashSet<>(archivedEntryHashes);
        List<String> retainedHashes = new ArrayList<>();
        for (AuditEntry entry : audit) {
            if (!archived.contains(entry.hash())) {
                retainedHashes.add(entry.hash());
            }
        }
        // Exact ordered equality: reorder, duplicate, missing or
        // extra segment entries are all drift. Receipts and
        // conflicts are always retained, so they must be present.
        if (!claimedSegmentHashes.equals(retainedHashes)
                || claimedSegmentHashes.size()
                        != compaction.retainedCount()) {
            throw new IllegalArgumentException(
                    "claimed segment does not match the retained set"
                            + " exactly; compaction drift fails closed");
        }
        List<String> lines = new ArrayList<>();
        lines.add("application receipt compaction verified: new"
                + " segment holds " + retainedHashes.size() + " of "
                + audit.size() + " entries, " + archived.size()
                + " archived");
        lines.add("operator " + operatorId
                + " confirmed compaction fingerprint "
                + compaction.fingerprint() + " (planned by "
                + compaction.operatorId() + ")");
        lines.add("head hash " + compaction.headHash());
        lines.add("new segment genesis hash "
                + compaction.newSegmentGenesisHash());
        if (compaction.emptyPlan()) {
            lines.add("empty compaction plan: segment is the"
                    + " unchanged audit, no retirement needed");
        }
        lines.add("verification only HUMAN_REVIEW_ONLY: compacts"
                + " nothing, deletes nothing, retires nothing, hash"
                + " chain never edited in place; receipts and"
                + " conflicts retained");
        lines.add("never auto-replay, never auto-retry,"
                + " never auto-delete, never auto-retire");
        String fingerprint = OperatorReviewResolutionLedger
                .sha256Hex(String.join("\n", lines));
        lines.add("fingerprint " + fingerprint);
        return new Verification(lines, audit.size(), archived.size(),
                retainedHashes.size(), operatorId,
                compaction.operatorId(), compaction.headHash(),
                compaction.fingerprint(),
                compaction.newSegmentGenesisHash(), fingerprint,
                compaction.emptyPlan(), true,
                false, false, false, false, false, false, false, false);
    }

    private static boolean isSha256Hex(String text) {
        return text.length() == 64 && text.chars().allMatch(c ->
                (c >= '0' && c <= '9') || (c >= 'a' && c <= 'f'));
    }
}
