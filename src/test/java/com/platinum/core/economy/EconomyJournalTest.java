package com.platinum.core.economy;

import org.junit.jupiter.api.Test;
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
}
