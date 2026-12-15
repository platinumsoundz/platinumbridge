package com.platinum.core.review;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.platinum.core.review.OperatorReviewAcknowledgement.Ack;
import com.platinum.core.review.OperatorReviewAcknowledgement.View;
import com.platinum.core.review.OperatorReviewEscalation.Item;
import com.platinum.core.review.OperatorReviewEscalation.Level;
import com.platinum.core.review.OperatorReviewEscalation.Plan;
import com.platinum.core.review.OperatorReviewQueue.Severity;
import com.platinum.core.review.OperatorReviewQueue.Source;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * Authored tests for operator acknowledgement over the escalation
 * plan. Pure Java; evidence level implemented (unverified) until run
 * on a Java 25 host (no JDK locally).
 */
class OperatorReviewAcknowledgementTest {

    private static final long HOUR = 60L * 60L * 1000L;
    private static final long NOW = 10L * HOUR;

    private static UUID id(int n) {
        return UUID.fromString(String.format("00000000-0000-4000-8000-%012d", n));
    }

    private static Item item(int n, Level level) {
        return new Item(level, Source.TRADE_ESCROW, id(n),
                Severity.AMBIGUOUS, "reason", HOUR, 0L, "HUMAN_REVIEW_ONLY");
    }

    private static Plan plan(Item... items) {
        return new Plan(List.of(items), 0, 0, 0, 0, false, false);
    }

    private static Ack ack(int n, long ackedAt, long expiresAt) {
        return new Ack(Source.TRADE_ESCROW, id(n), id(900), ackedAt, expiresAt);
    }

    @Test
    void liveAckQuietsItemButResolvesAndReplaysNothing() {
        View view = OperatorReviewAcknowledgement.view(
                plan(item(1, Level.ESCALATE_NOW), item(2, Level.REMIND)),
                List.of(ack(1, NOW - HOUR / 2, NOW + HOUR / 2)), NOW);
        assertEquals(1, view.active().size());
        assertEquals(id(2), view.active().get(0).id());
        assertEquals(1, view.acknowledged().size());
        assertEquals(NOW + HOUR / 2, view.nextAckExpiryMillis());
        assertFalse(view.mayAutoReplay());
        assertFalse(view.resolvesEntry());
        assertTrue(view.staleAcks().isEmpty());
    }

    @Test
    void expiredAckResurfacesItemAtItsOwnLevel() {
        View view = OperatorReviewAcknowledgement.view(
                plan(item(1, Level.ESCALATE_NOW)),
                List.of(ack(1, NOW - HOUR, NOW)), NOW);
        assertEquals(1, view.active().size());
        assertTrue(view.acknowledged().isEmpty());
        assertEquals(0L, view.nextAckExpiryMillis());
    }

    @Test
    void ackForVanishedItemIsStaleNeverKept() {
        View view = OperatorReviewAcknowledgement.view(
                plan(item(1, Level.WATCH)),
                List.of(ack(7, NOW, NOW + HOUR)), NOW);
        assertEquals(1, view.active().size());
        assertEquals(1, view.staleAcks().size());
        assertEquals(id(7), view.staleAcks().get(0).id());
    }

    @Test
    void urgentItemsCannotBeSnoozedBeyondTheirCap() {
        assertThrows(IllegalArgumentException.class, () ->
                OperatorReviewAcknowledgement.view(
                        plan(item(1, Level.ESCALATE_NOW)),
                        List.of(ack(1, NOW, NOW + 2L * HOUR)), NOW));
        assertThrows(IllegalArgumentException.class, () ->
                OperatorReviewAcknowledgement.view(
                        plan(item(1, Level.REMIND)),
                        List.of(ack(1, NOW, NOW + 25L * HOUR)), NOW));
        // Exactly at the cap is allowed.
        View view = OperatorReviewAcknowledgement.view(
                plan(item(1, Level.ESCALATE_NOW)),
                List.of(ack(1, NOW, NOW + HOUR)), NOW);
        assertEquals(1, view.acknowledged().size());
    }

    @Test
    void duplicateAndFutureDatedAcksFailClosed() {
        assertThrows(IllegalArgumentException.class, () ->
                OperatorReviewAcknowledgement.view(
                        plan(item(1, Level.REMIND)),
                        List.of(ack(1, NOW, NOW + HOUR),
                                ack(1, NOW, NOW + HOUR)), NOW));
        assertThrows(IllegalArgumentException.class, () ->
                OperatorReviewAcknowledgement.view(
                        plan(item(1, Level.REMIND)),
                        List.of(ack(1, NOW + HOUR, NOW + 2L * HOUR)), NOW));
    }

    @Test
    void ackAndViewInvariantsAreEnforced() {
        assertThrows(IllegalArgumentException.class, () ->
                ack(1, NOW, NOW));
        assertThrows(IllegalArgumentException.class, () -> new View(
                List.of(), List.of(), List.of(), 0, 0L, true, false));
        assertThrows(IllegalArgumentException.class, () -> new View(
                List.of(), List.of(), List.of(), 0, 0L, false, true));
        View empty = OperatorReviewAcknowledgement.view(
                plan(), List.of(), NOW);
        assertTrue(empty.active().isEmpty());
        assertFalse(empty.resolvesEntry());
    }
}
