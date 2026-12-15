package com.platinum.core.tombstone.recovery;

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
 * Authored tests for the journal file adapter. Pure Java: no
 * Paper/Bukkit runtime needed. Evidence level: implemented
 * (unverified) until run under the Gradle test task on a Java 25
 * host with the full tree.
 */
class RecoveryJournalStoreTest {

    private static final UUID OP_A = UUID.fromString("00000000-0000-4000-8000-000000000021");
    private static final UUID OP_B = UUID.fromString("00000000-0000-4000-8000-000000000022");

    @TempDir
    Path dir;

    @Test
    void appendsPersistAndReloadVerifiesChain() throws IOException {
        Path file = dir.resolve("journal.log");
        RecoveryJournalStore store = new RecoveryJournalStore(file);
        assertEquals(0, store.size());
        assertFalse(store.recoveredFromBackup());
        store.appendDeposit(OP_A, 1_000L);
        store.appendDeposit(OP_B, 1_100L);
        store.appendTransition(OP_A, RecoveryDeliveryState.DELIVERED, 1_200L);
        assertEquals(3, Files.readAllLines(file).size());

        RecoveryJournalStore reloaded = new RecoveryJournalStore(file);
        assertEquals(store.entries(), reloaded.entries());
        assertEquals(RecoveryDeliveryState.DELIVERED, reloaded.lastState(OP_A));
        assertEquals(RecoveryDeliveryState.PENDING, reloaded.lastState(OP_B));
        // Chain continues after reload, sequence does not restart.
        RecoveryJournal.Entry next = reloaded.appendTransition(
                OP_B, RecoveryDeliveryState.REVIEW_REQUIRED, 1_300L);
        assertEquals(4L, next.sequence());
    }

    @Test
    void illegalAppendWritesNothing() throws IOException {
        Path file = dir.resolve("journal.log");
        RecoveryJournalStore store = new RecoveryJournalStore(file);
        store.appendDeposit(OP_A, 1_000L);
        String before = Files.readString(file, StandardCharsets.UTF_8);
        assertThrows(IllegalStateException.class,
                () -> store.appendDeposit(OP_A, 1_100L));
        assertThrows(IllegalStateException.class, () -> store.appendTransition(
                OP_B, RecoveryDeliveryState.DELIVERED, 1_100L));
        assertThrows(IllegalArgumentException.class, () -> store.appendTransition(
                OP_A, RecoveryDeliveryState.DELIVERED, 999L));
        assertEquals(before, Files.readString(file, StandardCharsets.UTF_8));
        assertEquals(1, store.size());
    }

    @Test
    void corruptPrimaryFallsBackToBackupBothCorruptThrows() throws IOException {
        Path file = dir.resolve("journal.log");
        RecoveryJournalStore store = new RecoveryJournalStore(file);
        store.appendDeposit(OP_A, 1_000L);
        store.appendDeposit(OP_B, 1_100L); // .bak now holds the 1-entry journal
        Files.writeString(file, "PB-JRNL/1|tampered\n", StandardCharsets.UTF_8);

        RecoveryJournalStore recovered = new RecoveryJournalStore(file);
        assertTrue(recovered.recoveredFromBackup());
        assertEquals(1, recovered.size());
        assertEquals(RecoveryDeliveryState.PENDING, recovered.lastState(OP_A));

        Files.writeString(dir.resolve("journal.log.bak"), "junk\n",
                StandardCharsets.UTF_8);
        assertThrows(IOException.class, () -> new RecoveryJournalStore(file));
    }

    @Test
    void tamperedChecksumAndReorderedLinesFailClosed() throws IOException {
        Path file = dir.resolve("journal.log");
        RecoveryJournalStore store = new RecoveryJournalStore(file);
        store.appendDeposit(OP_A, 1_000L);
        store.appendTransition(OP_A, RecoveryDeliveryState.DELIVERED, 1_100L);
        var lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        Files.delete(dir.resolve("journal.log.bak"));

        String tampered = lines.get(0).replace("1000", "1001");
        Files.writeString(file, tampered + "\n" + lines.get(1) + "\n",
                StandardCharsets.UTF_8);
        assertThrows(IOException.class, () -> new RecoveryJournalStore(file));

        Files.writeString(file, lines.get(1) + "\n" + lines.get(0) + "\n",
                StandardCharsets.UTF_8);
        assertThrows(IOException.class, () -> new RecoveryJournalStore(file));
    }

    @Test
    void reconcileWithReceiptStoreReportsEveryDivergence() throws IOException {
        RecoveryJournalStore journal = new RecoveryJournalStore(dir.resolve("journal.log"));
        RecoveryReceiptStore receipts =
                new RecoveryReceiptStore(dir.resolve("receipts.txt"));
        UUID tombstone = UUID.fromString("00000000-0000-4000-8000-000000000023");
        UUID owner = UUID.fromString("00000000-0000-4000-8000-000000000024");
        String hash = "c".repeat(64);
        // OP_A consistent, OP_B journal-only, plus a receipt-only operation.
        journal.appendDeposit(OP_A, 1_000L);
        receipts.deposit(RecoveryMailboxReceipt.pending(
                OP_A, tombstone, owner, hash, 64, 1_000L));
        journal.appendDeposit(OP_B, 1_100L);
        UUID receiptOnly = UUID.fromString("00000000-0000-4000-8000-000000000025");
        receipts.deposit(RecoveryMailboxReceipt.pending(
                receiptOnly, tombstone, owner, hash, 64, 1_100L));
        var divergences = journal.reconcileWith(receipts);
        assertEquals(2, divergences.size());
        assertEquals(RecoveryJournalStore.DivergenceKind.MISSING_RECEIPT,
                divergences.get(0).kind());
        assertEquals(OP_B, divergences.get(0).operationId());
        assertEquals(RecoveryJournalStore.DivergenceKind.RECEIPT_NOT_JOURNALLED,
                divergences.get(1).kind());
        assertEquals(receiptOnly, divergences.get(1).operationId());
        // State divergence: receipt moves, journal does not.
        receipts.transition(OP_A, owner, RecoveryDeliveryState.DELIVERED, 1_200L);
        divergences = journal.reconcileWith(receipts);
        assertEquals(3, divergences.size());
        assertTrue(divergences.stream().anyMatch(d ->
                d.kind() == RecoveryJournalStore.DivergenceKind.STATE_DIVERGED
                        && d.operationId().equals(OP_A)
                        && d.journalState() == RecoveryDeliveryState.PENDING
                        && d.receiptState() == RecoveryDeliveryState.DELIVERED));
        // Reconciliation is read-only: neither store changed.
        assertEquals(2, journal.size());
        assertEquals(2, receipts.size());
    }

    @Test
    void encodeDecodeRoundTripsAndRejectsNonCanonical() {
        RecoveryJournal journal = new RecoveryJournal();
        RecoveryJournal.Entry deposit = journal.appendDeposit(OP_A, 5L);
        assertEquals(deposit, RecoveryJournalStore.decode(
                RecoveryJournalStore.encode(deposit)));
        assertThrows(IllegalArgumentException.class,
                () -> RecoveryJournalStore.decode("PB-JRNL/1|1|DEPOSIT"));
        assertThrows(IllegalArgumentException.class,
                () -> RecoveryJournalStore.decode(
                        RecoveryJournalStore.encode(deposit).replace("PB-JRNL/1", "pb-jrnl/1")));
        assertThrows(IllegalArgumentException.class,
                () -> RecoveryJournalStore.decode(null));
    }
}
