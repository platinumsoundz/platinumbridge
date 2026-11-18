package com.platinum.core.community;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class GuildBankRequestJournalTest {
    @TempDir
    Path temporaryDirectory;

    private GuildBankRequestJournal journal(Path file) {
        return new GuildBankRequestJournal(file, Logger.getLogger("GuildBankRequestJournalTest"));
    }

    @Test
    void committedRequestSurvivesRestartAndRequiresExplicitReceiptClear() {
        Path file = temporaryDirectory.resolve("guild-bank").resolve("requests.yml");
        UUID member = UUID.randomUUID();
        UUID guild = UUID.randomUUID();
        GuildBankRequestJournal first = journal(file);

        assertTrue(first.begin(member, guild, "deposit", new BigDecimal("10.00"), 100L));
        var request = first.find(member, guild);
        assertNotNull(request);
        assertTrue(first.markProcessing(member, guild, 110L));
        assertTrue(first.markCommitted(member, guild, 120L));

        GuildBankRequestJournal reopened = journal(file);
        var saved = reopened.find(member, guild);
        assertNotNull(saved);
        assertEquals(request.requestId(), saved.requestId());
        assertEquals(GuildBankRequestJournal.Status.COMMITTED, saved.status());
        assertFalse(reopened.begin(member, guild, "deposit", new BigDecimal("10.00"), 130L));
        assertTrue(reopened.clearTerminal(member, guild));
        assertTrue(reopened.begin(member, guild, "deposit", new BigDecimal("10.00"), 140L));
        assertNotEquals(saved.requestId(), reopened.find(member, guild).requestId());
    }

    @Test
    void processingAndManualReviewRequestsCannotBeClearedOrReplaced() {
        Path file = temporaryDirectory.resolve("guild-bank").resolve("requests.yml");
        UUID member = UUID.randomUUID();
        UUID guild = UUID.randomUUID();
        GuildBankRequestJournal journal = journal(file);

        assertTrue(journal.begin(member, guild, "withdraw", new BigDecimal("25.00"), 100L));
        assertTrue(journal.markProcessing(member, guild, 110L));
        assertFalse(journal.clearTerminal(member, guild));
        GuildBankRequestJournal.Request processing = journal.find(member, guild);
        assertNotNull(processing);
        assertSame(processing, journal.findByRequestId(processing.requestId()));
        assertTrue(journal.markManualReview(processing.memberId(), processing.guildId(), 120L,
                "receipt-uncertain"));

        GuildBankRequestJournal reopened = journal(file);
        assertEquals(GuildBankRequestJournal.Status.MANUAL_REVIEW,
                reopened.findByRequestId(processing.requestId()).status());
        assertFalse(reopened.clearTerminal(member, guild));
        assertFalse(reopened.begin(member, guild, "deposit", new BigDecimal("10.00"), 130L));
    }

    @Test
    void manualReviewCanOnlyBeClosedAsCommittedThroughReceiptVerifiedTransition() {
        Path file = temporaryDirectory.resolve("guild-bank").resolve("requests.yml");
        UUID member = UUID.randomUUID();
        UUID guild = UUID.randomUUID();
        GuildBankRequestJournal journal = journal(file);
        assertTrue(journal.begin(member, guild, "withdraw", new BigDecimal("25.00"), 100L));
        assertTrue(journal.markProcessing(member, guild, 110L));
        assertTrue(journal.markManualReview(member, guild, 120L, "receipt-lookup-needed"));

        assertFalse(journal.markCommitted(member, guild, 130L));
        assertTrue(journal.markCommittedAfterReceiptEvidence(member, guild, 130L,
                "exact-transfer-receipt-confirmed"));

        GuildBankRequestJournal reopened = journal(file);
        assertEquals(GuildBankRequestJournal.Status.COMMITTED,
                reopened.find(member, guild).status());
        assertTrue(reopened.clearTerminal(member, guild));
    }

    @Test
    void failedManualReviewPersistenceRollsBackTheInMemoryTransition() throws Exception {
        Path file = temporaryDirectory.resolve("guild-bank").resolve("requests.yml");
        UUID member = UUID.randomUUID();
        UUID guild = UUID.randomUUID();
        GuildBankRequestJournal journal = journal(file);
        assertTrue(journal.begin(member, guild, "withdraw", new BigDecimal("25.00"), 100L));
        assertTrue(journal.markProcessing(member, guild, 110L));
        Path protectedTarget = temporaryDirectory.resolve("protected-target.yml");
        Files.writeString(protectedTarget, "do-not-overwrite");
        Files.delete(file);
        try {
            Files.createSymbolicLink(file, protectedTarget);
        } catch (UnsupportedOperationException | SecurityException | java.io.IOException unsupported) {
            Assumptions.assumeTrue(false, "Symbolic links are unavailable in this test environment.");
        }

        assertFalse(journal.markManualReview(member, guild, 120L, "staff-review"));
        assertFalse(journal.available());
        assertEquals(GuildBankRequestJournal.Status.PROCESSING, journal.find(member, guild).status());
        assertEquals("do-not-overwrite", Files.readString(protectedTarget));
    }

    @Test
    void preparedRequestCanBeCancelledBeforeTransfer() {
        Path file = temporaryDirectory.resolve("guild-bank").resolve("requests.yml");
        UUID member = UUID.randomUUID();
        UUID guild = UUID.randomUUID();
        GuildBankRequestJournal journal = journal(file);

        assertTrue(journal.begin(member, guild, "deposit", new BigDecimal("5.00"), 100L));
        assertTrue(journal.markCancelled(member, guild, 110L));
        assertTrue(journal.clearTerminal(member, guild));
        assertNull(journal.find(member, guild));
    }

    @Test
    void invalidAmountsAndActionsAreRejected() {
        Path file = temporaryDirectory.resolve("guild-bank").resolve("requests.yml");
        GuildBankRequestJournal journal = journal(file);
        UUID member = UUID.randomUUID();
        UUID guild = UUID.randomUUID();

        assertFalse(journal.begin(member, guild, "transfer", new BigDecimal("5.00"), 100L));
        assertFalse(journal.begin(member, guild, "deposit", new BigDecimal("5.001"), 100L));
        assertFalse(journal.begin(member, guild, "deposit", BigDecimal.ZERO, 100L));
        assertNull(journal.find(member, guild));
    }

    @Test
    void corruptJournalFailsClosedAndPreservesOriginalFile() throws Exception {
        Path file = temporaryDirectory.resolve("guild-bank").resolve("requests.yml");
        Files.createDirectories(file.getParent());
        Files.writeString(file, "requests: [");
        GuildBankRequestJournal journal = journal(file);

        assertFalse(journal.available());
        assertFalse(journal.begin(UUID.randomUUID(), UUID.randomUUID(),
                "deposit", new BigDecimal("1.00"), 100L));
        assertEquals("requests: [", Files.readString(file));
    }

    @Test
    void failedIntentPersistenceDoesNotLeaveAnInMemoryRequest() throws Exception {
        Path file = temporaryDirectory.resolve("guild-bank").resolve("requests.yml");
        GuildBankRequestJournal journal = journal(file);
        Path protectedTarget = temporaryDirectory.resolve("protected-intent-target.yml");
        Files.writeString(protectedTarget, "do-not-overwrite");
        Files.createDirectories(file.getParent());
        try {
            Files.createSymbolicLink(file, protectedTarget);
        } catch (UnsupportedOperationException | SecurityException | java.io.IOException unsupported) {
            Assumptions.assumeTrue(false, "Symbolic links are unavailable in this test environment.");
        }

        assertFalse(journal.begin(UUID.randomUUID(), UUID.randomUUID(),
                "deposit", new BigDecimal("5.00"), 100L));
        assertFalse(journal.available());
        assertTrue(journal.snapshot().isEmpty());
        assertEquals("do-not-overwrite", Files.readString(protectedTarget));
    }

    @Test
    void failedTerminalClearRestoresTheReceiptInMemory() throws Exception {
        Path file = temporaryDirectory.resolve("guild-bank").resolve("requests.yml");
        UUID member = UUID.randomUUID();
        UUID guild = UUID.randomUUID();
        GuildBankRequestJournal journal = journal(file);
        assertTrue(journal.begin(member, guild, "deposit", new BigDecimal("5.00"), 100L));
        assertTrue(journal.markProcessing(member, guild, 110L));
        assertTrue(journal.markCommitted(member, guild, 120L));

        Path protectedTarget = temporaryDirectory.resolve("protected-clear-target.yml");
        Files.writeString(protectedTarget, "do-not-overwrite");
        Files.delete(file);
        try {
            Files.createSymbolicLink(file, protectedTarget);
        } catch (UnsupportedOperationException | SecurityException | java.io.IOException unsupported) {
            Assumptions.assumeTrue(false, "Symbolic links are unavailable in this test environment.");
        }

        assertFalse(journal.clearTerminal(member, guild));
        assertFalse(journal.available());
        assertEquals(GuildBankRequestJournal.Status.COMMITTED, journal.find(member, guild).status());
        assertEquals("do-not-overwrite", Files.readString(protectedTarget));
    }

}
