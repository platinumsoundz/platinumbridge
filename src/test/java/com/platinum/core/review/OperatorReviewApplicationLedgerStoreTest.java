package com.platinum.core.review;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.platinum.core.review.OperatorReviewApplicationLedger.Outcome;
import com.platinum.core.review.OperatorReviewApplicationLedger.Status;
import com.platinum.core.review.OperatorReviewApplicationPlan.Step;
import com.platinum.core.review.OperatorReviewApplicationPlan.StepAction;
import com.platinum.core.review.OperatorReviewApplicationVerification.Observation;
import com.platinum.core.review.OperatorReviewQueue.Source;
import com.platinum.core.review.OperatorReviewResolution.ProposalKind;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Authored tests for the application verification receipt ledger
 * file store. Pure Java; evidence level implemented (unverified)
 * until run on a Java 25 host (no JDK locally).
 */
class OperatorReviewApplicationLedgerStoreTest {

    private static final long HOUR = 60L * 60L * 1000L;
    private static final long NOW = 72L * HOUR;

    @TempDir
    Path dir;

    private Path file() {
        return dir.resolve("application-ledger.txt");
    }

    private Path backup() {
        return dir.resolve("application-ledger.txt.bak");
    }

    private static UUID id(int n) {
        return UUID.fromString(
                String.format("00000000-0000-4000-8000-%012d", n));
    }

    private static Step step(int n) {
        return new Step(Source.TRADE_ESCROW, id(n),
                ProposalKind.CONFIRM_APPLIED_FROM_EVIDENCE, "COMMITTING",
                NOW - HOUR, false,
                StepAction.RECORD_DECIDED_OUTCOME_ONLY, false);
    }

    private static Observation observed(int n, String state,
                                        boolean stillQueued, long at) {
        return new Observation(Source.TRADE_ESCROW, id(n), state,
                stillQueued, at);
    }

    @Test
    void receiptPersistsExactlyOnceAcrossRestart() throws IOException {
        var store = new OperatorReviewApplicationLedgerStore(file());
        Outcome outcome = store.recordVerification(step(1),
                observed(1, "COMMITTED", false, NOW), NOW);
        assertEquals(Status.RECEIPT_RECORDED, outcome.status());
        assertTrue(Files.readString(file(), StandardCharsets.UTF_8)
                .startsWith("PB-ORAL/1|"));

        var reopened = new OperatorReviewApplicationLedgerStore(file());
        assertEquals(1, reopened.size());
        assertFalse(reopened.recoveredFromBackup());
        assertTrue(reopened.receipt(Source.TRADE_ESCROW, id(1))
                .isPresent());
        Outcome retry = reopened.recordVerification(step(1),
                observed(1, "COMMITTED", false, NOW + 1_000L),
                NOW + 1_000L);
        assertEquals(Status.ALREADY_RECORDED_IDEMPOTENT, retry.status());
        assertEquals(1, reopened.size());
    }

    @Test
    void notClosedPersistsAndLaterClosureStillReceipts()
            throws IOException {
        var store = new OperatorReviewApplicationLedgerStore(file());
        assertEquals(Status.NOT_CLOSED_HUMAN_REVIEW,
                store.recordVerification(step(1),
                        observed(1, null, false, NOW), NOW).status());
        var reopened = new OperatorReviewApplicationLedgerStore(file());
        assertTrue(reopened.receipt(Source.TRADE_ESCROW, id(1)).isEmpty());
        assertEquals(Status.RECEIPT_RECORDED,
                reopened.recordVerification(step(1),
                        observed(1, "COMMITTED", false, NOW + 1_000L),
                        NOW + 1_000L).status());
        assertEquals(2,
                new OperatorReviewApplicationLedgerStore(file()).size());
    }

    @Test
    void corruptPrimaryRecoversBackupAndCanContinue() throws IOException {
        var store = new OperatorReviewApplicationLedgerStore(file());
        store.recordVerification(step(1),
                observed(1, "COMMITTING", true, NOW), NOW);
        store.recordVerification(step(1),
                observed(1, "COMMITTED", false, NOW + 1_000L),
                NOW + 1_000L);
        // Backup holds the one-entry history before the receipt.
        Files.writeString(file(), "garbage\n", StandardCharsets.UTF_8);
        var recovered = new OperatorReviewApplicationLedgerStore(file());
        assertTrue(recovered.recoveredFromBackup());
        assertEquals(1, recovered.size());
        assertTrue(recovered.receipt(Source.TRADE_ESCROW, id(1))
                .isEmpty());
        assertEquals(Status.RECEIPT_RECORDED,
                recovered.recordVerification(step(1),
                        observed(1, "COMMITTED", false, NOW + 2_000L),
                        NOW + 2_000L).status());
    }

    @Test
    void missingPrimaryRecoversBackupBothCorruptThrows()
            throws IOException {
        var store = new OperatorReviewApplicationLedgerStore(file());
        store.recordVerification(step(1),
                observed(1, "COMMITTING", true, NOW), NOW);
        store.recordVerification(step(1),
                observed(1, "COMMITTED", false, NOW + 1_000L),
                NOW + 1_000L);
        Files.delete(file());
        var recovered = new OperatorReviewApplicationLedgerStore(file());
        assertTrue(recovered.recoveredFromBackup());
        assertEquals(1, recovered.size());

        Files.writeString(file(), "garbage\n", StandardCharsets.UTF_8);
        Files.writeString(backup(), "garbage\n", StandardCharsets.UTF_8);
        assertThrows(IOException.class, () ->
                new OperatorReviewApplicationLedgerStore(file()));
    }

    @Test
    void divergingPrimaryAndBackupFailClosed() throws IOException {
        var store = new OperatorReviewApplicationLedgerStore(file());
        store.recordVerification(step(1),
                observed(1, "COMMITTED", false, NOW), NOW);
        Path other = dir.resolve("other-ledger.txt");
        var otherStore = new OperatorReviewApplicationLedgerStore(other);
        otherStore.recordVerification(step(2),
                observed(2, "COMMITTED", false, NOW), NOW);
        Files.copy(other, backup(),
                java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        assertThrows(IOException.class, () ->
                new OperatorReviewApplicationLedgerStore(file()));
    }

    @Test
    void symlinkAndNonCanonicalRecordsAreRefused() throws IOException {
        Path target = dir.resolve("target.txt");
        Files.writeString(target, "", StandardCharsets.UTF_8);
        Files.createSymbolicLink(file(), target);
        assertThrows(IOException.class, () ->
                new OperatorReviewApplicationLedgerStore(file()));
        Files.delete(file());

        var store = new OperatorReviewApplicationLedgerStore(file());
        store.recordVerification(step(1),
                observed(1, "COMMITTED", false, NOW), NOW);
        String line = Files.readString(file(), StandardCharsets.UTF_8);
        Files.writeString(file(), line.replace("COMMITTED", "RETURNED"),
                StandardCharsets.UTF_8);
        Files.deleteIfExists(backup());
        // Edited state breaks the hash chain: corrupt, never parsed.
        assertThrows(IOException.class, () ->
                new OperatorReviewApplicationLedgerStore(file()));
    }
}
