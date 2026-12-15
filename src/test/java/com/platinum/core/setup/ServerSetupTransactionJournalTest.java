package com.platinum.core.setup;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ServerSetupTransactionJournalTest {
    @TempDir Path directory;

    private static final String ORIGINAL = "a".repeat(64);
    private static final String CANDIDATE = "b".repeat(64);
    private static final String PLAN = "c".repeat(64);
    private static final String SNAPSHOT = "d".repeat(64);

    private ServerSetupTransactionJournal.Record record(ServerSetupTransactionCoordinator.Phase phase) {
        return record(phase, 1_800_000_000_000L);
    }

    private ServerSetupTransactionJournal.Record record(ServerSetupTransactionCoordinator.Phase phase, long timestamp) {
        boolean hasBackup = phase != ServerSetupTransactionCoordinator.Phase.CAPTURED;
        return new ServerSetupTransactionJournal.Record(
                timestamp, UUID.fromString("123e4567-e89b-12d3-a456-426614174000"),
                phase, "owner-uuid", PLAN, SNAPSHOT, ORIGINAL, CANDIDATE,
                hasBackup ? "setup-config-1.backup" : "",
                hasBackup ? ORIGINAL : "",
                (phase == ServerSetupTransactionCoordinator.Phase.VERIFIED
                        || phase == ServerSetupTransactionCoordinator.Phase.ROLLED_BACK
                        || phase == ServerSetupTransactionCoordinator.Phase.FAILED
                        || phase == ServerSetupTransactionCoordinator.Phase.WRITE_NOT_APPLIED)
                        ? "AUDIT_RECORDED: journal test" : "journal test");
    }

    @Test
    void atomicallyWrittenJournalCanBeReadBackWithAllEvidence() throws Exception {
        var journal = new ServerSetupTransactionJournal(directory.resolve("setup.journal"));
        journal.write(record(ServerSetupTransactionCoordinator.Phase.CAPTURED));
        journal.write(record(ServerSetupTransactionCoordinator.Phase.BACKUP_VERIFIED, 1_800_000_000_000L + 1));
        journal.write(record(ServerSetupTransactionCoordinator.Phase.PREFLIGHTED, 1_800_000_000_000L + 2));
        var expected = record(ServerSetupTransactionCoordinator.Phase.WRITE_ATTEMPTED, 1_800_000_000_000L + 3);
        journal.write(expected);
        assertEquals(expected, journal.read());
    }

    @Test
    void missingJournalIsReportedAsNoPreviousTransaction() throws Exception {
        var journal = new ServerSetupTransactionJournal(directory.resolve("missing.journal"));
        assertNull(journal.read());
    }

    @Test
    void restartAssessmentDistinguishesPreWriteOriginalCandidateAndDivergentStates() {
        assertEquals(ServerSetupTransactionJournal.RecoveryAssessment.INTERRUPTED_BEFORE_WRITE,
                ServerSetupTransactionJournal.assess(
                        record(ServerSetupTransactionCoordinator.Phase.PREFLIGHTED), ORIGINAL));
        assertEquals(ServerSetupTransactionJournal.RecoveryAssessment.ORIGINAL_BYTES_PRESENT,
                ServerSetupTransactionJournal.assess(
                        record(ServerSetupTransactionCoordinator.Phase.WRITE_ATTEMPTED), ORIGINAL));
        assertEquals(ServerSetupTransactionJournal.RecoveryAssessment.CANDIDATE_BYTES_PRESENT,
                ServerSetupTransactionJournal.assess(
                        record(ServerSetupTransactionCoordinator.Phase.RELOAD_ATTEMPTED), CANDIDATE));
        assertEquals(ServerSetupTransactionJournal.RecoveryAssessment.MANUAL_REVIEW,
                ServerSetupTransactionJournal.assess(
                        record(ServerSetupTransactionCoordinator.Phase.WRITE_ATTEMPTED), "e".repeat(64)));
    }

    @Test
    void preWriteInterruptionIsOnlySafeWhenOriginalBytesAreStillPresent() {
        assertEquals(ServerSetupTransactionJournal.RecoveryAssessment.INTERRUPTED_BEFORE_WRITE,
                ServerSetupTransactionJournal.assess(
                        record(ServerSetupTransactionCoordinator.Phase.PREFLIGHTED), ORIGINAL));
        assertEquals(ServerSetupTransactionJournal.RecoveryAssessment.MANUAL_REVIEW,
                ServerSetupTransactionJournal.assess(
                        record(ServerSetupTransactionCoordinator.Phase.PREFLIGHTED), CANDIDATE));
    }

    @Test
    void terminalAndRecoveryFailedPhasesAreNotTreatedAsPendingSuccess() {
        assertEquals(ServerSetupTransactionJournal.RecoveryAssessment.TERMINAL,
                ServerSetupTransactionJournal.assess(
                        record(ServerSetupTransactionCoordinator.Phase.VERIFIED), CANDIDATE));
        assertEquals(ServerSetupTransactionJournal.RecoveryAssessment.MANUAL_REVIEW,
                ServerSetupTransactionJournal.assess(
                        record(ServerSetupTransactionCoordinator.Phase.RECOVERY_FAILED), ORIGINAL));
    }

    @Test
    void confirmedUnchangedWriteIsTerminalOnlyAfterAuditReconciliation() {
        assertEquals(ServerSetupTransactionJournal.RecoveryAssessment.TERMINAL,
                ServerSetupTransactionJournal.assess(
                        record(ServerSetupTransactionCoordinator.Phase.WRITE_NOT_APPLIED), ORIGINAL));
        var pending = new ServerSetupTransactionJournal.Record(
                1_800_000_000_001L,
                UUID.fromString("123e4567-e89b-12d3-a456-426614174000"),
                ServerSetupTransactionCoordinator.Phase.WRITE_NOT_APPLIED,
                "owner-uuid", PLAN, SNAPSHOT, ORIGINAL, CANDIDATE,
                "setup-config-1.backup", ORIGINAL, "AUDIT_PENDING: unavailable");
        assertEquals(ServerSetupTransactionJournal.RecoveryAssessment.MANUAL_REVIEW,
                ServerSetupTransactionJournal.assess(pending, ORIGINAL));
    }

    @Test
    void journalDeclaresBackupEvidenceForEveryPostCapturePhase() {
        assertFalse(ServerSetupTransactionJournal.backupRequired(
                ServerSetupTransactionCoordinator.Phase.CAPTURED));
        assertTrue(ServerSetupTransactionJournal.backupRequired(
                ServerSetupTransactionCoordinator.Phase.BACKUP_VERIFIED));
        assertTrue(ServerSetupTransactionJournal.backupRequired(
                ServerSetupTransactionCoordinator.Phase.WRITE_ATTEMPTED));
        assertTrue(ServerSetupTransactionJournal.backupRequired(
                ServerSetupTransactionCoordinator.Phase.WRITE_NOT_APPLIED));
        assertTrue(ServerSetupTransactionJournal.backupRequired(
                ServerSetupTransactionCoordinator.Phase.RECOVERY_FAILED));
        assertFalse(ServerSetupTransactionJournal.backupRequired(
                ServerSetupTransactionCoordinator.Phase.FAILED));
    }

    @Test
    void journalCanReconcileRollbackWhenReloadPhaseWriteWasMissed() throws Exception {
        var journal = new ServerSetupTransactionJournal(directory.resolve("rollback.journal"));
        journal.write(record(ServerSetupTransactionCoordinator.Phase.CAPTURED));
        journal.write(record(ServerSetupTransactionCoordinator.Phase.BACKUP_VERIFIED, 1_800_000_000_000L + 1));
        journal.write(record(ServerSetupTransactionCoordinator.Phase.PREFLIGHTED, 1_800_000_000_000L + 2));
        journal.write(record(ServerSetupTransactionCoordinator.Phase.WRITE_ATTEMPTED, 1_800_000_000_000L + 3));
        journal.write(record(ServerSetupTransactionCoordinator.Phase.ROLLBACK_ATTEMPTED, 1_800_000_000_000L + 4));
        var rolledBack = record(ServerSetupTransactionCoordinator.Phase.ROLLED_BACK, 1_800_000_000_000L + 5);
        journal.write(rolledBack);
        assertEquals(rolledBack, journal.read());
        assertEquals(ServerSetupTransactionJournal.RecoveryAssessment.TERMINAL,
                ServerSetupTransactionJournal.assess(rolledBack, ORIGINAL));
    }

    @Test
    void journalRejectsPostCapturePhasesWithoutBackupEvidence() {
        assertThrows(IllegalArgumentException.class, () ->
                new ServerSetupTransactionJournal.Record(
                        1_800_000_000_000L,
                        UUID.fromString("123e4567-e89b-12d3-a456-426614174000"),
                        ServerSetupTransactionCoordinator.Phase.WRITE_ATTEMPTED,
                        "owner-uuid", PLAN, SNAPSHOT, ORIGINAL, CANDIDATE,
                        "", "", "write attempted without backup"));
    }

    @Test
    void journalRejectsChangesToTransactionIdentityOrVerifiedBackup() throws Exception {
        var journal = new ServerSetupTransactionJournal(directory.resolve("immutable.journal"));
        journal.write(record(ServerSetupTransactionCoordinator.Phase.CAPTURED));
        journal.write(record(ServerSetupTransactionCoordinator.Phase.BACKUP_VERIFIED, 1_800_000_000_000L + 1));
        var changedPlan = new ServerSetupTransactionJournal.Record(
                1_800_000_000_000L + 2,
                UUID.fromString("123e4567-e89b-12d3-a456-426614174000"),
                ServerSetupTransactionCoordinator.Phase.PREFLIGHTED,
                "owner-uuid", "e".repeat(64), SNAPSHOT, ORIGINAL, CANDIDATE,
                "setup-config-1.backup", ORIGINAL, "changed plan");
        assertThrows(java.io.IOException.class, () -> journal.write(changedPlan));
        var changedBackup = new ServerSetupTransactionJournal.Record(
                1_800_000_000_000L + 2,
                UUID.fromString("123e4567-e89b-12d3-a456-426614174000"),
                ServerSetupTransactionCoordinator.Phase.PREFLIGHTED,
                "owner-uuid", PLAN, SNAPSHOT, ORIGINAL, CANDIDATE,
                "setup-config-2.backup", "f".repeat(64), "changed backup");
        assertThrows(java.io.IOException.class, () -> journal.write(changedBackup));
    }

    @Test
    void malformedOrTruncatedJournalFailsClosed() throws Exception {
        Path file = directory.resolve("broken.journal");
        Files.write(file, new byte[] { 0x50, 0x42, 0x54 });
        var journal = new ServerSetupTransactionJournal(file);
        assertThrows(java.io.IOException.class, journal::read);
    }
}
