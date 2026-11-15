package com.platinum.core.economy;

import org.junit.jupiter.api.Test;
import com.platinum.core.transaction.TransactionId;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class EconomyJournalTest {

    @TempDir
    Path temporaryDirectory;

    private EconomyJournal.Entry deposit(String id, BigDecimal before, BigDecimal amount) {
        return new EconomyJournal.Entry(id, UUID.fromString("00000000-0000-0000-0000-000000000001"),
                amount, true, before, before.add(amount));
    }


    @Test
    void refusesSymlinkedJournalOnLoadAndBeforeAppend() throws Exception {
        Path file = temporaryDirectory.resolve("transactions.log");
        Path outside = temporaryDirectory.resolve("outside.log");
        Files.writeString(outside, "");
        try {
            Files.createSymbolicLink(file, outside);
        } catch (UnsupportedOperationException | SecurityException | IOException unsupported) {
            Assumptions.assumeTrue(false, "Symbolic links are not supported in this test environment.");
            return;
        }
        assertThrows(IOException.class, () -> new EconomyJournal(file));

        Files.delete(file);
        EconomyJournal journal = new EconomyJournal(file);
        Files.createSymbolicLink(file, outside);
        assertThrows(IOException.class, () ->
                journal.append(deposit("blocked", BigDecimal.ZERO, new BigDecimal("1.00"))));
        assertTrue(Files.readString(outside).isEmpty());
    }

    @Test
    void rejectsJournalInsideSymlinkedParentDirectory() throws Exception {
        Path real = temporaryDirectory.resolve("real");
        Files.createDirectory(real);
        Path linked = temporaryDirectory.resolve("linked");
        try {
            Files.createSymbolicLink(linked, real.getFileName());
        } catch (UnsupportedOperationException | SecurityException | IOException unsupported) {
            Assumptions.assumeTrue(false, "Symbolic links are not supported in this test environment.");
            return;
        }
        assertThrows(IOException.class, () -> new EconomyJournal(linked.resolve("transactions.log")));
        assertFalse(Files.exists(real.resolve("transactions.log")));
    }

    @Test
    void appendsAndReloadsDurableEntriesInOrder() throws Exception {
        Path file = temporaryDirectory.resolve("transactions.log");
        EconomyJournal journal = new EconomyJournal(file);
        assertTrue(journal.append(deposit("purchase:one", new BigDecimal("0.00"), new BigDecimal("5.25"))));
        assertTrue(journal.append(deposit("sale:two", new BigDecimal("5.25"), new BigDecimal("2.00"))));

        EconomyJournal reopened = new EconomyJournal(file);
        assertEquals(List.of("purchase:one", "sale:two"),
                reopened.entries().stream().map(EconomyJournal.Entry::transactionId).toList());
    }

    @Test
    void typedTransactionIdMustMatchJournalEntryAndRemainsIdempotent() throws Exception {
        Path file = temporaryDirectory.resolve("typed-transactions.log");
        TransactionId id = TransactionId.deterministic("market", "listing:one:sold");
        EconomyJournal journal = new EconomyJournal(file);
        EconomyJournal.Entry entry = new EconomyJournal.Entry(id,
                UUID.fromString("00000000-0000-0000-0000-000000000001"),
                new BigDecimal("3.00"), true, BigDecimal.ZERO, new BigDecimal("3.00"));
        assertTrue(journal.append(id, entry));
        assertTrue(journal.containsTransaction(id));
        assertFalse(journal.append(id, entry));
        assertThrows(IllegalArgumentException.class, () -> journal.append(
                TransactionId.random("market"), entry));
    }

    @Test
    void exactDuplicateIsIdempotentButConflictingReuseIsRejected() throws Exception {
        Path file = temporaryDirectory.resolve("transactions.log");
        EconomyJournal journal = new EconomyJournal(file);
        EconomyJournal.Entry first = deposit("same-id", BigDecimal.ZERO, new BigDecimal("3.00"));
        assertTrue(journal.append(first));
        assertFalse(journal.append(first));
        assertThrows(IllegalArgumentException.class, () ->
                journal.append(deposit("same-id", BigDecimal.ZERO, new BigDecimal("4.00"))));
        assertEquals(1, journal.entries().size());
    }

    @Test
    void incompleteFinalLineIsDiscardedWithoutLosingEarlierRecords() throws Exception {
        Path file = temporaryDirectory.resolve("transactions.log");
        EconomyJournal journal = new EconomyJournal(file);
        journal.append(deposit("valid", BigDecimal.ZERO, new BigDecimal("1.00")));
        Files.writeString(file, "1|interrupted", StandardCharsets.UTF_8,
                java.nio.file.StandardOpenOption.APPEND);

        EconomyJournal recovered = new EconomyJournal(file);
        assertEquals(1, recovered.entries().size());
        assertEquals("valid", recovered.entries().getFirst().transactionId());
        assertTrue(Files.size(file) > 0);
    }

    @Test
    void completeRecordChecksumCorruptionFailsClosed() throws Exception {
        Path file = temporaryDirectory.resolve("transactions.log");
        new EconomyJournal(file).append(deposit("valid", BigDecimal.ZERO, new BigDecimal("1.00")));
        String contents = Files.readString(file, StandardCharsets.UTF_8);
        char last = contents.charAt(contents.length() - 2);
        char replacement = last == '0' ? '1' : '0';
        Files.writeString(file, contents.substring(0, contents.length() - 2)
                + replacement + contents.substring(contents.length() - 1), StandardCharsets.UTF_8);

        assertThrows(IOException.class, () -> new EconomyJournal(file));
    }

    @Test
    void inconsistentBalanceTransitionIsRejected() throws Exception {
        Path file = temporaryDirectory.resolve("transactions.log");
        EconomyJournal journal = new EconomyJournal(file);
        EconomyJournal.Entry invalid = new EconomyJournal.Entry("bad",
                UUID.fromString("00000000-0000-0000-0000-000000000001"),
                new BigDecimal("2.00"), true, BigDecimal.ZERO, new BigDecimal("9.00"));
        assertThrows(IllegalArgumentException.class, () -> journal.append(invalid));
        assertTrue(journal.entries().isEmpty());
    }

    @Test
    void withdrawalCannotCreateNegativeBalance() throws Exception {
        Path file = temporaryDirectory.resolve("transactions.log");
        EconomyJournal journal = new EconomyJournal(file);
        EconomyJournal.Entry invalid = new EconomyJournal.Entry("bad-withdraw",
                UUID.fromString("00000000-0000-0000-0000-000000000001"),
                new BigDecimal("2.00"), false, BigDecimal.ONE, BigDecimal.ZERO);
        assertThrows(IllegalArgumentException.class, () -> journal.append(invalid));
    }

    @Test
    void atomicThreeAccountTransferSurvivesJournalRestart() throws Exception {
        Path file = temporaryDirectory.resolve("transactions.log");
        UUID sender = UUID.fromString("00000000-0000-0000-0000-000000000001");
        UUID recipient = UUID.fromString("00000000-0000-0000-0000-000000000002");
        UUID treasury = UUID.fromString("00000000-0000-0000-0000-000000000003");
        var entry = EconomyJournal.Entry.transfer("market:settle:one", new BigDecimal("30.00"), List.of(
                new EconomyJournal.AccountChange(sender, new BigDecimal("100.00"), new BigDecimal("70.00")),
                new EconomyJournal.AccountChange(recipient, new BigDecimal("20.00"), new BigDecimal("47.00")),
                new EconomyJournal.AccountChange(treasury, new BigDecimal("0.00"), new BigDecimal("3.00"))));
        EconomyJournal journal = new EconomyJournal(file);
        assertTrue(journal.append(entry));
        EconomyJournal reopened = new EconomyJournal(file);
        assertEquals(entry, reopened.entries().getFirst());
        assertEquals(3, reopened.entries().getFirst().changes().size());
        assertFalse(reopened.append(entry));
    }

    @Test
    void atomicTransferCanBurnFeeWithoutCreatingSpendableCurrency() throws Exception {
        Path file = temporaryDirectory.resolve("transactions.log");
        UUID sender = UUID.fromString("00000000-0000-0000-0000-000000000001");
        UUID recipient = UUID.fromString("00000000-0000-0000-0000-000000000002");
        var entry = EconomyJournal.Entry.transfer("market:burn-fee", new BigDecimal("10.00"), List.of(
                new EconomyJournal.AccountChange(sender, new BigDecimal("20.00"), new BigDecimal("10.00")),
                new EconomyJournal.AccountChange(recipient, new BigDecimal("0.00"), new BigDecimal("9.50"))));
        EconomyJournal journal = new EconomyJournal(file);
        assertTrue(journal.append(entry));
        assertEquals(entry, new EconomyJournal(file).entries().getFirst());
        BigDecimal burned = entry.amount().subtract(
                entry.changes().get(1).balanceAfter().subtract(entry.changes().get(1).balanceBefore()));
        assertEquals(new BigDecimal("0.50"), burned);
    }

    @Test
    void atomicTransferMustConserveEveryCent() throws Exception {
        Path file = temporaryDirectory.resolve("transactions.log");
        EconomyJournal journal = new EconomyJournal(file);
        UUID sender = UUID.fromString("00000000-0000-0000-0000-000000000001");
        UUID recipient = UUID.fromString("00000000-0000-0000-0000-000000000002");
        UUID treasury = UUID.fromString("00000000-0000-0000-0000-000000000003");
        var invalid = EconomyJournal.Entry.transfer("bad-transfer", new BigDecimal("30.00"), List.of(
                new EconomyJournal.AccountChange(sender, new BigDecimal("100.00"), new BigDecimal("70.00")),
                new EconomyJournal.AccountChange(recipient, new BigDecimal("20.00"), new BigDecimal("48.00")),
                new EconomyJournal.AccountChange(treasury, new BigDecimal("0.00"), new BigDecimal("1.00"))));
        assertThrows(IllegalArgumentException.class, () -> journal.append(invalid));
        assertTrue(journal.entries().isEmpty());
    }

    @Test
    void identicalPersistedTransactionReplayIsIdempotent() throws Exception {
        Path file = temporaryDirectory.resolve("duplicate-identical.log");
        EconomyJournal.Entry entry = deposit("replayed", BigDecimal.ZERO, new BigDecimal("2.00"));
        EconomyJournal writer = new EconomyJournal(file);
        assertTrue(writer.append(entry));
        String durableLine = Files.readString(file, StandardCharsets.UTF_8);
        Files.writeString(file, durableLine, StandardCharsets.UTF_8,
                java.nio.file.StandardOpenOption.APPEND);

        EconomyJournal recovered = new EconomyJournal(file);
        assertEquals(1, recovered.entries().size());
        assertEquals(entry, recovered.entries().getFirst());
        assertFalse(recovered.append(entry));
    }

    @Test
    void conflictingPersistedTransactionReplayFailsClosed() throws Exception {
        Path firstFile = temporaryDirectory.resolve("conflict-first.log");
        Path secondFile = temporaryDirectory.resolve("conflict-second.log");
        EconomyJournal.Entry first = deposit("reused-id", BigDecimal.ZERO, new BigDecimal("2.00"));
        EconomyJournal.Entry conflict = deposit("reused-id", BigDecimal.ZERO, new BigDecimal("3.00"));
        new EconomyJournal(firstFile).append(first);
        new EconomyJournal(secondFile).append(conflict);
        Path combined = temporaryDirectory.resolve("conflict-combined.log");
        Files.writeString(combined,
                Files.readString(firstFile, StandardCharsets.UTF_8)
                        + Files.readString(secondFile, StandardCharsets.UTF_8),
                StandardCharsets.UTF_8);

        assertThrows(IOException.class, () -> new EconomyJournal(combined));
    }


    @Test
    void completeCorruptionPreventsTornTailRepairAndPreservesOriginalBytes() throws Exception {
        Path file = temporaryDirectory.resolve("corrupt-with-torn-tail.log");
        new EconomyJournal(file).append(deposit("valid", BigDecimal.ZERO, new BigDecimal("1.00")));
        String valid = Files.readString(file, StandardCharsets.UTF_8);
        char checksum = valid.charAt(valid.length() - 2);
        char replacement = checksum == '0' ? '1' : '0';
        String damagedCompleteLine = valid.substring(0, valid.length() - 2)
                + replacement + valid.substring(valid.length() - 1);
        String original = damagedCompleteLine + "unfinished-tail";
        Files.writeString(file, original, StandardCharsets.UTF_8);

        assertThrows(IOException.class, () -> new EconomyJournal(file));
        assertEquals(original, Files.readString(file, StandardCharsets.UTF_8));
    }


    @Test
    void rejectsOversizedTransactionIdentityBeforeWritingAnyJournalBytes() throws Exception {
        Path file = temporaryDirectory.resolve("oversized-identity.log");
        EconomyJournal journal = new EconomyJournal(file);
        String oversizedId = "x".repeat(129);
        EconomyJournal.Entry invalid = deposit(oversizedId, BigDecimal.ZERO, new BigDecimal("1.00"));

        assertThrows(IllegalArgumentException.class, () -> journal.append(invalid));
        assertTrue(journal.entries().isEmpty());
        assertFalse(Files.exists(file));
    }


    @Test
    void malformedUtf8TransactionIdentityFailsClosed() throws Exception {
        Path file = temporaryDirectory.resolve("malformed-utf8.log");
        String encodedId = java.util.Base64.getUrlEncoder().withoutPadding()
                .encodeToString(new byte[] { (byte) 0xC3, 0x28 });
        String payload = "1|" + encodedId
                + "|00000000-0000-0000-0000-000000000001|1.00|D|0.00|1.00";
        String checksum = java.util.HexFormat.of().formatHex(
                java.security.MessageDigest.getInstance("SHA-256")
                        .digest(payload.getBytes(StandardCharsets.UTF_8)));
        String journalBytes = payload + "|" + checksum + "\n";
        Files.writeString(file, journalBytes, StandardCharsets.UTF_8);

        assertThrows(IOException.class, () -> new EconomyJournal(file));
        assertEquals(journalBytes, Files.readString(file, StandardCharsets.UTF_8));
    }


    @Test
    void rejectsNonContiguousAppendBeforeWritingJournalBytes() throws Exception {
        Path file = temporaryDirectory.resolve("non-contiguous-append.log");
        EconomyJournal journal = new EconomyJournal(file);
        assertTrue(journal.append(deposit("first", BigDecimal.ZERO, new BigDecimal("1.00"))));
        String original = Files.readString(file, StandardCharsets.UTF_8);

        assertThrows(IllegalArgumentException.class,
                () -> journal.append(deposit("second", BigDecimal.ZERO, new BigDecimal("1.00"))));

        assertEquals(original, Files.readString(file, StandardCharsets.UTF_8));
        assertEquals(1, journal.entries().size());
    }

    @Test
    void rejectsPersistedNonContiguousAccountHistoryOnRecovery() throws Exception {
        Path firstFile = temporaryDirectory.resolve("chain-first.log");
        Path secondFile = temporaryDirectory.resolve("chain-second.log");
        new EconomyJournal(firstFile).append(deposit("first", BigDecimal.ZERO, new BigDecimal("1.00")));
        new EconomyJournal(secondFile).append(deposit("second", BigDecimal.ZERO, new BigDecimal("1.00")));
        Path combined = temporaryDirectory.resolve("chain-combined.log");
        String contents = Files.readString(firstFile, StandardCharsets.UTF_8)
                + Files.readString(secondFile, StandardCharsets.UTF_8);
        Files.writeString(combined, contents, StandardCharsets.UTF_8);

        assertThrows(IOException.class, () -> new EconomyJournal(combined));
        assertEquals(contents, Files.readString(combined, StandardCharsets.UTF_8));
    }


    @Test
    void rejectsSymlinkedJournalParentWithoutCreatingExternalFiles() throws Exception {
        Path realDirectory = temporaryDirectory.resolve("real-journal-data");
        Files.createDirectory(realDirectory);
        Path linkedDirectory = temporaryDirectory.resolve("linked-journal-data");
        try {
            Files.createSymbolicLink(linkedDirectory, realDirectory.getFileName());
        } catch (UnsupportedOperationException | SecurityException | IOException unsupported) {
            org.junit.jupiter.api.Assumptions.assumeTrue(false,
                    "Symbolic links are not supported in this test environment.");
            return;
        }

        assertThrows(IOException.class,
                () -> new EconomyJournal(linkedDirectory.resolve("economy.log")));
        assertFalse(Files.exists(realDirectory.resolve("economy.log")));
    }

    @Test
    void rejectsSymlinkedJournalFileWithoutTouchingItsTarget() throws Exception {
        Path outside = temporaryDirectory.resolve("outside-journal.log");
        Path journal = temporaryDirectory.resolve("economy.log");
        Files.writeString(outside, "external journal target");
        try {
            Files.createSymbolicLink(journal, outside.getFileName());
        } catch (UnsupportedOperationException | SecurityException | IOException unsupported) {
            org.junit.jupiter.api.Assumptions.assumeTrue(false,
                    "Symbolic links are not supported in this test environment.");
            return;
        }

        assertThrows(IOException.class, () -> new EconomyJournal(journal));
        assertEquals("external journal target", Files.readString(outside));
    }


    @Test
    void compactionRemovesDuplicateLinesAndPreservesEveryUniqueTransaction() throws Exception {
        Path file = temporaryDirectory.resolve("compact-duplicates.log");
        EconomyJournal writer = new EconomyJournal(file);
        writer.append(deposit("compact-first", BigDecimal.ZERO, new BigDecimal("2.00")));
        writer.append(deposit("compact-second", new BigDecimal("2.00"), new BigDecimal("3.00")));
        String original = Files.readString(file, StandardCharsets.UTF_8);
        Files.writeString(file, original, StandardCharsets.UTF_8,
                java.nio.file.StandardOpenOption.APPEND);

        EconomyJournal journal = new EconomyJournal(file);
        long bytesBefore = Files.size(file);
        EconomyJournal.CompactionResult result = journal.compact();

        assertEquals(2, result.transactionCount());
        assertEquals(bytesBefore, result.bytesBefore());
        assertTrue(result.bytesAfter() < result.bytesBefore());
        assertTrue(result.bytesSaved() > 0L);
        EconomyJournal reopened = new EconomyJournal(file);
        assertEquals(List.of("compact-first", "compact-second"),
                reopened.entries().stream().map(EconomyJournal.Entry::transactionId).toList());
    }

    @Test
    void compactionRefusesSymlinkedTemporaryFileWithoutChangingExternalTarget() throws Exception {
        Path file = temporaryDirectory.resolve("compact-symlink.log");
        Path outside = temporaryDirectory.resolve("outside.tmp");
        Path temporary = temporaryDirectory.resolve("compact-symlink.log.compact.tmp");
        EconomyJournal journal = new EconomyJournal(file);
        journal.append(deposit("safe", BigDecimal.ZERO, new BigDecimal("1.00")));
        String originalJournal = Files.readString(file, StandardCharsets.UTF_8);
        String originalOutside = "external compaction target";
        Files.writeString(outside, originalOutside);
        try {
            Files.createSymbolicLink(temporary, outside.getFileName());
        } catch (UnsupportedOperationException | SecurityException | IOException unsupported) {
            Assumptions.assumeTrue(false, "Symbolic links are not supported in this test environment.");
            return;
        }

        assertThrows(IOException.class, journal::compact);
        assertEquals(originalJournal, Files.readString(file, StandardCharsets.UTF_8));
        assertEquals(originalOutside, Files.readString(outside));
    }


    @Test
    void compactionRefusesToDropTransactionsAppendedByAnotherJournalInstance() throws Exception {
        Path file = temporaryDirectory.resolve("compact-concurrent-writer.log");
        EconomyJournal original = new EconomyJournal(file);
        original.append(deposit("first", BigDecimal.ZERO, new BigDecimal("2.00")));
        EconomyJournal externalWriter = new EconomyJournal(file);
        externalWriter.append(deposit("second", new BigDecimal("2.00"), new BigDecimal("3.00")));
        String bytesBefore = Files.readString(file, StandardCharsets.UTF_8);

        assertThrows(IOException.class, original::compact);
        assertEquals(bytesBefore, Files.readString(file, StandardCharsets.UTF_8));
        assertEquals(2, new EconomyJournal(file).entries().size());
    }


    @Test
    void compactionRefusesToTreatMissingPopulatedJournalAsEmpty() throws Exception {
        Path file = temporaryDirectory.resolve("compact-missing.log");
        EconomyJournal journal = new EconomyJournal(file);
        journal.append(deposit("retained", BigDecimal.ZERO, new BigDecimal("1.00")));
        Files.delete(file);

        assertThrows(IOException.class, journal::compact);
        assertFalse(Files.exists(file));
    }

}
