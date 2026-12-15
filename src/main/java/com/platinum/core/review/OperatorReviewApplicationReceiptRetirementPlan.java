package com.platinum.core.review;

import com.platinum.core.review.OperatorReviewApplicationLedger.AuditEntry;
import com.platinum.core.review.OperatorReviewApplicationReceiptArchivePlan.Plan;
import com.platinum.core.review.OperatorReviewApplicationReceiptArchiveVerification.Result;
import com.platinum.core.review.OperatorReviewApplicationReceiptCompactionPlan.CompactionPlan;
import com.platinum.core.review.OperatorReviewApplicationReceiptCompactionVerification.Verification;
import com.platinum.core.review.OperatorReviewApplicationReceiptRestorePlan.RestorePlan;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Old-segment retirement plan prep over slice 23's compaction
 * verification and slice 24's restore dry run (slice 25), so a
 * future operator-driven executor has no "may the old segment
 * be retired yet?" decision left to invent.
 *
 * <ul>
 *   <li>Bound to both proofs, fail-closed: the compaction
 *       verification is re-derived through
 *       {@code CompactionVerification.verify} and the restore
 *       dry run through {@code RestorePlan.dryRun} (both
 *       re-validate the hash chain and receipt semantics) and
 *       each must match the supplied record exactly; the
 *       retiring operator must confirm both fingerprints. Any
 *       mismatch is stale evidence and fails closed.</li>
 *   <li>Four-eyes: the retiring operator must differ from both
 *       the compactor and the compaction verifier, so nobody
 *       retires an old segment on their own say-so. The
 *       restore dry run must already have proven the archived
 *       segment could be restored to the pre-archive head
 *       before retirement is even planned.</li>
 *   <li>An empty compaction is labelled no-retirement-needed:
 *       the segment is the unchanged audit and nothing may be
 *       retired. Receipts and conflicts are always retained in
 *       the new segment, never part of what retirement removes.</li>
 *   <li>Plan-only and HUMAN_REVIEW_ONLY: this class retires,
 *       deletes and edits nothing, never edits the hash chain
 *       in place, and never auto-replays, auto-retries,
 *       auto-deletes or auto-retires (all enforced false). A
 *       future executor must retire only the old segment named
 *       by the confirmed head hash, after this plan, as a
 *       separate operator action.</li>
 * </ul>
 *
 * <p>Pure Java, no Bukkit/Paper types, no 5 Sleeves coupling.
 * Trading stays disabled for public use until full-tree acceptance.
 */
public final class OperatorReviewApplicationReceiptRetirementPlan {

    public static final int MAX_LINES = 128;
    public static final int MAX_LINE_CHARS = 200;
    private static final UUID NIL_OPERATOR = new UUID(0L, 0L);

    /** Bounded retirement plan; plans only, retires nothing. */
    public record RetirementPlan(List<String> lines, int totalEntries,
                                 int archivedCount, int retainedCount,
                                 UUID operatorId, UUID compactorId,
                                 UUID verifierId, UUID restorerId,
                                 String headHash,
                                 String newSegmentGenesisHash,
                                 String compactionFingerprint,
                                 String verificationFingerprint,
                                 String restoreFingerprint,
                                 String fingerprint, boolean emptyPlan,
                                 boolean planOnly,
                                 boolean humanReviewOnly,
                                 boolean executesRetirement,
                                 boolean deletesAnything,
                                 boolean editsChainInPlace,
                                 boolean mayAutoReplay,
                                 boolean mayAutoRetry,
                                 boolean mayAutoDelete,
                                 boolean mayAutoRetire) {
        public RetirementPlan {
            Objects.requireNonNull(lines, "lines");
            Objects.requireNonNull(operatorId, "operatorId");
            Objects.requireNonNull(compactorId, "compactorId");
            Objects.requireNonNull(verifierId, "verifierId");
            Objects.requireNonNull(restorerId, "restorerId");
            Objects.requireNonNull(headHash, "headHash");
            Objects.requireNonNull(newSegmentGenesisHash,
                    "newSegmentGenesisHash");
            Objects.requireNonNull(compactionFingerprint,
                    "compactionFingerprint");
            Objects.requireNonNull(verificationFingerprint,
                    "verificationFingerprint");
            Objects.requireNonNull(restoreFingerprint,
                    "restoreFingerprint");
            Objects.requireNonNull(fingerprint, "fingerprint");
            lines = List.copyOf(lines);
            if (lines.size() > MAX_LINES
                    || lines.stream().anyMatch(line -> line == null
                            || line.length() > MAX_LINE_CHARS)) {
                throw new IllegalArgumentException(
                        "retirement plan lines must be bounded");
            }
            if (totalEntries < 0 || archivedCount < 0
                    || retainedCount != totalEntries - archivedCount
                    || emptyPlan != (archivedCount == 0)) {
                throw new IllegalArgumentException(
                        "retirement plan counts must add up exactly");
            }
            if (operatorId.equals(NIL_OPERATOR)
                    || compactorId.equals(NIL_OPERATOR)
                    || verifierId.equals(NIL_OPERATOR)
                    || restorerId.equals(NIL_OPERATOR)) {
                throw new IllegalArgumentException(
                        "retirement plan requires operator identities");
            }
            if (operatorId.equals(compactorId)
                    || operatorId.equals(verifierId)) {
                throw new IllegalArgumentException(
                        "retirement is four-eyes: the retiring"
                                + " operator must differ from the"
                                + " compactor and the verifier");
            }
            if (!isSha256Hex(headHash)
                    || !isSha256Hex(newSegmentGenesisHash)
                    || !isSha256Hex(compactionFingerprint)
                    || !isSha256Hex(verificationFingerprint)
                    || !isSha256Hex(restoreFingerprint)
                    || !isSha256Hex(fingerprint)) {
                throw new IllegalArgumentException(
                        "hashes and fingerprints must be SHA-256 hex");
            }
            if (emptyPlan && !newSegmentGenesisHash.equals(headHash)) {
                throw new IllegalArgumentException(
                        "empty retirement keeps the head hash");
            }
            if (!planOnly || !humanReviewOnly || executesRetirement
                    || deletesAnything || editsChainInPlace
                    || mayAutoReplay || mayAutoRetry || mayAutoDelete
                    || mayAutoRetire) {
                throw new IllegalArgumentException(
                        "retirement plan is HUMAN_REVIEW_ONLY and"
                                + " plan-only; it retires, deletes,"
                                + " edits the chain in place, replays,"
                                + " retries and auto-retires nothing");
            }
        }
    }

    private OperatorReviewApplicationReceiptRetirementPlan() {
    }

    /**
     * Plan retirement of the old segment bound to the verified
     * compaction and the restore dry run. Stale/forged evidence,
     * unconfirmed fingerprints, a missing operator or a
     * four-eyes violation throw before any plan is produced.
     * Nothing is retired, deleted or edited here.
     */
    public static RetirementPlan prepare(
            List<AuditEntry> audit, int maxAuditEntries, Plan plan,
            Result archiveVerification,
            List<String> archivedEntryHashes, CompactionPlan compaction,
            List<String> claimedSegmentHashes, String claimedGenesisHash,
            Verification compactionVerification, RestorePlan restorePlan,
            UUID operatorId, String confirmVerificationFingerprint,
            String confirmRestoreFingerprint) {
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
        Objects.requireNonNull(compactionVerification,
                "compactionVerification");
        Objects.requireNonNull(restorePlan, "restorePlan");
        Objects.requireNonNull(confirmVerificationFingerprint,
                "confirmVerificationFingerprint");
        Objects.requireNonNull(confirmRestoreFingerprint,
                "confirmRestoreFingerprint");
        if (operatorId == null || operatorId.equals(NIL_OPERATOR)) {
            throw new IllegalArgumentException(
                    "retirement plan requires an operator identity;"
                            + " missing operator fails closed");
        }
        if (operatorId.equals(compaction.operatorId())
                || operatorId.equals(compactionVerification.operatorId())) {
            throw new IllegalArgumentException(
                    "retirement is four-eyes: the retiring operator"
                            + " must differ from the compactor and the"
                            + " verifier; same-operator retirement"
                            + " fails closed");
        }
        if (!confirmVerificationFingerprint
                .equals(compactionVerification.fingerprint())
                || !confirmRestoreFingerprint
                        .equals(restorePlan.fingerprint())) {
            throw new IllegalArgumentException(
                    "confirmed fingerprints do not match the"
                            + " verification/restore evidence; stale"
                            + " evidence fails closed");
        }
        // Re-derive both proofs; tampered audit or drift throws inside.
        Verification rederivedVerification =
                OperatorReviewApplicationReceiptCompactionVerification
                        .verify(audit, maxAuditEntries, plan,
                                archiveVerification, archivedEntryHashes,
                                compaction, claimedSegmentHashes,
                                claimedGenesisHash,
                                compactionVerification.operatorId(),
                                compaction.fingerprint());
        if (!rederivedVerification.fingerprint()
                        .equals(compactionVerification.fingerprint())
                || !rederivedVerification.headHash()
                        .equals(compactionVerification.headHash())
                || !rederivedVerification.newSegmentGenesisHash()
                        .equals(compactionVerification
                                .newSegmentGenesisHash())
                || rederivedVerification.totalEntries()
                        != compactionVerification.totalEntries()
                || rederivedVerification.archivedCount()
                        != compactionVerification.archivedCount()
                || rederivedVerification.retainedCount()
                        != compactionVerification.retainedCount()
                || rederivedVerification.emptyPlan()
                        != compactionVerification.emptyPlan()) {
            throw new IllegalArgumentException(
                    "compaction verification does not match this"
                            + " ledger; stale verification fails closed");
        }
        RestorePlan rederivedRestore =
                OperatorReviewApplicationReceiptRestorePlan.dryRun(
                        audit, maxAuditEntries, plan, archiveVerification,
                        compaction, archivedEntryHashes,
                        restorePlan.operatorId(), compaction.fingerprint());
        if (!rederivedRestore.fingerprint()
                        .equals(restorePlan.fingerprint())
                || !rederivedRestore.headHash()
                        .equals(restorePlan.headHash())
                || !rederivedRestore.restoredHeadHash()
                        .equals(restorePlan.restoredHeadHash())
                || rederivedRestore.totalEntries()
                        != restorePlan.totalEntries()
                || rederivedRestore.archivedCount()
                        != restorePlan.archivedCount()
                || rederivedRestore.retainedCount()
                        != restorePlan.retainedCount()
                || rederivedRestore.emptyPlan()
                        != restorePlan.emptyPlan()) {
            throw new IllegalArgumentException(
                    "restore dry run does not match this ledger;"
                            + " stale restore evidence fails closed");
        }
        if (!compactionVerification.headHash()
                        .equals(restorePlan.headHash())
                || !restorePlan.restoredHeadHash()
                        .equals(compactionVerification.headHash())
                || compactionVerification.archivedCount()
                        != restorePlan.archivedCount()
                || compactionVerification.emptyPlan()
                        != restorePlan.emptyPlan()) {
            throw new IllegalArgumentException(
                    "verification and restore evidence disagree;"
                            + " retirement fails closed");
        }
        List<String> lines = new ArrayList<>();
        lines.add("application receipt old-segment retirement planned:"
                + " new segment holds "
                + compactionVerification.retainedCount() + " of "
                + audit.size() + " entries, "
                + compactionVerification.archivedCount() + " archived");
        lines.add("retiring operator " + operatorId
                + " (compactor " + compaction.operatorId() + ")");
        lines.add("verifier " + compactionVerification.operatorId()
                + ", restore dry run by " + restorePlan.operatorId());
        lines.add("old segment head hash "
                + compactionVerification.headHash());
        lines.add("new segment genesis hash "
                + compactionVerification.newSegmentGenesisHash());
        lines.add("confirmed verification fingerprint "
                + compactionVerification.fingerprint());
        lines.add("confirmed restore fingerprint "
                + restorePlan.fingerprint());
        if (compactionVerification.emptyPlan()) {
            lines.add("empty compaction: no-retirement-needed, the"
                    + " segment is the unchanged audit");
        }
        lines.add("plan only HUMAN_REVIEW_ONLY: retires nothing,"
                + " deletes nothing, hash chain never edited in"
                + " place; receipts and conflicts retained");
        lines.add("never auto-replay, never auto-retry,"
                + " never auto-delete, never auto-retire");
        String fingerprint = OperatorReviewResolutionLedger
                .sha256Hex(String.join("\n", lines));
        lines.add("fingerprint " + fingerprint);
        return new RetirementPlan(lines, audit.size(),
                compactionVerification.archivedCount(),
                compactionVerification.retainedCount(), operatorId,
                compaction.operatorId(),
                compactionVerification.operatorId(),
                restorePlan.operatorId(),
                compactionVerification.headHash(),
                compactionVerification.newSegmentGenesisHash(),
                compaction.fingerprint(),
                compactionVerification.fingerprint(),
                restorePlan.fingerprint(), fingerprint,
                compactionVerification.emptyPlan(), true, true,
                false, false, false, false, false, false, false);
    }

    private static boolean isSha256Hex(String text) {
        return text.length() == 64 && text.chars().allMatch(c ->
                (c >= '0' && c <= '9') || (c >= 'a' && c <= 'f'));
    }
}
