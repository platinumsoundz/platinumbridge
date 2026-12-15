package com.platinum.core.review;

import com.platinum.core.review.OperatorReviewQueue.Entry;
import com.platinum.core.review.OperatorReviewQueue.Severity;
import com.platinum.core.review.OperatorReviewQueue.Source;
import com.platinum.core.review.OperatorStartupReconciliation.Report;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Plan-only escalation view over a startup reconciliation {@link Report}:
 * how urgently a human operator should be reminded about each item that
 * is still awaiting review, so the full-tree menu/command/notification
 * wiring has no thresholds left to invent.
 *
 * <p>Safety shape: this class sends no notification, mutates nothing,
 * and delivers, returns and replays nothing; every item's only action
 * stays HUMAN_REVIEW_ONLY and {@code mayAutoReplay} /
 * {@code sendsNotification} are enforced false. Ambiguous, conflicting
 * and clock-skewed entries escalate immediately at any age (a hand-off
 * may already have happened, or the evidence itself is untrustworthy);
 * merely stuck entries are watched, then reminded, then escalated as
 * they age. Pending coordinator applications and stale/orphaned
 * resolutions also escalate immediately: a human decision is waiting to
 * be recorded, or no longer matches reality. Output is bounded with
 * omissions counted, never silently dropped, and ordering is
 * deterministic (level, severity, oldest first, source, id).
 *
 * <p>Pure Java, no Bukkit/Paper types, no 5 Sleeves coupling. Trading
 * stays disabled for public use until full-tree acceptance.
 */
public final class OperatorReviewEscalation {

    public enum Level { ESCALATE_NOW, REMIND, WATCH }

    /** One planned reminder; dueInMillis is 0 when already due. */
    public record Item(Level level, Source source, UUID id, Severity severity,
                       String reason, long ageMillis, long dueInMillis,
                       String action) {
        public Item {
            Objects.requireNonNull(level, "level");
            Objects.requireNonNull(source, "source");
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(reason, "reason");
            if (ageMillis < 0L || dueInMillis < 0L) {
                throw new IllegalArgumentException("ages must be >= 0");
            }
            if (!"HUMAN_REVIEW_ONLY".equals(action)) {
                throw new IllegalArgumentException(
                        "escalation items are human-review-only");
            }
        }
    }

    public record Plan(List<Item> items, int omittedItems,
                       int escalateNow, int remind, int watch,
                       boolean mayAutoReplay, boolean sendsNotification) {
        public Plan {
            items = List.copyOf(items);
            if (items.size() > MAX_ITEMS) {
                throw new IllegalArgumentException("plan exceeds MAX_ITEMS");
            }
            if (omittedItems < 0 || escalateNow < 0 || remind < 0 || watch < 0) {
                throw new IllegalArgumentException("counts must be >= 0");
            }
            if (mayAutoReplay) {
                throw new IllegalArgumentException(
                        "escalation never auto-replays ambiguous hand-offs");
            }
            if (sendsNotification) {
                throw new IllegalArgumentException(
                        "escalation is a plan only; wiring decides any channel");
            }
        }
    }

    public static final int MAX_ITEMS = 200;
    /** Stuck entries are reminded once they reach this age. */
    public static final long REMIND_AFTER_MILLIS = 4L * 60L * 60L * 1000L;
    /** Stuck entries escalate once they reach this age. */
    public static final long ESCALATE_AFTER_MILLIS = 24L * 60L * 60L * 1000L;

    private OperatorReviewEscalation() {
    }

    public static Plan plan(Report report) {
        Objects.requireNonNull(report, "report");
        List<Item> all = new ArrayList<>();
        for (Entry entry : report.awaitingHuman()) {
            all.add(itemFor(entry));
        }
        report.pendingApplications().forEach(p -> all.add(new Item(
                Level.ESCALATE_NOW, p.source(), p.id(), null,
                "approved resolution waiting to be recorded by the owning"
                        + " coordinator (record decided outcome only, never replay)",
                0L, 0L, "HUMAN_REVIEW_ONLY")));
        report.staleResolutions().forEach(p -> all.add(new Item(
                Level.ESCALATE_NOW, p.source(), p.id(), null,
                "resolution is stale: record moved since the decision",
                0L, 0L, "HUMAN_REVIEW_ONLY")));
        report.orphanedResolutions().forEach(p -> all.add(new Item(
                Level.ESCALATE_NOW, p.source(), p.id(), null,
                "resolution has no matching record; never apply blindly",
                0L, 0L, "HUMAN_REVIEW_ONLY")));
        all.sort(Comparator
                .comparingInt((Item i) -> i.level().ordinal())
                .thenComparingInt(i -> i.severity() == null
                        ? -1 : i.severity().ordinal())
                .thenComparing(Comparator.comparingLong(Item::ageMillis).reversed())
                .thenComparing(i -> i.source().name())
                .thenComparing(i -> i.id().toString()));
        int escalate = 0;
        int remind = 0;
        int watch = 0;
        for (Item item : all) {
            switch (item.level()) {
                case ESCALATE_NOW -> escalate++;
                case REMIND -> remind++;
                case WATCH -> watch++;
            }
        }
        int omitted = Math.max(0, all.size() - MAX_ITEMS);
        return new Plan(all.subList(0, Math.min(MAX_ITEMS, all.size())),
                omitted, escalate, remind, watch, false, false);
    }

    private static Item itemFor(Entry entry) {
        long age = entry.ageMillis();
        return switch (entry.severity()) {
            case AMBIGUOUS -> item(Level.ESCALATE_NOW, entry,
                    "ambiguous outcome: a hand-off may already have happened;"
                            + " evidence-based human review only", 0L);
            case CONFLICT -> item(Level.ESCALATE_NOW, entry,
                    "conflicting duplicate records; evidence cannot settle"
                            + " this, escalate to a human", 0L);
            case CLOCK_SKEW -> item(Level.ESCALATE_NOW, entry,
                    "future timestamp: clock evidence is untrustworthy", 0L);
            case STUCK -> age >= ESCALATE_AFTER_MILLIS
                    ? item(Level.ESCALATE_NOW, entry,
                            "stuck in flight for at least 24h", 0L)
                    : age >= REMIND_AFTER_MILLIS
                            ? item(Level.REMIND, entry,
                                    "stuck in flight for at least 4h", 0L)
                            : item(Level.WATCH, entry,
                                    "stuck in flight; remind at 4h",
                                    REMIND_AFTER_MILLIS - age);
        };
    }

    private static Item item(Level level, Entry entry, String reason,
                             long dueInMillis) {
        return new Item(level, entry.source(), entry.id(), entry.severity(),
                reason, entry.ageMillis(), dueInMillis, "HUMAN_REVIEW_ONLY");
    }
}
