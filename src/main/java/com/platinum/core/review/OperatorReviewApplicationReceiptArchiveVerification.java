package com.platinum.core.review;

import com.platinum.core.review.OperatorReviewApplicationLedger.AuditEntry;
import com.platinum.core.review.OperatorReviewApplicationLedger.Status;
import com.platinum.core.review.OperatorReviewApplicationReceiptArchivePlan.ArchiveStep;
import com.platinum.core.review.OperatorReviewApplicationReceiptArchivePlan.Plan;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Post-archive verification prep over the slice-20 archive plan
 * (slice 21), so a future operator-driven executor has no
 * "did the archive match the plan?" decision left to invent
 * before any compaction into a new chain segment.
 *
 * <ul>
 *   <li>The original audit is re-validated through
 *       {@code OperatorReviewApplicationLedger.restore} first
 *       (broken chain or forged receipt semantics throw, so a
 *       verification cannot launder a tampered ledger), and the
 *       plan must belong to that exact audit: total entries and
 *       head hash must match, and the operator must confirm the
 *       plan fingerprint. Any mismatch is a stale plan and fails
 *       closed by throwing.</li>
 *   <li>The archived set is named by entry hash and must match
 *       the plan exactly: archived count equals the plan's
 *       eligible count, retained count equals its retained count,
 *       every listed plan step is archived with its exact hash,
 *       and every archived entry is a not-closed entry whose
 *       superseding receipt is retained. Receipts, conflicts and
 *       every other status are never archivable; duplicates,
 *       unknown hashes and a non-empty archive against an empty
 *       plan all throw. Retained entries are exactly the audit
 *       minus the archived set, in original order — nothing else
 *       may quietly disappear.</li>
 *   <li>Verification-only and HUMAN_REVIEW_ONLY: this class
 *       archives, compacts and deletes nothing, never edits the
 *       hash chain in place, and never auto-replays, auto-retries
 *       or auto-deletes (all enforced false). A verified result
 *       only tells a human the archive matches the plan; the
 *       compaction decision stays with the operator in the full
 *       tree.</li>
 * </ul>
 *
 * <p>Pure Java, no Bukkit/Paper types, no 5 Sleeves coupling.
 * Trading stays disabled for public use until full-tree acceptance.
 */
public final class OperatorReviewApplicationReceiptArchiveVerification {

    public static final int MAX_LINES = 128;
    public static final int MAX_LINE_CHARS = 200;
    private static final UUID NIL_OPERATOR = new UUID(0L, 0L);

    /** Bounded verification result; verifies only, deletes nothing. */
    public record Result(List<String> lines, int totalEntries,
                         int archivedCount, int retainedCount,
                         UUID operatorId, UUID planOperatorId,
                         String headHash, String planFingerprint,
                         String fingerprint, boolean verified,
                         boolean humanReviewOnly,
                         boolean executesArchive,
                         boolean executesCompaction,
                         boolean deletesAnything,
                         boolean editsChainInPlace,
                         boolean mayAutoReplay, boolean mayAutoRetry,
                         boolean mayAutoDelete) {
        public Result {
            Objects.requireNonNull(lines, "lines");
            Objects.requireNonNull(operatorId, "operatorId");
            Objects.requireNonNull(planOperatorId, "planOperatorId");
            Objects.requireNonNull(headHash, "headHash");
            Objects.requireNonNull(planFingerprint, "planFingerprint");
            Objects.requireNonNull(fingerprint, "fingerprint");
            lines = List.copyOf(lines);
            if (lines.size() > MAX_LINES
                    || lines.stream().anyMatch(line -> line == null
                            || line.length() > MAX_LINE_CHARS)) {
                throw new IllegalArgumentException(
                        "archive verification lines must be bounded");
            }
            if (totalEntries < 0 || archivedCount < 0
                    || retainedCount != totalEntries - archivedCount) {
                throw new IllegalArgumentException(
                        "archive verification counts must add up exactly");
            }
            if (operatorId.equals(NIL_OPERATOR)
                    || planOperatorId.equals(NIL_OPERATOR)) {
                throw new IllegalArgumentException(
                        "archive verification requires operator identities");
            }
            if (!isSha256Hex(headHash)
                    || !isSha256Hex(planFingerprint)
                    || !isSha256Hex(fingerprint)) {
                throw new IllegalArgumentException(
                        "head hash and fingerprints must be SHA-256 hex");
            }
            if (!verified || !humanReviewOnly || executesArchive
                    || executesCompaction || deletesAnything
                    || editsChainInPlace || mayAutoReplay
                    || mayAutoRetry || mayAutoDelete) {
                throw new IllegalArgumentException(
                        "archive verification is HUMAN_REVIEW_ONLY and"
                                + " verification-only; it archives,"
                                + " compacts, deletes, edits the chain"
                                + " in place, replays, retries and"
                                + " auto-deletes nothing");
            }
        }
    }

    private OperatorReviewApplicationReceiptArchiveVerification() {
    }

    /**
     * Verify {@code archivedEntryHashes} against {@code plan} for
     * {@code audit}. The operator confirms the plan they executed
     * via {@code confirmPlanFingerprint}. Stale plan, count drift,
     * a receipt/conflict (or any non-not-closed entry) in the
     * archived set, an archived entry whose superseding receipt
     * is not retained, duplicate/unknown hashes, or a missing
     * operator throw before any result is produced. Nothing is
     * archived, compacted or deleted here.
     */
    public static Result verify(List<AuditEntry> audit,
                                int maxAuditEntries,
                                Plan plan,
                                List<String> archivedEntryHashes,
                                UUID operatorId,
                                String confirmPlanFingerprint) {
        Objects.requireNonNull(audit, "audit");
        Objects.requireNonNull(plan, "plan");
        Objects.requireNonNull(archivedEntryHashes,
                "archivedEntryHashes");
        Objects.requireNonNull(confirmPlanFingerprint,
                "confirmPlanFingerprint");
        if (operatorId == null || operatorId.equals(NIL_OPERATOR)) {
            throw new IllegalArgumentException(
                    "archive verification requires an operator"
                            + " identity; missing operator fails closed");
        }
        if (!confirmPlanFingerprint.equals(plan.fingerprint())) {
            throw new IllegalArgumentException(
                    "confirmed plan fingerprint does not match the"
                            + " plan; stale plan fails closed");
        }
        // Re-validate the chain and receipt semantics; a tampered
        // or forged audit throws here, before any counting.
        OperatorReviewApplicationLedger.restore(audit, maxAuditEntries);
        String headHash = audit.isEmpty()
                ? "0".repeat(64) : audit.get(audit.size() - 1).hash();
        if (plan.totalEntries() != audit.size()
                || !plan.headHash().equals(headHash)) {
            throw new IllegalArgumentException(
                    "plan does not belong to this ledger;"
                            + " stale plan fails closed");
        }
        if (archivedEntryHashes.size() != plan.eligibleCount()) {
            throw new IllegalArgumentException(
                    "archived count does not match the plan;"
                            + " archive drift fails closed");
        }
        Set<String> archived = new HashSet<>();
        for (String hash : archivedEntryHashes) {
            if (hash == null || !isSha256Hex(hash)
                    || !archived.add(hash)) {
                throw new IllegalArgumentException(
                        "archived hashes must be unique SHA-256 hex;"
                                + " archive drift fails closed");
            }
        }
        Map<String, AuditEntry> byHash = new HashMap<>();
        Map<String, AuditEntry> receiptByKey = new HashMap<>();
        for (AuditEntry entry : audit) {
            byHash.put(entry.hash(), entry);
            if (entry.status() == Status.RECEIPT_RECORDED) {
                receiptByKey.put(key(entry), entry);
            }
        }
        for (String hash : archived) {
            AuditEntry entry = byHash.get(hash);
            if (entry == null) {
                throw new IllegalArgumentException(
                        "archived hash is not in this ledger;"
                                + " archive drift fails closed");
            }
            if (entry.status() != Status.NOT_CLOSED_HUMAN_REVIEW) {
                throw new IllegalArgumentException(
                        "only superseded not-closed entries may be"
                                + " archived; receipts and conflicts"
                                + " are never archived");
            }
            AuditEntry receipt = receiptByKey.get(key(entry));
            if (receipt == null || receipt.seq() <= entry.seq()
                    || archived.contains(receipt.hash())) {
                throw new IllegalArgumentException(
                        "archived entry has no retained superseding"
                                + " receipt; archive drift fails closed");
            }
        }
        for (ArchiveStep step : plan.steps()) {
            AuditEntry entry = byHash.get(step.entryHash());
            if (entry == null || entry.seq() != step.seq()
                    || !archived.contains(step.entryHash())) {
                throw new IllegalArgumentException(
                        "listed plan step was not archived exactly;"
                                + " archive drift fails closed");
            }
        }
        int retained = audit.size() - archived.size();
        if (retained != plan.retainedCount()) {
            throw new IllegalArgumentException(
                    "retained count does not match the plan;"
                            + " archive drift fails closed");
        }

        List<String> lines = new ArrayList<>();
        lines.add("application receipt archive verification: "
                + archived.size() + " of " + audit.size()
                + " entries archived exactly as planned, "
                + retained + " retained");
        lines.add("operator " + operatorId
                + " confirmed plan fingerprint " + plan.fingerprint()
                + " (planned by " + plan.operatorId() + ")");
        lines.add("head hash " + headHash);
        if (plan.emptyPlan()) {
            lines.add("empty archive plan verified: nothing was"
                    + " archived, nothing to compact");
        }
        lines.add("verification only HUMAN_REVIEW_ONLY: executes"
                + " nothing, deletes nothing, hash chain never edited"
                + " in place; receipts and conflicts retained");
        lines.add("never auto-replay, never auto-retry,"
                + " never auto-delete");
        // Fingerprint covers the full archived set in audit order,
        // including any steps the bounded plan listing omitted.
        StringBuilder canonical = new StringBuilder(
                String.join("\n", lines));
        for (AuditEntry entry : audit) {
            if (archived.contains(entry.hash())) {
                canonical.append('\n').append(entry.seq()).append(':')
                        .append(entry.hash());
            }
        }
        String fingerprint = OperatorReviewResolutionLedger
                .sha256Hex(canonical.toString());
        lines.add("fingerprint " + fingerprint);
        return new Result(lines, audit.size(), archived.size(),
                retained, operatorId, plan.operatorId(), headHash,
                plan.fingerprint(), fingerprint, true, true,
                false, false, false, false, false, false, false);
    }

    private static String key(AuditEntry entry) {
        return entry.source().name() + ":" + entry.id();
    }

    private static boolean isSha256Hex(String text) {
        return text.length() == 64 && text.chars().allMatch(c ->
                (c >= '0' && c <= '9') || (c >= 'a' && c <= 'f'));
    }
}
