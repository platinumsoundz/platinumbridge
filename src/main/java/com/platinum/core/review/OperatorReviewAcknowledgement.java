package com.platinum.core.review;

import com.platinum.core.review.OperatorReviewEscalation.Item;
import com.platinum.core.review.OperatorReviewEscalation.Level;
import com.platinum.core.review.OperatorReviewEscalation.Plan;
import com.platinum.core.review.OperatorReviewQueue.Source;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Operator acknowledgement ("seen, handling it") over an escalation
 * {@link Plan}: an ack quiets the reminder for a bounded time so two
 * operators do not chase the same entry, and nothing more. An ack is
 * not a resolution: it never records an outcome, never delivers,
 * returns or replays anything, and the entry stays in review until
 * the owning coordinator plus a human resolve it through
 * {@link OperatorReviewResolution}. When the ack expires the item
 * resurfaces at its original level.
 *
 * <p>Safety shape: only items present in the current plan can be
 * acked (an ack for a vanished or invented id is reported stale,
 * never silently kept); duplicate acks for one item fail closed so
 * ownership of the follow-up is unambiguous; ack lifetime is capped
 * by urgency (escalate-now items resurface within the hour, so an
 * ambiguous hand-off cannot be snoozed away); future-dated acks
 * beyond a small clock-skew allowance are rejected as untrustworthy
 * evidence; output is bounded with omissions counted. Every item's
 * only action stays HUMAN_REVIEW_ONLY and {@code mayAutoReplay} /
 * {@code resolvesEntry} are enforced false.
 *
 * <p>Pure Java, no Bukkit/Paper types, no 5 Sleeves coupling. Trading
 * stays disabled for public use until full-tree acceptance.
 */
public final class OperatorReviewAcknowledgement {

    /** One operator's bounded "seen" claim on a plan item. */
    public record Ack(Source source, UUID id, UUID operatorId,
                      long ackedAtMillis, long expiresAtMillis) {
        public Ack {
            Objects.requireNonNull(source, "source");
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(operatorId, "operatorId");
            if (ackedAtMillis < 0L || expiresAtMillis <= ackedAtMillis) {
                throw new IllegalArgumentException(
                        "ack expiry must be after the ack time");
            }
        }
    }

    /** Plan items split by live ack coverage; acks resolve nothing. */
    public record View(List<Item> active, List<Item> acknowledged,
                       List<Ack> staleAcks, int omittedItems,
                       long nextAckExpiryMillis,
                       boolean mayAutoReplay, boolean resolvesEntry) {
        public View {
            active = List.copyOf(active);
            acknowledged = List.copyOf(acknowledged);
            staleAcks = List.copyOf(staleAcks);
            if (active.size() + acknowledged.size() > MAX_ITEMS) {
                throw new IllegalArgumentException("view exceeds MAX_ITEMS");
            }
            if (omittedItems < 0 || nextAckExpiryMillis < 0L) {
                throw new IllegalArgumentException(
                        "counts and expiry must be >= 0");
            }
            if (mayAutoReplay) {
                throw new IllegalArgumentException(
                        "acknowledgement never auto-replays ambiguous"
                                + " hand-offs");
            }
            if (resolvesEntry) {
                throw new IllegalArgumentException(
                        "acknowledgement is seen-only; it never resolves"
                                + " a review entry");
            }
        }
    }

    public static final int MAX_ITEMS = 200;
    /** Escalate-now items resurface within the hour, ack or not. */
    public static final long MAX_ESCALATE_ACK_MILLIS = 60L * 60L * 1000L;
    /** Remind items may be acked for at most a day. */
    public static final long MAX_REMIND_ACK_MILLIS = 24L * 60L * 60L * 1000L;
    /** Watch items may be acked until their remind time at most. */
    public static final long MAX_WATCH_ACK_MILLIS = 4L * 60L * 60L * 1000L;
    /** Future-dated acks beyond this skew are untrustworthy. */
    public static final long MAX_CLOCK_SKEW_MILLIS = 60L * 1000L;

    private OperatorReviewAcknowledgement() {
    }

    /**
     * Split {@code plan} items into active vs live-acked at
     * {@code nowMillis}. Expired acks resurface their item; acks for
     * items no longer in the plan are reported stale. Invalid ack
     * sets (duplicates, over-long lifetimes, future-dated) fail
     * closed by throwing, so wiring cannot quietly snooze review.
     */
    public static View view(Plan plan, List<Ack> acks, long nowMillis) {
        Objects.requireNonNull(plan, "plan");
        Objects.requireNonNull(acks, "acks");
        if (nowMillis < 0L) {
            throw new IllegalArgumentException("now must be >= 0");
        }
        if (acks.size() > MAX_ITEMS) {
            throw new IllegalArgumentException("too many acknowledgements");
        }
        Set<String> seen = new HashSet<>();
        for (Ack ack : acks) {
            Objects.requireNonNull(ack, "ack");
            if (!seen.add(ack.source().name() + ":" + ack.id())) {
                throw new IllegalArgumentException(
                        "duplicate acknowledgement for one entry;"
                                + " follow-up ownership must be unambiguous");
            }
            if (ack.ackedAtMillis() > nowMillis + MAX_CLOCK_SKEW_MILLIS) {
                throw new IllegalArgumentException(
                        "acknowledgement is future-dated beyond clock"
                                + " skew; evidence untrustworthy");
            }
        }
        List<Item> active = new ArrayList<>();
        List<Item> acknowledged = new ArrayList<>();
        Set<String> matched = new HashSet<>();
        long nextExpiry = 0L;
        for (Item item : plan.items()) {
            Ack ack = null;
            for (Ack candidate : acks) {
                if (candidate.source() == item.source()
                        && candidate.id().equals(item.id())) {
                    ack = candidate;
                    break;
                }
            }
            if (ack == null) {
                active.add(item);
                continue;
            }
            matched.add(ack.source().name() + ":" + ack.id());
            long lifetime = ack.expiresAtMillis() - ack.ackedAtMillis();
            if (lifetime > maxAckMillis(item.level())) {
                throw new IllegalArgumentException(
                        "acknowledgement lifetime exceeds the cap for "
                                + item.level()
                                + "; urgent review cannot be snoozed away");
            }
            if (ack.expiresAtMillis() > nowMillis) {
                acknowledged.add(item);
                if (nextExpiry == 0L
                        || ack.expiresAtMillis() < nextExpiry) {
                    nextExpiry = ack.expiresAtMillis();
                }
            } else {
                // Expired ack: the item resurfaces at its own level.
                active.add(item);
            }
        }
        List<Ack> stale = new ArrayList<>();
        for (Ack ack : acks) {
            if (!matched.contains(ack.source().name() + ":" + ack.id())) {
                stale.add(ack);
            }
        }
        int omitted = Math.max(0,
                active.size() + acknowledged.size() - MAX_ITEMS);
        int keepActive = Math.min(active.size(), MAX_ITEMS);
        int keepAcked = Math.min(acknowledged.size(),
                MAX_ITEMS - keepActive);
        return new View(active.subList(0, keepActive),
                acknowledged.subList(0, keepAcked), stale, omitted,
                nextExpiry, false, false);
    }

    private static long maxAckMillis(Level level) {
        return switch (level) {
            case ESCALATE_NOW -> MAX_ESCALATE_ACK_MILLIS;
            case REMIND -> MAX_REMIND_ACK_MILLIS;
            case WATCH -> MAX_WATCH_ACK_MILLIS;
        };
    }
}
