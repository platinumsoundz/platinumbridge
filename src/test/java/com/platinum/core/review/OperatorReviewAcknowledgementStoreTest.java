package com.platinum.core.review;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.platinum.core.review.OperatorReviewAcknowledgement.Ack;
import com.platinum.core.review.OperatorReviewEscalation.Item;
import com.platinum.core.review.OperatorReviewEscalation.Level;
import com.platinum.core.review.OperatorReviewEscalation.Plan;
import com.platinum.core.review.OperatorReviewQueue.Severity;
import com.platinum.core.review.OperatorReviewQueue.Source;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Authored tests for the operator acknowledgement file store.
 * Pure Java; evidence level implemented (unverified) until run on a
 * Java 25 host (no JDK locally).
 */
class OperatorReviewAcknowledgementStoreTest {

    private static final long HOUR = 60L * 60L * 1000L;
    private static final long NOW = 10L * HOUR;

    @TempDir
    Path dir;

    private static UUID id(int n) {
        return UUID.fromString(
                String.format("00000000-0000-4000-8000-%012d", n));
    }

    private static Item item(int n, Level level) {
        return new Item(level, Source.TRADE_ESCROW, id(n),
                Severity.AMBIGUOUS, "reason", HOUR, 0L,
                "HUMAN_REVIEW_ONLY");
    }

    private static Plan plan(Item... items) {
        return new Plan(List.of(items), 0, 0, 0, 0, false, false);
    }

    private static Ack ack(int n, int operator, long ackedAt,
                           long expiresAt) {
        return new Ack(Source.TRADE_ESCROW, id(n), id(operator),
                ackedAt, expiresAt);
    }

    private Path file() {
        return dir.resolve("acks.txt");
    }

    @Test
    void ackPersistsAcrossRestartAndExpiresOnSchedule() throws IOException {
        OperatorReviewAcknowledgementStore store =
                new OperatorReviewAcknowledgementStore(file(), NOW);
        assertEquals(0, store.size());
        assertFalse(store.recoveredFromBackup());
        store.acknowledge(plan(item(1, Level.ESCALATE_NOW)),
                ack(1, 900, NOW, NOW + HOUR), NOW);
        assertEquals(1, store.size());
        String text = Files.readString(file(), StandardCharsets.UTF_8);
        assertTrue(text.startsWith("PB-ORACK/1|TRADE_ESCROW|"));

        OperatorReviewAcknowledgementStore reopened =
                new OperatorReviewAcknowledgementStore(file(), NOW + 1L);
        assertEquals(store.acks(), reopened.acks());
        // At expiry the ack is gone and the item resurfaces.
        OperatorReviewAcknowledgementStore expired =
                new OperatorReviewAcknowledgementStore(file(), NOW + HOUR);
        assertEquals(0, expired.size());
    }

    @Test
    void acknowledgeValidatesAgainstPlanAndRefusesDuplicates()
            throws IOException {
        OperatorReviewAcknowledgementStore store =
                new OperatorReviewAcknowledgementStore(file(), NOW);
        Plan plan = plan(item(1, Level.ESCALATE_NOW),
                item(2, Level.REMIND));
        // Item not in the plan: stale acks are never stored.
        assertThrows(IllegalArgumentException.class, () ->
                store.acknowledge(plan, ack(7, 900, NOW, NOW + HOUR), NOW));
        // Over the escalate-now cap, already expired, future-dated.
        assertThrows(IllegalArgumentException.class, () ->
                store.acknowledge(plan,
                        ack(1, 900, NOW, NOW + 2L * HOUR), NOW));
        assertThrows(IllegalArgumentException.class, () ->
                store.acknowledge(plan, ack(1, 900, NOW - HOUR, NOW), NOW));
        assertThrows(IllegalArgumentException.class, () ->
                store.acknowledge(plan,
                        ack(1, 900, NOW + HOUR, NOW + 2L * HOUR), NOW));
        assertEquals(0, store.size());
        assertFalse(Files.exists(file()));

        store.acknowledge(plan, ack(1, 900, NOW, NOW + HOUR), NOW);
        // A second live ack, even from another operator, fails closed.
        assertThrows(IllegalArgumentException.class, () ->
                store.acknowledge(plan, ack(1, 901, NOW, NOW + HOUR), NOW));
        assertEquals(1, store.size());
    }

    @Test
    void onlyAckingOperatorReleasesEarlyAndReleasePersists()
            throws IOException {
        OperatorReviewAcknowledgementStore store =
                new OperatorReviewAcknowledgementStore(file(), NOW);
        store.acknowledge(plan(item(1, Level.REMIND)),
                ack(1, 900, NOW, NOW + HOUR), NOW);
        assertThrows(IllegalArgumentException.class, () ->
                store.release(Source.TRADE_ESCROW, id(1), id(901), NOW));
        assertEquals(1, store.size());
        assertTrue(store.release(Source.TRADE_ESCROW, id(1), id(900), NOW));
        assertEquals(0, store.size());
        // Releasing again is an idempotent no-op.
        assertFalse(store.release(Source.TRADE_ESCROW, id(1), id(900), NOW));
        assertEquals(0, new OperatorReviewAcknowledgementStore(
                file(), NOW).size());
    }

    @Test
    void pruneExpiredIsDurableAndNoOpWritesNothing() throws IOException {
        OperatorReviewAcknowledgementStore store =
                new OperatorReviewAcknowledgementStore(file(), NOW);
        Plan plan = plan(item(1, Level.REMIND), item(2, Level.REMIND));
        store.acknowledge(plan, ack(1, 900, NOW, NOW + HOUR), NOW);
        store.acknowledge(plan, ack(2, 900, NOW, NOW + 2L * HOUR), NOW);
        assertEquals(0, store.pruneExpired(NOW));
        assertEquals(1, store.pruneExpired(NOW + HOUR));
        assertEquals(1, store.size());
        assertEquals(id(2), store.acks().get(0).id());
        assertEquals(1, new OperatorReviewAcknowledgementStore(
                file(), NOW + HOUR).size());
    }

    @Test
    void corruptPrimaryRecoversBackupAndBothCorruptFailsClosed()
            throws IOException {
        OperatorReviewAcknowledgementStore store =
                new OperatorReviewAcknowledgementStore(file(), NOW);
        Plan plan = plan(item(1, Level.REMIND), item(2, Level.REMIND));
        store.acknowledge(plan, ack(1, 900, NOW, NOW + HOUR), NOW);
        store.acknowledge(plan, ack(2, 900, NOW, NOW + HOUR), NOW);
        // .bak now holds the one-ack state.
        Files.writeString(file(), "garbage\n", StandardCharsets.UTF_8);
        OperatorReviewAcknowledgementStore recovered =
                new OperatorReviewAcknowledgementStore(file(), NOW);
        assertTrue(recovered.recoveredFromBackup());
        assertEquals(1, recovered.size());
        assertEquals(id(1), recovered.acks().get(0).id());

        Files.writeString(dir.resolve("acks.txt.bak"), "garbage\n",
                StandardCharsets.UTF_8);
        assertThrows(IOException.class, () ->
                new OperatorReviewAcknowledgementStore(file(), NOW));
    }

    @Test
    void missingPrimaryRecoversBackup() throws IOException {
        OperatorReviewAcknowledgementStore store =
                new OperatorReviewAcknowledgementStore(file(), NOW);
        Plan plan = plan(item(1, Level.REMIND), item(2, Level.REMIND));
        store.acknowledge(plan, ack(1, 900, NOW, NOW + HOUR), NOW);
        store.acknowledge(plan, ack(2, 900, NOW, NOW + HOUR), NOW);
        Files.delete(file());
        OperatorReviewAcknowledgementStore recovered =
                new OperatorReviewAcknowledgementStore(file(), NOW);
        assertTrue(recovered.recoveredFromBackup());
        assertEquals(1, recovered.size());
    }

    @Test
    void forgedRecordsFailClosedOnLoad() throws IOException {
        String base = "PB-ORACK/1|TRADE_ESCROW|" + id(1) + "|" + id(900)
                + "|" + NOW + "|";
        // Lifetime beyond the absolute 24h cap.
        Files.writeString(file(), base + (NOW + 25L * HOUR) + "\n",
                StandardCharsets.UTF_8);
        assertThrows(IOException.class, () ->
                new OperatorReviewAcknowledgementStore(file(), NOW));
        // Duplicate entry.
        String line = base + (NOW + HOUR) + "\n";
        Files.writeString(file(), line + line, StandardCharsets.UTF_8);
        assertThrows(IOException.class, () ->
                new OperatorReviewAcknowledgementStore(file(), NOW));
        // Non-canonical number spelling.
        Files.writeString(file(),
                base + "0" + (NOW + HOUR) + "\n", StandardCharsets.UTF_8);
        assertThrows(IOException.class, () ->
                new OperatorReviewAcknowledgementStore(file(), NOW));
        // Future-dated beyond clock skew.
        Files.writeString(file(),
                "PB-ORACK/1|TRADE_ESCROW|" + id(1) + "|" + id(900) + "|"
                        + (NOW + HOUR) + "|" + (NOW + 2L * HOUR) + "\n",
                StandardCharsets.UTF_8);
        assertThrows(IOException.class, () ->
                new OperatorReviewAcknowledgementStore(file(), NOW));
    }
}
