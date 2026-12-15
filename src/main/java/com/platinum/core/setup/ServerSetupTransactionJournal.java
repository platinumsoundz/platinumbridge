package com.platinum.core.setup;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.channels.OverlappingFileLockException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.Objects;
import java.util.UUID;

/**
 * Durable, versioned single-transaction journal for protected setup changes.
 *
 * Each update is written to a forced same-directory temporary file and
 * atomically replaced. A non-terminal journal is never silently discarded.
 * Startup inspection classifies the live file against both original and
 * candidate digests; it never performs an automatic restore.
 */
public final class ServerSetupTransactionJournal {
    private static final int MAGIC = 0x5042544A; // PBTJ
    private static final int VERSION = 1;
    private static final long MAX_JOURNAL_BYTES = 16 * 1024;
    private final Path file;

    public ServerSetupTransactionJournal(Path file) {
        this.file = Objects.requireNonNull(file, "file").toAbsolutePath().normalize();
        if (this.file.getParent() == null || this.file.getFileName() == null) {
            throw new IllegalArgumentException("Transaction journal must be a file inside a directory");
        }
    }

    public synchronized void write(Record record) throws IOException {
        Objects.requireNonNull(record, "record");
        Path parent = file.getParent();
        rejectSymlinkComponents(file);
        Files.createDirectories(parent);
        rejectSymlinkComponents(file);
        Path lockPath = parent.resolve(file.getFileName() + ".lock");
        rejectSymlinkComponents(lockPath);
        try (FileChannel lockChannel = FileChannel.open(lockPath,
                StandardOpenOption.CREATE, StandardOpenOption.WRITE, LinkOption.NOFOLLOW_LINKS)) {
            FileLock lock;
            try {
                lock = lockChannel.tryLock();
            } catch (OverlappingFileLockException busy) {
                throw new IOException("Another setup journal writer is active", busy);
            }
            if (lock == null) throw new IOException("Another setup journal writer is active");
            try (lock) {
                Record previous = read();
                if (previous != null) {
                    boolean sameTransaction = previous.transactionId().equals(record.transactionId());
                    if (!sameTransaction) {
                        boolean previousClosed = (previous.phase() == ServerSetupTransactionCoordinator.Phase.VERIFIED
                                || previous.phase() == ServerSetupTransactionCoordinator.Phase.ROLLED_BACK
                                || previous.phase() == ServerSetupTransactionCoordinator.Phase.FAILED
                                || previous.phase() == ServerSetupTransactionCoordinator.Phase.WRITE_NOT_APPLIED)
                                && previous.detail().startsWith("AUDIT_RECORDED:");
                        if (!previousClosed || record.phase() != ServerSetupTransactionCoordinator.Phase.CAPTURED) {
                            throw new IOException("A prior setup transaction is not safely closed; journal replacement refused");
                        }
                    } else {
                        if (!previous.ownerId().equals(record.ownerId())
                                || !previous.planFingerprint().equals(record.planFingerprint())
                                || !previous.snapshotFingerprint().equals(record.snapshotFingerprint())
                                || !previous.originalSha256().equals(record.originalSha256())
                                || !previous.candidateSha256().equals(record.candidateSha256())) {
                            throw new IOException("Transaction identity and source/candidate digests are immutable");
                        }
                        if (!previous.backupFileName().isBlank()
                                && (!previous.backupFileName().equals(record.backupFileName())
                                || !previous.backupSha256().equals(record.backupSha256()))) {
                            throw new IOException("Verified backup evidence cannot be replaced during a transaction");
                        }
                        if (record.updatedAtEpochMillis() <= previous.updatedAtEpochMillis()) {
                            throw new IOException("Transaction journal timestamps must increase");
                        }
                        if (record.phase() != previous.phase() && !allowedTransition(previous.phase(), record.phase())) {
                            throw new IOException("Illegal durable journal transition: "
                                    + previous.phase() + " -> " + record.phase());
                        }
                        if (record.phase() == previous.phase()
                                && !(isTerminal(record.phase())
                                && (record.detail().startsWith("AUDIT_PENDING:")
                                || record.detail().startsWith("AUDIT_RECORDED:"))
                                && !previous.detail().startsWith("AUDIT_RECORDED:"))) {
                            throw new IOException("Same-phase journal update is allowed only for terminal audit reconciliation");
                        }
                    }
                } else if (record.phase() != ServerSetupTransactionCoordinator.Phase.CAPTURED) {
                    throw new IOException("A transaction journal must begin at CAPTURED");
                }
                Path temporary = Files.createTempFile(parent, ".platinum-setup-journal-", ".tmp");
                boolean moved = false;
                try {
                    try (FileChannel channel = FileChannel.open(temporary,
                            StandardOpenOption.WRITE, StandardOpenOption.TRUNCATE_EXISTING,
                            LinkOption.NOFOLLOW_LINKS);
                         DataOutputStream output = new DataOutputStream(
                                 new BufferedOutputStream(java.nio.channels.Channels.newOutputStream(channel)))) {
                        output.writeInt(MAGIC);
                        output.writeInt(VERSION);
                        output.writeLong(record.updatedAtEpochMillis());
                        output.writeUTF(record.transactionId().toString());
                        output.writeUTF(record.phase().name());
                        output.writeUTF(record.ownerId());
                        output.writeUTF(record.planFingerprint());
                        output.writeUTF(record.snapshotFingerprint());
                        output.writeUTF(record.originalSha256());
                        output.writeUTF(record.candidateSha256());
                        output.writeUTF(record.backupFileName());
                        output.writeUTF(record.backupSha256());
                        output.writeUTF(record.detail());
                        output.flush();
                        channel.force(true);
                    }
                    if (Files.size(temporary) > MAX_JOURNAL_BYTES) {
                        throw new IOException("Transaction journal exceeds its size limit");
                    }
                    try {
                        Files.move(temporary, file, StandardCopyOption.ATOMIC_MOVE,
                                StandardCopyOption.REPLACE_EXISTING);
                    } catch (AtomicMoveNotSupportedException unsupported) {
                        throw new IOException("Atomic transaction-journal replacement is unavailable", unsupported);
                    }
                    moved = true;
                } finally {
                    if (!moved) Files.deleteIfExists(temporary);
                }
            }
        } catch (UnsupportedOperationException unsupported) {
            throw new IOException("Filesystem does not support safe transaction-journal operations", unsupported);
        }
    }

    public synchronized Record read() throws IOException {
        rejectSymlinkComponents(file);
        if (!Files.exists(file, LinkOption.NOFOLLOW_LINKS)) return null;
        if (Files.isSymbolicLink(file) || !Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)
                || Files.size(file) <= 0 || Files.size(file) > MAX_JOURNAL_BYTES) {
            throw new IOException("Transaction journal is not a bounded regular file");
        }
        try (DataInputStream input = new DataInputStream(
                new BufferedInputStream(Files.newInputStream(file, LinkOption.NOFOLLOW_LINKS)))) {
            if (input.readInt() != MAGIC || input.readInt() != VERSION) {
                throw new IOException("Transaction journal header or version is invalid");
            }
            Record record = new Record(input.readLong(), UUID.fromString(input.readUTF()),
                    ServerSetupTransactionCoordinator.Phase.valueOf(input.readUTF()),
                    input.readUTF(), input.readUTF(), input.readUTF(), input.readUTF(),
                    input.readUTF(), input.readUTF(), input.readUTF(), input.readUTF());
            if (input.read() != -1) throw new IOException("Transaction journal contains trailing data");
            return record;
        } catch (EOFException | IllegalArgumentException malformed) {
            throw new IOException("Transaction journal is truncated or malformed", malformed);
        }
    }

    /**
     * Classifies an interrupted transaction using the exact live-file digest.
     * Any uncertain or divergent state requires manual review; this method
     * never changes configuration or the journal.
     */
    public static RecoveryAssessment assess(Record record, String liveSha256) {
        Objects.requireNonNull(record, "record");
        if (liveSha256 == null || !liveSha256.matches("[a-f0-9]{64}")) {
            return RecoveryAssessment.MANUAL_REVIEW;
        }
        return switch (record.phase()) {
            case WRITE_NOT_APPLIED, VERIFIED, ROLLED_BACK, FAILED -> record.detail().startsWith("AUDIT_RECORDED:")
                    ? RecoveryAssessment.TERMINAL : RecoveryAssessment.MANUAL_REVIEW;
            case RECOVERY_FAILED -> RecoveryAssessment.MANUAL_REVIEW;
            case CAPTURED, BACKUP_VERIFIED, PREFLIGHTED -> liveSha256.equals(record.originalSha256())
                    ? RecoveryAssessment.INTERRUPTED_BEFORE_WRITE : RecoveryAssessment.MANUAL_REVIEW;
            case WRITE_ATTEMPTED, RELOAD_ATTEMPTED, ROLLBACK_ATTEMPTED -> {
                if (liveSha256.equals(record.originalSha256())) {
                    yield RecoveryAssessment.ORIGINAL_BYTES_PRESENT;
                }
                if (liveSha256.equals(record.candidateSha256())) {
                    yield RecoveryAssessment.CANDIDATE_BYTES_PRESENT;
                }
                yield RecoveryAssessment.MANUAL_REVIEW;
            }
        };
    }

    public static boolean backupRequired(ServerSetupTransactionCoordinator.Phase phase) {
        return switch (Objects.requireNonNull(phase, "phase")) {
            case BACKUP_VERIFIED, PREFLIGHTED, WRITE_ATTEMPTED, WRITE_NOT_APPLIED, RELOAD_ATTEMPTED,
                    VERIFIED, ROLLBACK_ATTEMPTED, ROLLED_BACK, RECOVERY_FAILED -> true;
            case CAPTURED, FAILED -> false;
        };
    }

    private static boolean isTerminal(ServerSetupTransactionCoordinator.Phase phase) {
        return phase == ServerSetupTransactionCoordinator.Phase.VERIFIED
                || phase == ServerSetupTransactionCoordinator.Phase.ROLLED_BACK
                || phase == ServerSetupTransactionCoordinator.Phase.FAILED
                || phase == ServerSetupTransactionCoordinator.Phase.WRITE_NOT_APPLIED
                || phase == ServerSetupTransactionCoordinator.Phase.RECOVERY_FAILED;
    }

    private static boolean allowedTransition(ServerSetupTransactionCoordinator.Phase current,
                                             ServerSetupTransactionCoordinator.Phase next) {
        return switch (current) {
            case CAPTURED -> next == ServerSetupTransactionCoordinator.Phase.BACKUP_VERIFIED
                    || next == ServerSetupTransactionCoordinator.Phase.FAILED;
            case BACKUP_VERIFIED -> next == ServerSetupTransactionCoordinator.Phase.PREFLIGHTED
                    || next == ServerSetupTransactionCoordinator.Phase.FAILED;
            case PREFLIGHTED -> next == ServerSetupTransactionCoordinator.Phase.WRITE_ATTEMPTED
                    || next == ServerSetupTransactionCoordinator.Phase.FAILED;
            case WRITE_ATTEMPTED -> next == ServerSetupTransactionCoordinator.Phase.RELOAD_ATTEMPTED
                    || next == ServerSetupTransactionCoordinator.Phase.ROLLBACK_ATTEMPTED
                    || next == ServerSetupTransactionCoordinator.Phase.WRITE_NOT_APPLIED
                    || next == ServerSetupTransactionCoordinator.Phase.RECOVERY_FAILED;
            case RELOAD_ATTEMPTED -> next == ServerSetupTransactionCoordinator.Phase.VERIFIED
                    || next == ServerSetupTransactionCoordinator.Phase.ROLLBACK_ATTEMPTED
                    // A journal write may itself fail after a guarded rollback was performed.
                    // The terminal record must still be recoverable if the final write succeeds.
                    || next == ServerSetupTransactionCoordinator.Phase.ROLLED_BACK
                    || next == ServerSetupTransactionCoordinator.Phase.RECOVERY_FAILED;
            case ROLLBACK_ATTEMPTED -> next == ServerSetupTransactionCoordinator.Phase.ROLLED_BACK
                    || next == ServerSetupTransactionCoordinator.Phase.RECOVERY_FAILED;
            case WRITE_NOT_APPLIED, VERIFIED, ROLLED_BACK, FAILED, RECOVERY_FAILED -> false;
        };
    }

    private void rejectSymlinkComponents(Path path) throws IOException {
        Path current = path.getRoot();
        if (current == null) throw new IOException("Journal path must be absolute");
        for (Path part : path) {
            current = current.resolve(part);
            if (Files.exists(current, LinkOption.NOFOLLOW_LINKS) && Files.isSymbolicLink(current)) {
                throw new IOException("Symbolic links are not allowed in transaction-journal paths");
            }
        }
    }

    public Path file() { return file; }

    public enum RecoveryAssessment {
        TERMINAL,
        INTERRUPTED_BEFORE_WRITE,
        ORIGINAL_BYTES_PRESENT,
        CANDIDATE_BYTES_PRESENT,
        MANUAL_REVIEW
    }

    public record Record(
            long updatedAtEpochMillis,
            UUID transactionId,
            ServerSetupTransactionCoordinator.Phase phase,
            String ownerId,
            String planFingerprint,
            String snapshotFingerprint,
            String originalSha256,
            String candidateSha256,
            String backupFileName,
            String backupSha256,
            String detail) {
        public Record {
            if (updatedAtEpochMillis <= 0) throw new IllegalArgumentException("Journal timestamp must be positive");
            transactionId = Objects.requireNonNull(transactionId, "transactionId");
            phase = Objects.requireNonNull(phase, "phase");
            ownerId = requireText(ownerId, "ownerId", 255);
            planFingerprint = requireDigest(planFingerprint, "planFingerprint");
            snapshotFingerprint = requireDigest(snapshotFingerprint, "snapshotFingerprint");
            originalSha256 = requireDigest(originalSha256, "originalSha256");
            candidateSha256 = requireDigest(candidateSha256, "candidateSha256");
            backupFileName = Objects.requireNonNull(backupFileName, "backupFileName");
            backupSha256 = Objects.requireNonNull(backupSha256, "backupSha256");
            detail = requireText(detail, "detail", 512);
            if (backupFileName.length() > 255 || backupSha256.length() > 64
                    || backupFileName.isBlank() != backupSha256.isBlank()) {
                throw new IllegalArgumentException("Journal backup evidence is incomplete or oversized");
            }
            if (phase == ServerSetupTransactionCoordinator.Phase.CAPTURED && !backupFileName.isBlank()) {
                throw new IllegalArgumentException("A captured transaction cannot claim backup evidence before backup creation");
            }
            if (ServerSetupTransactionJournal.backupRequired(phase) && backupFileName.isBlank()) {
                throw new IllegalArgumentException("This journal phase requires verified backup evidence");
            }
            if (!backupSha256.isEmpty() && !backupSha256.matches("[a-f0-9]{64}")) {
                throw new IllegalArgumentException("Journal backup digest is invalid");
            }
        }

        private static String requireText(String value, String name, int maximum) {
            Objects.requireNonNull(value, name);
            if (value.isBlank() || value.length() > maximum) {
                throw new IllegalArgumentException(name + " must be nonblank and at most " + maximum + " characters");
            }
            return value;
        }

        private static String requireDigest(String value, String name) {
            Objects.requireNonNull(value, name);
            if (!value.matches("[a-f0-9]{64}")) throw new IllegalArgumentException(name + " is not SHA-256");
            return value;
        }
    }
}
