package com.platinum.core.trade.escrow;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Authored tests for the trade-escrow journal file store. Pure Java;
 * evidence level implemented (unverified) until run on a Java 25 host.
 */
class TradeEscrowJournalStoreTest {

    private static final String HASH_A = "a".repeat(64);
    private static final String HASH_B = "b".repeat(64);
    private static final UUID TRADE = UUID.fromString("00000000-0000-4000-8000-000000000041");
    private static final UUID PLAYER_A = UUID.fromString("00000000-0000-4000-8000-000000000042");
    private static final UUID PLAYER_B = UUID.fromString("00000000-0000-4000-8000-000000000043");

    @TempDir
    Path dir;

    private Path file() {
        return dir.resolve("escrow-journal.txt");
    }

    private static void commitFlow(TradeEscrowJournalStore store) throws IOException {
        store.append(TRADE, TradeEscrowJournal.Phase.ESCROW_PERSISTED, null, 1L, 1_000L);
        store.append(TRADE, TradeEscrowJournal.Phase.CONFIRMED,
                TradeEscrowRules.Side.A, 1L, 1_100L);
        store.append(TRADE, TradeEscrowJournal.Phase.CONFIRMED,
                TradeEscrowRules.Side.B, 1L, 1_200L);
        store.append(TRADE, TradeEscrowJournal.Phase.COMMIT_INTENT, null, 1L, 1_300L);
    }

    @Test
    void appendPersistsAcrossRestartWithChainIntact() throws IOException {
        TradeEscrowJournalStore store = new TradeEscrowJournalStore(file());
        commitFlow(store);
        store.append(TRADE, TradeEscrowJournal.Phase.DELIVERED,
                TradeEscrowRules.Side.A, 1L, 1_400L);
        assertFalse(store.isComplete(TRADE));
        store.append(TRADE, TradeEscrowJournal.Phase.DELIVERED,
                TradeEscrowRules.Side.B, 1L, 1_500L);
        assertTrue(store.isComplete(TRADE));
        TradeEscrowJournalStore reopened = new TradeEscrowJournalStore(file());
        assertEquals(6, reopened.size());
        assertEquals(store.entries(), reopened.entries());
        assertEquals(1_500L, reopened.lastAtMillis());
        assertFalse(reopened.recoveredFromBackup());
    }

    @Test
    void illegalPhaseRejectedAndMemoryMatchesDisk() throws IOException {
        TradeEscrowJournalStore store = new TradeEscrowJournalStore(file());
        store.append(TRADE, TradeEscrowJournal.Phase.ESCROW_PERSISTED, null, 1L, 1_000L);
        // Commit intent without both confirmations is illegal evidence.
        assertThrows(IllegalArgumentException.class, () -> store.append(
                TRADE, TradeEscrowJournal.Phase.COMMIT_INTENT, null, 1L, 1_100L));
        assertEquals(1, store.size());
        assertEquals(1, new TradeEscrowJournalStore(file()).size());
        // The rejected attempt must not poison later legal appends.
        store.append(TRADE, TradeEscrowJournal.Phase.CONFIRMED,
                TradeEscrowRules.Side.A, 1L, 1_200L);
        assertEquals(2, new TradeEscrowJournalStore(file()).size());
    }

    @Test
    void corruptPrimaryFallsBackToBackupAndBothCorruptFailsClosed() throws IOException {
        TradeEscrowJournalStore store = new TradeEscrowJournalStore(file());
        store.append(TRADE, TradeEscrowJournal.Phase.ESCROW_PERSISTED, null, 1L, 1_000L);
        store.append(TRADE, TradeEscrowJournal.Phase.CONFIRMED,
                TradeEscrowRules.Side.A, 1L, 1_100L);
        // .bak now holds the one-entry journal.
        Files.writeString(file(), "PB-TESC-JRNL/1|tampered\n", StandardCharsets.UTF_8);
        TradeEscrowJournalStore recovered = new TradeEscrowJournalStore(file());
        assertTrue(recovered.recoveredFromBackup());
        assertEquals(1, recovered.size());
        Files.writeString(dir.resolve("escrow-journal.txt.bak"),
                "garbage\n", StandardCharsets.UTF_8);
        assertThrows(IOException.class, () -> new TradeEscrowJournalStore(file()));
    }

    @Test
    void tamperedChecksumOrReorderedLinesFailClosed() throws IOException {
        TradeEscrowJournalStore store = new TradeEscrowJournalStore(file());
        commitFlow(store);
        String content = Files.readString(file(), StandardCharsets.UTF_8);
        String[] lines = content.split("\n");
        String swapped = lines[1] + "\n" + lines[0] + "\n" + lines[2] + "\n" + lines[3] + "\n";
        Files.writeString(file(), swapped, StandardCharsets.UTF_8);
        Files.deleteIfExists(dir.resolve("escrow-journal.txt.bak"));
        assertThrows(IOException.class, () -> new TradeEscrowJournalStore(file()));
    }

    @Test
    void reconcileWithRecordStoreReportsDivergencesReadOnly() throws IOException {
        TradeEscrowJournalStore journal = new TradeEscrowJournalStore(file());
        TradeEscrowStore records = new TradeEscrowStore(dir.resolve("escrows.txt"));
        // Journalled + recorded OPEN: agree.
        journal.append(TRADE, TradeEscrowJournal.Phase.ESCROW_PERSISTED, null, 1L, 1_000L);
        records.insert(TradeEscrowRecord.open(TRADE, PLAYER_A, PLAYER_B,
                HASH_A, 3, HASH_B, 2, 1_000L));
        assertEquals(0, journal.reconcileWith(records).size());
        // Commit intent journalled, record still OPEN (crash between
        // writes): consistent lag, not a divergence.
        journal.append(TRADE, TradeEscrowJournal.Phase.CONFIRMED,
                TradeEscrowRules.Side.A, 1L, 1_100L);
        journal.append(TRADE, TradeEscrowJournal.Phase.CONFIRMED,
                TradeEscrowRules.Side.B, 1L, 1_200L);
        journal.append(TRADE, TradeEscrowJournal.Phase.COMMIT_INTENT, null, 1L, 1_300L);
        assertEquals(0, journal.reconcileWith(records).size());
        // Record with no journal + journal with no record diverge.
        UUID unjournalled = UUID.randomUUID();
        records.insert(TradeEscrowRecord.open(unjournalled, PLAYER_A, PLAYER_B,
                HASH_A, 1, HASH_B, 1, 1_400L));
        UUID unrecorded = UUID.randomUUID();
        journal.append(unrecorded, TradeEscrowJournal.Phase.ESCROW_PERSISTED, null, 1L, 1_500L);
        var divergences = journal.reconcileWith(records);
        assertEquals(2, divergences.size());
        assertTrue(divergences.stream().anyMatch(d -> d.tradeId().equals(unjournalled)
                && d.kind() == TradeEscrowJournalStore.DivergenceKind.RECORD_NOT_JOURNALLED));
        assertTrue(divergences.stream().anyMatch(d -> d.tradeId().equals(unrecorded)
                && d.kind() == TradeEscrowJournalStore.DivergenceKind.MISSING_RECORD));
    }

    @Test
    void encodeDecodeRoundTripAndStrictRejection() throws IOException {
        TradeEscrowJournalStore store = new TradeEscrowJournalStore(file());
        TradeEscrowJournal.Entry entry = store.append(TRADE,
                TradeEscrowJournal.Phase.ESCROW_PERSISTED, null, 1L, 1_000L);
        assertEquals(entry, TradeEscrowJournalStore.decode(
                TradeEscrowJournalStore.encode(entry)));
        assertThrows(IllegalArgumentException.class,
                () -> TradeEscrowJournalStore.decode("PB-TESC-JRNL/1|1|nope"));
        assertThrows(IllegalArgumentException.class,
                () -> TradeEscrowJournalStore.decode(null));
    }
}
