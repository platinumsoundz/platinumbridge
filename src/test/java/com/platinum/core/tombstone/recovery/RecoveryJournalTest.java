package com.platinum.core.tombstone.recovery;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * Authored tests for the checksum-chained recovery journal. Pure Java: no
 * Paper/Bukkit runtime needed. Evidence level: implemented (unverified)
 * until run under the Gradle test task on a Java 25 host.
 */
class RecoveryJournalTest {

    private static final UUID OP_A = UUID.fromString("00000000-0000-4000-8000-000000000011");
    private static final UUID OP_B = UUID.fromString("00000000-0000-4000-8000-000000000012");

    private static RecoveryJournal happyJournal() {
        RecoveryJournal journal = new RecoveryJournal();
        journal.appendDeposit(OP_A, 1_000L);
        journal.appendDeposit(OP_B, 1_100L);
        journal.appendTransition(OP_A, RecoveryDeliveryState.DELIVERED, 1_200L);
        journal.appendTransition(OP_A, RecoveryDeliveryState.ACKNOWLEDGED, 1_300L);
        journal.appendTransition(OP_B, RecoveryDeliveryState.REVIEW_REQUIRED, 1_400L);
        return journal;
    }

    @Test
    void appendsChainAndReplayDerivesLastStates() {
        RecoveryJournal journal = happyJournal();
        List<RecoveryJournal.Entry> entries = journal.entries();
        assertEquals(5, entries.size());
        assertEquals(RecoveryJournal.GENESIS_CHECKSUM, entries.get(0).previousChecksum());
        for (int i = 1; i < entries.size(); i++) {
            assertEquals(entries.get(i - 1).checksum(), entries.get(i).previousChecksum());
            assertEquals(i + 1L, entries.get(i).sequence());
        }
        Map<UUID, RecoveryDeliveryState> states = RecoveryJournal.replay(entries);
        assertEquals(RecoveryDeliveryState.ACKNOWLEDGED, states.get(OP_A));
        assertEquals(RecoveryDeliveryState.REVIEW_REQUIRED, states.get(OP_B));
        assertEquals(RecoveryDeliveryState.ACKNOWLEDGED, journal.lastState(OP_A));
        assertNull(journal.lastState(UUID.randomUUID()));
        assertNull(journal.lastState(null));
    }

    @Test
    void restoreContinuesTheChain() {
        RecoveryJournal restored = RecoveryJournal.restore(happyJournal().entries());
        assertEquals(RecoveryDeliveryState.ACKNOWLEDGED, restored.lastState(OP_A));
        // Terminal states stay terminal after a restore.
        assertThrows(IllegalStateException.class, () -> restored.appendTransition(
                OP_A, RecoveryDeliveryState.PENDING, 2_000L));
        UUID opC = UUID.fromString("00000000-0000-4000-8000-000000000013");
        RecoveryJournal.Entry next = restored.appendDeposit(opC, 2_000L);
        assertEquals(6L, next.sequence());
        assertEquals(RecoveryDeliveryState.PENDING,
                RecoveryJournal.replay(restored.entries()).get(opC));
    }

    @Test
    void illegalAppendsAreRejectedWithoutMutatingTheJournal() {
        RecoveryJournal journal = new RecoveryJournal();
        journal.appendDeposit(OP_A, 1_000L);
        // Duplicate deposit, unknown operation, skipped DELIVERED, backwards clock.
        assertThrows(IllegalStateException.class, () -> journal.appendDeposit(OP_A, 1_100L));
        assertThrows(IllegalStateException.class, () -> journal.appendTransition(
                OP_B, RecoveryDeliveryState.DELIVERED, 1_100L));
        assertThrows(IllegalStateException.class, () -> journal.appendTransition(
                OP_A, RecoveryDeliveryState.ACKNOWLEDGED, 1_100L));
        assertThrows(IllegalArgumentException.class, () -> journal.appendTransition(
                OP_A, RecoveryDeliveryState.DELIVERED, 999L));
        assertEquals(1, journal.entries().size());
        assertEquals(RecoveryDeliveryState.PENDING, journal.lastState(OP_A));
    }

    @Test
    void replayFailsClosedOnTamperGapAndReorder() {
        List<RecoveryJournal.Entry> entries = happyJournal().entries();

        // Tampered timestamp: checksum no longer matches.
        List<RecoveryJournal.Entry> tampered = new ArrayList<>(entries);
        RecoveryJournal.Entry victim = tampered.get(2);
        tampered.set(2, new RecoveryJournal.Entry(victim.sequence(), victim.kind(),
                victim.operationId(), victim.fromState(), victim.toState(),
                victim.atMillis() + 1L, victim.previousChecksum(), victim.checksum()));
        assertThrows(IllegalArgumentException.class, () -> RecoveryJournal.replay(tampered));

        // Dropped entry: sequence gap (and broken chain).
        List<RecoveryJournal.Entry> gapped = new ArrayList<>(entries);
        gapped.remove(1);
        assertThrows(IllegalArgumentException.class, () -> RecoveryJournal.replay(gapped));

        // Reordered entries.
        List<RecoveryJournal.Entry> reordered = new ArrayList<>(entries);
        reordered.set(1, entries.get(2));
        reordered.set(2, entries.get(1));
        assertThrows(IllegalArgumentException.class, () -> RecoveryJournal.replay(reordered));

        // Null / null-entry input never replays as empty-and-safe.
        assertThrows(IllegalArgumentException.class, () -> RecoveryJournal.replay(null));
        List<RecoveryJournal.Entry> withNull = new ArrayList<>(entries);
        withNull.add(null);
        assertThrows(IllegalArgumentException.class, () -> RecoveryJournal.replay(withNull));
        assertTrue(RecoveryJournal.replay(List.of()).isEmpty());
    }

    @Test
    void replayRejectsForgedIllegalTransitionEvenWithValidChecksums() {
        // An attacker who can recompute checksums still cannot journal a
        // transition the rules forbid (PENDING -> ACKNOWLEDGED skips delivery).
        RecoveryJournal journal = new RecoveryJournal();
        RecoveryJournal.Entry deposit = journal.appendDeposit(OP_A, 1_000L);
        String forgedChecksum = RecoveryJournal.checksum(2L,
                RecoveryJournal.Kind.TRANSITION, OP_A,
                RecoveryDeliveryState.PENDING, RecoveryDeliveryState.ACKNOWLEDGED,
                1_100L, deposit.checksum());
        RecoveryJournal.Entry forged = new RecoveryJournal.Entry(2L,
                RecoveryJournal.Kind.TRANSITION, OP_A,
                RecoveryDeliveryState.PENDING, RecoveryDeliveryState.ACKNOWLEDGED,
                1_100L, deposit.checksum(), forgedChecksum);
        assertThrows(IllegalArgumentException.class,
                () -> RecoveryJournal.replay(List.of(deposit, forged)));
    }
}
