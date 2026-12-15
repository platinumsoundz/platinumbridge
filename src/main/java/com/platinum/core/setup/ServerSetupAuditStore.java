package com.platinum.core.setup;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.nio.channels.OverlappingFileLockException;
import java.nio.channels.FileLock;
import java.nio.channels.FileChannel;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Bounded, structurally validated local audit history for future setup transactions.
 *
 * This store records evidence only. It has no configuration write, restore,
 * reload, approval or transaction-execution operation.
 */
public final class ServerSetupAuditStore {
    private static final int MAGIC = 0x50425355; // PBSU
    private static final int VERSION = 1;
    public static final int MAX_RECORDS = 1_000;
    private static final long MAX_FILE_BYTES = 2L * 1024L * 1024L;
    private static final int MAX_TEXT_LENGTH = 512;

    private final Path file;

    public ServerSetupAuditStore(Path file) {
        this.file = Objects.requireNonNull(file, "file").toAbsolutePath().normalize();
        if (this.file.getFileName() == null || this.file.getParent() == null) {
            throw new IllegalArgumentException("Audit store must be a file inside a directory");
        }
    }

    public synchronized List<AuditRecord> load() throws IOException {
        rejectUnsafePath(file);
        if (!Files.exists(file, LinkOption.NOFOLLOW_LINKS)) return List.of();
        if (!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) {
            throw new IOException("Audit store must be a regular file");
        }
        long size = Files.size(file);
        if (size <= 0 || size > MAX_FILE_BYTES) {
            throw new IOException("Audit store size is invalid");
        }

        try (DataInputStream input = new DataInputStream(
                new BufferedInputStream(Files.newInputStream(file)))) {
            if (input.readInt() != MAGIC || input.readInt() != VERSION) {
                throw new IOException("Audit store header or version is unsupported");
            }
            int count = input.readInt();
            if (count < 0 || count > MAX_RECORDS) {
                throw new IOException("Audit record count is invalid");
            }
            List<AuditRecord> records = new ArrayList<>(count);
            try {
                for (int i = 0; i < count; i++) {
                    records.add(new AuditRecord(
                            input.readLong(), Outcome.valueOf(input.readUTF()),
                            input.readUTF(), input.readUTF(), input.readUTF(),
                            input.readUTF(), input.readUTF()));
                }
            } catch (IllegalArgumentException | EOFException malformed) {
                throw new IOException("Audit store contains an invalid or truncated record", malformed);
            }
            if (input.read() != -1) {
                throw new IOException("Audit store contains trailing data");
            }
            return List.copyOf(records);
        }
    }

    /** Adds one immutable audit event using atomic replacement. */
    public synchronized void append(AuditRecord record) throws IOException {
        Objects.requireNonNull(record, "record");
        Path parent = file.getParent();
        rejectUnsafePath(file);
        Files.createDirectories(parent);
        rejectUnsafePath(file);
        Path lockPath = parent.resolve(file.getFileName() + ".lock");
        rejectUnsafePath(lockPath);
        try (FileChannel lockChannel = FileChannel.open(lockPath,
                StandardOpenOption.CREATE, StandardOpenOption.WRITE, LinkOption.NOFOLLOW_LINKS)) {
            FileLock lock;
            try {
                lock = lockChannel.tryLock();
            } catch (OverlappingFileLockException busy) {
                throw new IOException("Another setup audit writer is active", busy);
            }
            if (lock == null) throw new IOException("Another setup audit writer is active");
            try (lock) {
                List<AuditRecord> records = new ArrayList<>(load());
                records.add(record);
                if (records.size() > MAX_RECORDS) {
                    records = new ArrayList<>(records.subList(records.size() - MAX_RECORDS, records.size()));
                }

                Path temporary = Files.createTempFile(parent, file.getFileName().toString(), ".tmp");
                boolean moved = false;
                try {
                    try (FileOutputStream stream = new FileOutputStream(temporary.toFile());
                         DataOutputStream output = new DataOutputStream(new BufferedOutputStream(stream))) {
                        output.writeInt(MAGIC);
                        output.writeInt(VERSION);
                        output.writeInt(records.size());
                        for (AuditRecord item : records) {
                            output.writeLong(item.timestampEpochMillis());
                            output.writeUTF(item.outcome().name());
                            output.writeUTF(item.ownerId());
                            output.writeUTF(item.planFingerprint());
                            output.writeUTF(item.snapshotFingerprint());
                            output.writeUTF(item.backupFileName());
                            output.writeUTF(item.detail());
                        }
                        output.flush();
                        stream.getFD().sync();
                    }
                    if (Files.size(temporary) > MAX_FILE_BYTES) {
                        throw new IOException("Audit store size limit exceeded");
                    }
                    try {
                        Files.move(temporary, file, StandardCopyOption.ATOMIC_MOVE,
                                StandardCopyOption.REPLACE_EXISTING);
                    } catch (AtomicMoveNotSupportedException unsupported) {
                        throw new IOException("Atomic audit-store replacement is not supported", unsupported);
                    }
                    moved = true;
                } finally {
                    if (!moved) Files.deleteIfExists(temporary);
                }
            }
        } catch (UnsupportedOperationException unsupported) {
            throw new IOException("Filesystem does not support safe audit-store operations", unsupported);
        }
    }

    private void rejectUnsafePath(Path candidate) throws IOException {
        Path current = candidate.getRoot();
        for (Path part : candidate.toAbsolutePath().normalize()) {
            current = current.resolve(part);
            if (Files.exists(current, LinkOption.NOFOLLOW_LINKS) && Files.isSymbolicLink(current)) {
                throw new IOException("Symbolic links are not allowed in audit-store paths");
            }
        }
    }

    public Path file() {
        return file;
    }

    public enum Outcome {
        PREPARED, APPLIED, ROLLED_BACK, FAILED, RECOVERY_FAILED
    }

    public record AuditRecord(long timestampEpochMillis, Outcome outcome, String ownerId,
                              String planFingerprint, String snapshotFingerprint,
                              String backupFileName, String detail) {
        public AuditRecord {
            if (timestampEpochMillis <= 0) {
                throw new IllegalArgumentException("Audit timestamp must be positive");
            }
            outcome = Objects.requireNonNull(outcome, "outcome");
            ownerId = requireText(ownerId, "ownerId");
            planFingerprint = requireFingerprint(planFingerprint, "planFingerprint");
            snapshotFingerprint = requireFingerprint(snapshotFingerprint, "snapshotFingerprint");
            backupFileName = boundedText(backupFileName, "backupFileName");
            detail = boundedText(detail, "detail");
        }

        private static String requireText(String value, String name) {
            String checked = boundedText(value, name);
            if (checked.isBlank()) throw new IllegalArgumentException(name + " must not be blank");
            return checked;
        }

        private static String requireFingerprint(String value, String name) {
            String checked = requireText(value, name);
            if (!checked.matches("[a-f0-9]{64}")) {
                throw new IllegalArgumentException(name + " must be a lowercase SHA-256 fingerprint");
            }
            return checked;
        }

        private static String boundedText(String value, String name) {
            Objects.requireNonNull(value, name);
            if (value.length() > MAX_TEXT_LENGTH) {
                throw new IllegalArgumentException(name + " exceeds " + MAX_TEXT_LENGTH + " characters");
            }
            return value;
        }
    }
}
