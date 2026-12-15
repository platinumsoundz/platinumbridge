package com.platinum.core.review;

import com.platinum.core.review.OperatorReviewApplicationLedger.AuditEntry;
import com.platinum.core.review.OperatorReviewApplicationLedger.Status;
import com.platinum.core.review.OperatorReviewApplicationReceiptExport.Export;
import com.platinum.core.review.OperatorReviewQueue.Source;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Verified archive/compaction plan prep over the slice-19 receipt
 * export retention eligibility (slice 20), so operator menu/command
 * wiring has no archive decision left to invent.
 *
 * <ul>
 *   <li>The plan is bound to one exact export of one exact ledger:
 *       the export is re-derived from the audit through
 *       {@link OperatorReviewApplicationReceiptExport#summarize}
 *       (which re-validates the hash chain and receipt semantics via
 *       {@code restore}) and must match the supplied export exactly,
 *       and the operator must confirm both its fingerprint and the
 *       ledger head hash. Any mismatch is a stale export and fails
 *       closed by throwing, so a plan can never be prepared against
 *       a ledger that has moved on since the operator looked.</li>
 *   <li>Exactly the slice-19 archive-eligible set may be listed: a
 *       not-closed entry superseded by a later receipt for the same
 *       record and past the caller's retention window, listed as
 *       archive-then-compact. Receipts and conflicts are never in
 *       the eligible set, and any unresolved entry or conflict
 *       anywhere in the ledger blocks the whole plan — compaction
 *       prep does not proceed while human review is outstanding.
 *       Future-dated entries and a missing operator identity also
 *       fail closed.</li>
 *   <li>The plan is deterministic, bounded (listed steps capped,
 *       omissions counted, eligible/retained counts exact) and
 *       carries a SHA-256 fingerprint over its lines and the full
 *       eligible set, including any omitted steps. An empty plan is
 *       labelled as empty, never presented as work to do.</li>
 *   <li>Plan-only and HUMAN_REVIEW_ONLY: this class executes no
 *       archive or compaction, deletes nothing, never edits the hash
 *       chain in place, and never auto-replays, auto-retries or
 *       auto-deletes (all enforced false). A future operator-driven
 *       executor in the full tree must archive first, verify, and
 *       only then compact into a new chain segment.</li>
 * </ul>
 *
 * <p>Pure Java, no Bukkit/Paper types, no 5 Sleeves coupling.
 * Trading stays disabled for public use until full-tree acceptance.
 */
public final class OperatorReviewApplicationReceiptArchivePlan {

    public static final int MAX_LINES = 128;
    public static final int MAX_LINE_CHARS = 200;
    public static final int MAX_LISTED_STEPS = 100;
    private static final UUID NIL_OPERATOR = new UUID(0L, 0L);

    /** The only action a plan step may ever describe. */
    public enum StepAction {
        ARCHIVE_THEN_COMPACT
    }

    /** One eligible entry, named exactly; describes, never executes. */
    public record ArchiveStep(long seq, Source source, UUID id,
                              long atMillis, String entryHash,
                              long supersedingReceiptSeq,
                              StepAction action) {
        public ArchiveStep {
            Objects.requireNonNull(source, "source");
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(entryHash, "entryHash");
            Objects.requireNonNull(action, "action");
            if (seq < 1L || atMillis < 0L
                    || supersedingReceiptSeq <= seq) {
                throw new IllegalArgumentException(
                        "archive step seq/times out of bounds");
            }
            if (!isSha256Hex(entryHash)) {
                throw new IllegalArgumentException(
                        "archive step entry hash must be SHA-256 hex");
            }
        }
    }

    /** Bounded archive plan; plan-only, deletes and replays nothing. */
    public record Plan(List<String> lines, List<ArchiveStep> steps,
                       int totalEntries, int eligibleCount,
                       int omittedCount, int retainedCount,
                       UUID operatorId, String headHash,
                       String exportFingerprint, String fingerprint,
                       boolean emptyPlan, boolean humanReviewOnly,
                       boolean executesArchive,
                       boolean executesCompaction,
                       boolean deletesAnything,
                       boolean editsChainInPlace,
                       boolean mayAutoReplay, boolean mayAutoRetry,
                       boolean mayAutoDelete) {
        public Plan {
            Objects.requireNonNull(lines, "lines");
            Objects.requireNonNull(steps, "steps");
            Objects.requireNonNull(operatorId, "operatorId");
            Objects.requireNonNull(headHash, "headHash");
            Objects.requireNonNull(exportFingerprint,
                    "exportFingerprint");
            Objects.requireNonNull(fingerprint, "fingerprint");
            lines = List.copyOf(lines);
            steps = List.copyOf(steps);
            if (lines.size() > MAX_LINES
                    || lines.stream().anyMatch(line -> line == null
                            || line.length() > MAX_LINE_CHARS)) {
                throw new IllegalArgumentException(
                        "archive plan lines must be bounded");
            }
            if (steps.size() > MAX_LISTED_STEPS
                    || steps.stream().anyMatch(Objects::isNull)) {
                throw new IllegalArgumentException(
                        "archive plan steps must be bounded");
            }
            for (int i = 1; i < steps.size(); i++) {
                if (steps.get(i).seq() <= steps.get(i - 1).seq()) {
                    throw new IllegalArgumentException(
                            "archive plan steps must be in seq order");
                }
            }
            if (totalEntries < 0 || eligibleCount < 0
                    || omittedCount != eligibleCount - steps.size()
                    || retainedCount != totalEntries - eligibleCount) {
                throw new IllegalArgumentException(
                        "archive plan counts must add up exactly");
            }
            if (operatorId.equals(NIL_OPERATOR)) {
                throw new IllegalArgumentException(
                        "archive plan requires an operator identity");
            }
            if (!isSha256Hex(headHash)
                    || !isSha256Hex(exportFingerprint)
                    || !isSha256Hex(fingerprint)) {
                throw new IllegalArgumentException(
                        "head hash and fingerprints must be SHA-256 hex");
            }
            if (emptyPlan != (eligibleCount == 0)) {
                throw new IllegalArgumentException(
                        "empty archive plan must be labelled exactly");
            }
            if (!humanReviewOnly || executesArchive
                    || executesCompaction || deletesAnything
                    || editsChainInPlace || mayAutoReplay
                    || mayAutoRetry || mayAutoDelete) {
                throw new IllegalArgumentException(
                        "archive plan is HUMAN_REVIEW_ONLY and"
                                + " plan-only; it archives, compacts,"
                                + " deletes, edits the chain in place,"
                                + " replays, retries and auto-deletes"
                                + " nothing");
            }
        }
    }

    private OperatorReviewApplicationReceiptArchivePlan() {
    }

    /**
     * Prepare the archive/compaction plan for {@code audit} bound to
     * {@code export}. The operator confirms the export they reviewed
     * via {@code confirmFingerprint} and {@code confirmHeadHash}.
     * Stale export, fingerprint/head mismatch, unresolved or
     * conflict entries, future-dated entries, a receipt/conflict in
     * the eligible set, or a missing operator throw before any plan
     * is produced. Nothing is archived, compacted or deleted.
     */
    public static Plan prepare(List<AuditEntry> audit,
                               int maxAuditEntries,
                               Export export,
                               long nowMillis,
                               long retentionMillis,
                               UUID operatorId,
                               String confirmFingerprint,
                               String confirmHeadHash) {
        Objects.requireNonNull(audit, "audit");
        Objects.requireNonNull(export, "export");
        Objects.requireNonNull(confirmFingerprint,
                "confirmFingerprint");
        Objects.requireNonNull(confirmHeadHash, "confirmHeadHash");
        if (operatorId == null || operatorId.equals(NIL_OPERATOR)) {
            throw new IllegalArgumentException(
                    "archive plan requires an operator identity;"
                            + " missing operator fails closed");
        }
        if (nowMillis < 0L || retentionMillis < 0L) {
            throw new IllegalArgumentException(
                    "now/retention must be >= 0");
        }
        if (!confirmFingerprint.equals(export.fingerprint())
                || !confirmHeadHash.equals(export.headHash())) {
            throw new IllegalArgumentException(
                    "confirmed fingerprint/head hash do not match the"
                            + " export; stale export fails closed");
        }
        // Re-derive the export from the audit itself (restore +
        // future-dated checks inside summarize). If the ledger, the
        // retention window or eligibility has moved since the
        // operator reviewed the export, it no longer matches.
        Export fresh = OperatorReviewApplicationReceiptExport
                .summarize(audit, maxAuditEntries, nowMillis,
                        retentionMillis);
        if (!fresh.equals(export)) {
            throw new IllegalArgumentException(
                    "export no longer matches the ledger;"
                            + " stale export fails closed");
        }
        if (export.unresolvedCount() > 0) {
            throw new IllegalArgumentException(
                    "unresolved entries block archive planning;"
                            + " human review first");
        }
        if (export.conflictCount() > 0) {
            throw new IllegalArgumentException(
                    "conflict entries block archive planning;"
                            + " human review first");
        }

        Map<String, AuditEntry> receiptByKey = new HashMap<>();
        for (AuditEntry entry : audit) {
            if (entry.status() == Status.RECEIPT_RECORDED) {
                receiptByKey.put(key(entry), entry);
            }
        }
        List<ArchiveStep> eligible = new ArrayList<>();
        for (AuditEntry entry : audit) {
            if (entry.status() != Status.NOT_CLOSED_HUMAN_REVIEW) {
                continue;
            }
            AuditEntry receipt = receiptByKey.get(key(entry));
            if (receipt == null) {
                // Unresolved: already blocked above via the export
                // count; kept explicit so eligibility can never
                // silently include an unresolved entry.
                throw new IllegalArgumentException(
                        "unresolved entry blocks archive planning;"
                                + " human review first");
            }
            if (retentionMillis > nowMillis
                    || entry.atMillis() > nowMillis - retentionMillis) {
                continue;
            }
            if (receipt.seq() <= entry.seq()) {
                throw new IllegalArgumentException(
                        "superseding receipt must follow the entry;"
                                + " refusing archive plan");
            }
            eligible.add(new ArchiveStep(entry.seq(), entry.source(),
                    entry.id(), entry.atMillis(), entry.hash(),
                    receipt.seq(), StepAction.ARCHIVE_THEN_COMPACT));
        }
        if (eligible.size() != export.archiveEligibleCount()) {
            throw new IllegalArgumentException(
                    "eligible set does not match the export;"
                            + " stale export fails closed");
        }

        List<ArchiveStep> listed = eligible.size() > MAX_LISTED_STEPS
                ? eligible.subList(0, MAX_LISTED_STEPS) : eligible;
        int omitted = eligible.size() - listed.size();

        List<String> lines = new ArrayList<>();
        lines.add("application receipt archive plan: "
                + eligible.size() + " of " + audit.size()
                + " entries archive-then-compact eligible, "
                + (audit.size() - eligible.size()) + " retained");
        lines.add("operator " + operatorId
                + " confirmed export fingerprint "
                + export.fingerprint());
        lines.add("head hash " + export.headHash());
        if (eligible.isEmpty()) {
            lines.add("empty archive plan: no superseded not-closed"
                    + " entries past retention; nothing to archive");
        }
        for (ArchiveStep step : listed) {
            lines.add(clean("archive-then-compact #" + step.seq()
                    + " " + step.source() + " " + step.id()
                    + " superseded by receipt #"
                    + step.supersedingReceiptSeq()));
        }
        if (omitted > 0) {
            lines.add(omitted + " eligible steps omitted (bounded"
                    + " plan); counts and fingerprint remain exact");
        }
        lines.add("plan only HUMAN_REVIEW_ONLY: executes nothing,"
                + " deletes nothing, hash chain never edited in place;"
                + " receipts and conflicts are never archived");
        lines.add("never auto-replay, never auto-retry,"
                + " never auto-delete");
        // Fingerprint covers the full eligible set, including any
        // steps omitted from the bounded listing.
        StringBuilder canonical = new StringBuilder(
                String.join("\n", lines));
        for (ArchiveStep step : eligible) {
            canonical.append('\n').append(step.seq()).append(':')
                    .append(step.entryHash()).append(':')
                    .append(step.supersedingReceiptSeq());
        }
        String fingerprint = OperatorReviewResolutionLedger
                .sha256Hex(canonical.toString());
        lines.add("fingerprint " + fingerprint);
        return new Plan(lines, listed, audit.size(), eligible.size(),
                omitted, audit.size() - eligible.size(), operatorId,
                export.headHash(), export.fingerprint(), fingerprint,
                eligible.isEmpty(), true,
                false, false, false, false, false, false, false);
    }

    private static String key(AuditEntry entry) {
        return entry.source().name() + ":" + entry.id();
    }

    private static String clean(String line) {
        String stripped = line.chars()
                .filter(c -> !Character.isISOControl(c))
                .collect(StringBuilder::new, StringBuilder::appendCodePoint,
                        StringBuilder::append)
                .toString();
        return stripped.length() > MAX_LINE_CHARS
                ? stripped.substring(0, MAX_LINE_CHARS) : stripped;
    }

    private static boolean isSha256Hex(String text) {
        return text.length() == 64 && text.chars().allMatch(c ->
                (c >= '0' && c <= '9') || (c >= 'a' && c <= 'f'));
    }
}
