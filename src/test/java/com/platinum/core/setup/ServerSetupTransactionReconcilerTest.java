package com.platinum.core.setup;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ServerSetupTransactionReconcilerTest {
    @TempDir Path directory;

    private static final String OWNER = "owner-uuid";
    private static final String PLAN = "a".repeat(64);
    private static final String SNAPSHOT = "b".repeat(64);
    private static final String CANDIDATE = "c".repeat(64);
    private static final UUID TRANSACTION = UUID.fromString("123e4567-e89b-12d3-a456-426614174000");

    private Path configFile() throws Exception {
        Path config = directory.resolve("config.yml");
        Files.writeString(config, "operator-owned original config bytes\n");
        return config;
    }

    private String sha256(byte[] bytes) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    }

    private ServerSetupTransactionJournal.Record record(
            ServerSetupTransactionCoordinator.Phase phase, long timestamp,
            String originalSha, String backupName, String backupSha, String detail) {
        return new ServerSetupTransactionJournal.Record(timestamp, TRANSACTION, phase,
                OWNER, PLAN, SNAPSHOT, originalSha, CANDIDATE,
                backupName, backupSha, detail);
    }

    private void writeTerminalNoWriteJournal(ServerSetupTransactionJournal journal,
                                             String originalSha, String backupName,
                                             String backupSha) throws Exception {
        journal.write(record(ServerSetupTransactionCoordinator.Phase.CAPTURED,
                1_000, originalSha, "", "", "captured"));
        journal.write(record(ServerSetupTransactionCoordinator.Phase.BACKUP_VERIFIED,
                1_001, originalSha, backupName, backupSha, "backup verified"));
        journal.write(record(ServerSetupTransactionCoordinator.Phase.PREFLIGHTED,
                1_002, originalSha, backupName, backupSha, "preflighted"));
        journal.write(record(ServerSetupTransactionCoordinator.Phase.WRITE_ATTEMPTED,
                1_003, originalSha, backupName, backupSha, "write attempted"));
        journal.write(record(ServerSetupTransactionCoordinator.Phase.WRITE_NOT_APPLIED,
                1_004, originalSha, backupName, backupSha, "AUDIT_PENDING: append interrupted"));
    }

    @Test
    void appendsMissingAuditRecordAndMarksJournalReconciledWithoutTouchingConfig() throws Exception {
        Path config = configFile();
        byte[] originalBytes = Files.readAllBytes(config);
        String originalSha = sha256(originalBytes);
        Path backupDirectory = directory.resolve("backups");
        var backups = new ServerSetupConfigBackupStore(backupDirectory);
        Path backupFile = backups.createBackup(config);
        var backup = backups.readVerified(backupFile);

        var journal = new ServerSetupTransactionJournal(directory.resolve("journal.bin"));
        writeTerminalNoWriteJournal(journal, originalSha, backupFile.getFileName().toString(), backup.sha256());
        var audit = new ServerSetupAuditStore(directory.resolve("audit.bin"));

        var result = ServerSetupTransactionReconciler.reconcile(
                journal, audit, backups, backupDirectory, "config.yml", OWNER, 2_000);

        assertEquals(ServerSetupTransactionReconciler.Status.RECONCILED, result.status());
        assertEquals(1, audit.load().size());
        assertTrue(journal.read().detail().startsWith("AUDIT_RECORDED:"));
        assertArrayEquals(originalBytes, Files.readAllBytes(config));

        var second = ServerSetupTransactionReconciler.reconcile(
                journal, audit, backups, backupDirectory, "config.yml", OWNER, 3_000);
        assertEquals(ServerSetupTransactionReconciler.Status.ALREADY_RECONCILED, second.status());
        assertEquals(1, audit.load().size());
    }

    @Test
    void reusesAnAuditEventThatWasWrittenBeforeTheJournalMarker() throws Exception {
        Path config = configFile();
        String originalSha = sha256(Files.readAllBytes(config));
        Path backupDirectory = directory.resolve("backups");
        var backups = new ServerSetupConfigBackupStore(backupDirectory);
        Path backupFile = backups.createBackup(config);
        var backup = backups.readVerified(backupFile);

        var journal = new ServerSetupTransactionJournal(directory.resolve("journal.bin"));
        writeTerminalNoWriteJournal(journal, originalSha, backupFile.getFileName().toString(), backup.sha256());
        var audit = new ServerSetupAuditStore(directory.resolve("audit.bin"));
        var state = new ServerSetupTransactionCoordinator.State(
                TRANSACTION, ServerSetupTransactionCoordinator.Phase.WRITE_NOT_APPLIED,
                1_004, OWNER, PLAN, SNAPSHOT, originalSha,
                backupFile.getFileName().toString(), backup.sha256(), "write did not replace original");
        ServerSetupTransactionAuditor.appendTerminal(audit, state, 1_005);

        var result = ServerSetupTransactionReconciler.reconcile(
                journal, audit, backups, backupDirectory, "config.yml", OWNER, 2_000);

        assertEquals(ServerSetupTransactionReconciler.Status.RECONCILED, result.status());
        assertEquals(1, audit.load().size());
        assertTrue(journal.read().detail().startsWith("AUDIT_RECORDED:"));
    }

    @Test
    void refusesWrongOwnerAndMismatchedBackupEvidence() throws Exception {
        Path config = configFile();
        String originalSha = sha256(Files.readAllBytes(config));
        Path backupDirectory = directory.resolve("backups");
        var backups = new ServerSetupConfigBackupStore(backupDirectory);
        Path backupFile = backups.createBackup(config);
        var backup = backups.readVerified(backupFile);
        var journal = new ServerSetupTransactionJournal(directory.resolve("journal.bin"));
        writeTerminalNoWriteJournal(journal, originalSha, backupFile.getFileName().toString(), backup.sha256());
        var audit = new ServerSetupAuditStore(directory.resolve("audit.bin"));

        var wrongOwner = ServerSetupTransactionReconciler.reconcile(
                journal, audit, backups, backupDirectory, "config.yml", "someone-else", 2_000);
        assertEquals(ServerSetupTransactionReconciler.Status.REFUSED, wrongOwner.status());

        var mismatchedJournal = new ServerSetupTransactionJournal(directory.resolve("mismatch.journal"));
        mismatchedJournal.write(record(ServerSetupTransactionCoordinator.Phase.CAPTURED,
                1_000, originalSha, "", "", "captured"));
        mismatchedJournal.write(record(ServerSetupTransactionCoordinator.Phase.BACKUP_VERIFIED,
                1_001, originalSha, backupFile.getFileName().toString(), "d".repeat(64), "backup verified"));
        mismatchedJournal.write(record(ServerSetupTransactionCoordinator.Phase.PREFLIGHTED,
                1_002, originalSha, backupFile.getFileName().toString(), "d".repeat(64), "preflighted"));
        mismatchedJournal.write(record(ServerSetupTransactionCoordinator.Phase.WRITE_ATTEMPTED,
                1_003, originalSha, backupFile.getFileName().toString(), "d".repeat(64), "write attempted"));
        mismatchedJournal.write(record(ServerSetupTransactionCoordinator.Phase.WRITE_NOT_APPLIED,
                1_004, originalSha, backupFile.getFileName().toString(), "d".repeat(64), "AUDIT_PENDING: failed"));
        var mismatch = ServerSetupTransactionReconciler.reconcile(
                mismatchedJournal, audit, backups, backupDirectory, "config.yml", OWNER, 2_000);
        assertEquals(ServerSetupTransactionReconciler.Status.REFUSED, mismatch.status());
    }
}
