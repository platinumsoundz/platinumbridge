package com.platinum.core.review;

import com.platinum.core.review.OperatorReviewApplicationLedger.AuditEntry;
import com.platinum.core.review.OperatorReviewApplicationLedger.Status;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Read-only receipt export / audit summary and retention plan for
 * the slice-18 application ledger (slice 19), so operator
 * menu/command wiring has no export or pruning decision left to
 * invent.
 *
 * <ul>
 *   <li>The audit is re-validated through
 *       {@link OperatorReviewApplicationLedger#restore} before
 *       anything is summarised: a broken hash chain or forged
 *       receipt semantics fail closed by throwing, so an export can
 *       never launder a tampered ledger into a clean summary.</li>
 *   <li>Counts are exact (receipts, not-closed, conflicts,
 *       unresolved entries with no receipt); detail lines for
 *       receipts and conflicts are bounded with omissions counted,
 *       never silently dropped, and control characters are stripped
 *       so a state label cannot forge export lines. The export
 *       carries a SHA-256 fingerprint over its own lines and the
 *       ledger head hash, so two exports can be compared without
 *       trusting either.</li>
 *   <li>Retention is plan-only. Receipts and conflicts are never
 *       archive-eligible; only a not-closed entry superseded by a
 *       later receipt for the same record and older than the
 *       caller's retention window is eligible, and even then only
 *       for archive-then-compact by an operator in the full tree —
 *       the hash chain means entries are never deleted in place.
 *       This class executes no pruning and deletes nothing.</li>
 *   <li>Nothing here applies, retries or replays a hand-off
 *       ({@code mayAutoReplay}/{@code mayAutoRetry} enforced false),
 *       and a conflict or unresolved entry keeps operator attention
 *       required in the summary.</li>
 * </ul>
 *
 * <p>Pure Java, no Bukkit/Paper types, no 5 Sleeves coupling.
 * Trading stays disabled for public use until full-tree acceptance.
 */
public final class OperatorReviewApplicationReceiptExport {

    public static final int MAX_LINES = 128;
    public static final int MAX_LINE_CHARS = 200;
    public static final int MAX_DETAIL_LINES = 100;
    static final long MAX_CLOCK_SKEW_MILLIS = 60_000L;

    /** Bounded export summary; plan-only, deletes and replays nothing. */
    public record Export(List<String> lines, int totalEntries,
                         int receiptCount, int notClosedCount,
                         int conflictCount, int unresolvedCount,
                         int omittedDetailLines, int archiveEligibleCount,
                         String headHash, String fingerprint,
                         boolean requiresHumanReview,
                         boolean executesPruning, boolean deletesAnything,
                         boolean mayAutoReplay, boolean mayAutoRetry) {
        public Export {
            Objects.requireNonNull(lines, "lines");
            Objects.requireNonNull(headHash, "headHash");
            Objects.requireNonNull(fingerprint, "fingerprint");
            lines = List.copyOf(lines);
            if (lines.size() > MAX_LINES
                    || lines.stream().anyMatch(line -> line == null
                            || line.length() > MAX_LINE_CHARS)) {
                throw new IllegalArgumentException(
                        "export lines must be bounded");
            }
            if (totalEntries < 0 || receiptCount < 0
                    || notClosedCount < 0 || conflictCount < 0
                    || unresolvedCount < 0 || omittedDetailLines < 0
                    || archiveEligibleCount < 0
                    || totalEntries != receiptCount + notClosedCount
                            + conflictCount
                    || unresolvedCount > notClosedCount
                    || archiveEligibleCount > notClosedCount) {
                throw new IllegalArgumentException(
                        "export counts must add up");
            }
            if (!isSha256Hex(headHash) || !isSha256Hex(fingerprint)) {
                throw new IllegalArgumentException(
                        "head hash and fingerprint must be SHA-256 hex");
            }
            if (requiresHumanReview
                    != (conflictCount > 0 || unresolvedCount > 0)) {
                throw new IllegalArgumentException(
                        "operator attention must match the contents");
            }
            if (executesPruning || deletesAnything || mayAutoReplay
                    || mayAutoRetry) {
                throw new IllegalArgumentException(
                        "receipt export is plan-only; it prunes, deletes,"
                                + " replays and retries nothing");
            }
        }
    }

    private OperatorReviewApplicationReceiptExport() {
    }

    /**
     * Summarise {@code audit} (as returned by the ledger/store) for
     * export. Tampered, forged, over-cap or future-dated audits and
     * untrustworthy times throw before any summary is produced.
     */
    public static Export summarize(List<AuditEntry> audit,
                                   int maxAuditEntries,
                                   long nowMillis,
                                   long retentionMillis) {
        Objects.requireNonNull(audit, "audit");
        if (nowMillis < 0L || retentionMillis < 0L) {
            throw new IllegalArgumentException(
                    "now/retention must be >= 0");
        }
        // Re-validate chain + receipt semantics; never summarise a
        // ledger the ledger itself would refuse to restore.
        OperatorReviewApplicationLedger.restore(audit, maxAuditEntries);

        int receipts = 0;
        int notClosed = 0;
        int conflicts = 0;
        Set<String> receiptedKeys = new HashSet<>();
        for (AuditEntry entry : audit) {
            if (entry.atMillis() > nowMillis + MAX_CLOCK_SKEW_MILLIS) {
                throw new IllegalArgumentException(
                        "audit entry is future-dated; refusing export");
            }
            switch (entry.status()) {
                case RECEIPT_RECORDED -> {
                    receipts++;
                    receiptedKeys.add(key(entry));
                }
                case NOT_CLOSED_HUMAN_REVIEW -> notClosed++;
                case CONFLICTING_VERIFICATION_FAIL_CLOSED -> conflicts++;
                case ALREADY_RECORDED_IDEMPOTENT,
                        AUDIT_FULL_FAIL_CLOSED ->
                        throw new IllegalArgumentException(
                                "idempotent/audit-full outcome is never"
                                        + " audited");
            }
        }
        Set<String> unresolvedKeys = new HashSet<>();
        int archiveEligible = 0;
        for (AuditEntry entry : audit) {
            if (entry.status() != Status.NOT_CLOSED_HUMAN_REVIEW) {
                continue;
            }
            if (!receiptedKeys.contains(key(entry))) {
                unresolvedKeys.add(key(entry));
            } else if (retentionMillis <= nowMillis
                    && entry.atMillis() <= nowMillis - retentionMillis) {
                // Superseded by a receipt and past retention: the
                // only entries an operator may archive-then-compact.
                archiveEligible++;
            }
        }
        int unresolved = unresolvedKeys.size();
        String headHash = audit.isEmpty()
                ? OperatorReviewApplicationLedger.GENESIS_HASH
                : audit.get(audit.size() - 1).hash();

        List<String> lines = new ArrayList<>();
        lines.add("application receipt export: " + audit.size()
                + " entries, " + receipts + " receipts, " + notClosed
                + " not-closed, " + conflicts + " conflicts, "
                + unresolved + " unresolved");
        lines.add("audit capacity " + audit.size() + "/"
                + maxAuditEntries + " (" + (maxAuditEntries == 0 ? 0
                        : audit.size() * 100 / maxAuditEntries) + "%)");
        lines.add("head hash " + headHash);
        lines.add(conflicts > 0 || unresolved > 0
                ? "operator attention required; conflicts and"
                        + " unresolved entries are human-review only"
                : "no operator attention required");
        lines.add("retention plan only: " + archiveEligible
                + " superseded not-closed entries archive-eligible;"
                + " receipts and conflicts are never pruned and the"
                + " hash chain is never edited in place");

        int detail = 0;
        int omitted = 0;
        for (AuditEntry entry : audit) {
            if (entry.status() == Status.NOT_CLOSED_HUMAN_REVIEW) {
                continue;
            }
            if (detail >= MAX_DETAIL_LINES) {
                omitted++;
                continue;
            }
            detail++;
            lines.add(clean(entry.status() == Status.RECEIPT_RECORDED
                    ? "receipt #" + entry.seq() + " " + entry.source()
                            + " " + entry.id() + " "
                            + entry.expectedState() + " -> "
                            + entry.closedState()
                    : "conflict #" + entry.seq() + " " + entry.source()
                            + " " + entry.id()
                            + " original receipt stands"));
        }
        if (omitted > 0) {
            lines.add(omitted + " detail lines omitted (bounded"
                    + " export); counts above remain exact");
        }
        lines.add("never auto-replay, never auto-retry");
        String fingerprint = OperatorReviewResolutionLedger.sha256Hex(
                String.join("\n", lines));
        lines.add("fingerprint " + fingerprint);
        return new Export(lines, audit.size(), receipts, notClosed,
                conflicts, unresolved, omitted, archiveEligible,
                headHash, fingerprint,
                conflicts > 0 || unresolved > 0,
                false, false, false, false);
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
