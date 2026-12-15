package com.platinum.core.review;

import com.platinum.core.review.OperatorReviewQueue.Entry;
import com.platinum.core.review.OperatorReviewQueue.Severity;
import com.platinum.core.review.OperatorReviewQueue.Source;
import com.platinum.core.review.OperatorStartupReconciliation.PendingApplication;
import com.platinum.core.review.OperatorStartupReconciliation.Report;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Read-only operator view model over a startup reconciliation
 * {@link Report}: the bounded, deterministic lines an operator menu or
 * command would render, prepared as pure Java so the full-tree UI wiring
 * has nothing left to decide.
 *
 * <p>Safety shape: rendering never mutates, delivers, returns or replays
 * anything; the only action ever offered is HUMAN_REVIEW_ONLY, and
 * pending applications are labelled "record decided outcome only, never
 * replay". Ids are shown in full (operators need the exact id to inspect
 * the owning store) but no player names, item contents or other personal
 * data exist in this model to leak. Output is bounded: at most
 * {@link #MAX_LINES} lines, with anything beyond that counted as omitted
 * rather than silently dropped, and every line is length-capped with
 * control characters stripped so a hostile state string cannot forge
 * extra report lines.
 *
 * <p>Pure Java, no Bukkit/Paper types, no 5 Sleeves coupling. Trading
 * stays disabled for public use until full-tree acceptance.
 */
public final class OperatorReviewReport {

    public static final int MAX_LINES = 64;
    public static final int MAX_LINE_CHARS = 200;

    /** Rendered report: header, bounded lines, honest omission count. */
    public record View(String headline, List<String> lines, int omittedLines,
                       boolean requiresOperatorAttention, boolean mayAutoReplay) {
        public View {
            Objects.requireNonNull(headline, "headline");
            lines = List.copyOf(lines);
            if (lines.size() > MAX_LINES) {
                throw new IllegalArgumentException("report exceeds MAX_LINES");
            }
            if (omittedLines < 0) {
                throw new IllegalArgumentException("omittedLines must be >= 0");
            }
            if (mayAutoReplay) {
                throw new IllegalArgumentException(
                        "operator report never auto-replays ambiguous hand-offs");
            }
            if (headline.length() > MAX_LINE_CHARS
                    || lines.stream().anyMatch(l -> l.length() > MAX_LINE_CHARS)) {
                throw new IllegalArgumentException("report line exceeds MAX_LINE_CHARS");
            }
        }
    }

    private OperatorReviewReport() {
    }

    public static View render(Report report) {
        Objects.requireNonNull(report, "report");
        List<String> all = new ArrayList<>();
        Map<Severity, Integer> bySeverity = new EnumMap<>(Severity.class);
        for (Entry entry : report.awaitingHuman()) {
            bySeverity.merge(entry.severity(), 1, Integer::sum);
        }
        all.add("awaiting human review: " + report.awaitingHuman().size()
                + severitySummary(bySeverity)
                + (report.queue().overflowCount() > 0
                        ? " (+" + report.queue().overflowCount()
                                + " beyond queue bound)" : ""));
        for (Entry entry : report.awaitingHuman()) {
            all.add(line(entry.severity().name(), entry.source(), entry.id(),
                    entry.state(), "age " + ageText(entry.ageMillis())
                            + ", action HUMAN_REVIEW_ONLY"));
        }
        all.add("pending coordinator applications (record decided outcome"
                + " only, never replay): " + report.pendingApplications().size());
        for (PendingApplication pending : report.pendingApplications()) {
            all.add(line("PENDING", pending.source(), pending.id(),
                    pending.expectedState(), pending.kind().name()));
        }
        all.add("stale resolutions (record moved since decision): "
                + report.staleResolutions().size());
        for (PendingApplication stale : report.staleResolutions()) {
            all.add(line("STALE", stale.source(), stale.id(),
                    stale.expectedState(), stale.kind().name()));
        }
        all.add("orphaned resolutions (no matching record, never apply"
                + " blindly): " + report.orphanedResolutions().size());
        for (PendingApplication orphan : report.orphanedResolutions()) {
            all.add(line("ORPHANED", orphan.source(), orphan.id(),
                    orphan.expectedState(), orphan.kind().name()));
        }
        all.add("closed resolutions: " + report.closedResolutions()
                + "; recovery divergences remaining: "
                + report.recoveryRemaining().size()
                + "; escrow divergences: " + report.escrowDivergences().size()
                + "; healthy records excluded: "
                + report.queue().healthyExcluded());
        String headline = report.requiresOperatorAttention()
                ? "OPERATOR ATTENTION REQUIRED - ambiguous outcomes are"
                        + " never auto-replayed"
                : "no operator attention required";
        int omitted = Math.max(0, all.size() - MAX_LINES);
        return new View(cap(headline),
                all.subList(0, Math.min(MAX_LINES, all.size())).stream()
                        .map(OperatorReviewReport::cap).toList(),
                omitted, report.requiresOperatorAttention(), false);
    }

    private static String severitySummary(Map<Severity, Integer> bySeverity) {
        if (bySeverity.isEmpty()) {
            return "";
        }
        StringBuilder out = new StringBuilder(" (");
        boolean first = true;
        for (Severity severity : Severity.values()) {
            Integer count = bySeverity.get(severity);
            if (count == null) {
                continue;
            }
            if (!first) {
                out.append(", ");
            }
            out.append(severity.name()).append('=').append(count);
            first = false;
        }
        return out.append(')').toString();
    }

    private static String line(String tag, Source source, UUID id,
                               String state, String detail) {
        return tag + " " + source.name() + " " + id + " state=" + state
                + " " + detail;
    }

    private static String ageText(long ageMillis) {
        long minutes = ageMillis / 60_000L;
        if (minutes < 60L) {
            return minutes + "m";
        }
        return (minutes / 60L) + "h" + (minutes % 60L) + "m";
    }

    /** Strip control characters (no forged lines) and cap length. */
    private static String cap(String text) {
        String clean = text.replaceAll("[\\p{Cntrl}]", "?");
        return clean.length() <= MAX_LINE_CHARS
                ? clean : clean.substring(0, MAX_LINE_CHARS - 1) + "~";
    }
}
