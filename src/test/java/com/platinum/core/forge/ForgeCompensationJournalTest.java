package com.platinum.core.forge;

import com.platinum.core.transaction.TransactionId;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class ForgeCompensationJournalTest {
    @TempDir
    Path temporaryDirectory;

    private ForgeCompensationJournal journal(Path file) {
        return new ForgeCompensationJournal(file, Logger.getLogger("ForgeCompensationJournalTest"));
    }

    @Test
    void compensationPendingSurvivesRestartAndRetainsExactRefundIdentity() {
        Path file = temporaryDirectory.resolve("forge").resolve("operations.yml");
        TransactionId operation = TransactionId.deterministic("forge", "player-upgrade-a");
        TransactionId refund = ForgeTransactionService.refundTransactionId(operation);
        ForgeCompensationJournal first = journal(file);

        assertTrue(first.begin(operation, refund, UUID.randomUUID(), "platinum_sword_temper",
                new BigDecimal("4.50"), 100L));
        assertTrue(first.markDebited(operation, 110L));
        assertTrue(first.markCommitting(operation, 120L));
        assertTrue(first.markCompensationPending(operation, 130L, "test-failure"));

        ForgeCompensationJournal reopened = journal(file);
        assertTrue(reopened.available());
        assertTrue(reopened.hasUnresolved());
        assertEquals(1, reopened.unresolved().size());
        assertEquals(ForgeCompensationJournal.Status.COMPENSATION_PENDING,
                reopened.unresolved().get(0).status());
        assertEquals(refund, reopened.unresolved().get(0).refundTransactionId());

        assertTrue(reopened.markRefunded(operation, 140L));
        assertFalse(journal(file).hasUnresolved());
    }

    @Test
    void invalidTransitionsAndDuplicateOperationIdsAreRejected() {
        Path file = temporaryDirectory.resolve("forge").resolve("operations.yml");
        TransactionId operation = TransactionId.deterministic("forge", "player-upgrade-b");
        TransactionId refund = ForgeTransactionService.refundTransactionId(operation);
        ForgeCompensationJournal journal = journal(file);
        UUID player = UUID.randomUUID();

        assertTrue(journal.begin(operation, refund, player, "platinum_sword_temper",
                new BigDecimal("1.00"), 100L));
        assertFalse(journal.begin(operation, refund, player, "platinum_sword_temper",
                new BigDecimal("1.00"), 101L));
        assertFalse(journal.markRefunded(operation, 102L));
        assertTrue(journal.markAborted(operation, 103L, "debit-not-committed"));
        assertFalse(journal.hasUnresolved());
    }

    @Test
    void manualReviewSurvivesRestartAndRemainsUnresolved() {
        Path file = temporaryDirectory.resolve("forge").resolve("operations.yml");
        TransactionId operation = TransactionId.deterministic("forge", "player-upgrade-c");
        ForgeCompensationJournal journal = journal(file);
        assertTrue(journal.begin(operation, ForgeTransactionService.refundTransactionId(operation),
                UUID.randomUUID(), "platinum_sword_temper", new BigDecimal("2.00"), 100L));
        assertTrue(journal.markManualReview(operation, 110L, "inventory-state-uncertain"));

        ForgeCompensationJournal reopened = journal(file);
        assertTrue(reopened.available());
        assertTrue(reopened.hasUnresolved());
        assertEquals(ForgeCompensationJournal.Status.MANUAL_REVIEW,
                reopened.unresolved().get(0).status());
    }

    @Test
    void corruptJournalFailsClosedAndPreservesOriginalFile() throws Exception {
        Path file = temporaryDirectory.resolve("forge").resolve("operations.yml");
        Files.createDirectories(file.getParent());
        Files.writeString(file, "operations: [");
        ForgeCompensationJournal journal = journal(file);
        assertFalse(journal.available());
        assertFalse(journal.begin(TransactionId.random("forge"),
                TransactionId.random("forge-refund"), UUID.randomUUID(),
                "platinum_sword_temper", new BigDecimal("1.00"), 100L));
        assertEquals("operations: [", Files.readString(file));
    }
}
