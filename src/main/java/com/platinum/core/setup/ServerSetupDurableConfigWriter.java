package com.platinum.core.setup;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.channels.OverlappingFileLockException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Objects;

/**
 * Bounded, same-directory, atomic durable save for an already-approved setup
 * candidate. This class does not reload Bukkit or perform rollback.
 *
 * Callers must serialize an isolated candidate produced by
 * ServerSetupConfigurationWriter and provide a parser that parses only the
 * supplied bytes. A persistent sibling lock coordinates cooperating writers;
 * source identity and bytes are rechecked while that lock is held.
 */
public final class ServerSetupDurableConfigWriter {
    private ServerSetupDurableConfigWriter() {
    }

    @FunctionalInterface
    public interface SnapshotParser {
        ServerSetupSnapshot parse(byte[] exactBytes) throws Exception;
    }

    public record SaveResult(
            Path configFile,
            String ownerId,
            String planFingerprint,
            String previousSha256,
            String writtenSha256,
            String writtenSnapshotFingerprint,
            long writtenBytes) {
        public SaveResult {
            configFile = Objects.requireNonNull(configFile, "configFile");
            ownerId = Objects.requireNonNull(ownerId, "ownerId");
            planFingerprint = requireDigest(planFingerprint, "planFingerprint");
            previousSha256 = requireDigest(previousSha256, "previousSha256");
            writtenSha256 = requireDigest(writtenSha256, "writtenSha256");
            writtenSnapshotFingerprint = requireDigest(
                    writtenSnapshotFingerprint, "writtenSnapshotFingerprint");
            if (writtenBytes <= 0 || writtenBytes > ServerSetupConfigCapture.MAX_CONFIG_BYTES) {
                throw new IllegalArgumentException("Written configuration size is invalid");
            }
        }
    }

    /**
     * Atomically replaces the captured config only after validating the
     * prepared write, final gate evidence, candidate bytes and unchanged
     * original file. Atomic replacement unsupported => no fallback/write.
     */
    public static SaveResult save(
            ServerSetupConfigCapture.Capture<ServerSetupSnapshot> originalCapture,
            ServerSetupFinalExecutionGate.Result finalGate,
            ServerSetupConfigurationWriter.PreparedWrite prepared,
            ServerSetupConfigBackupStore backupStore,
            Path verifiedBackupFile,
            byte[] serializedCandidate,
            SnapshotParser parser,
            long nowEpochMillis) throws IOException {
        Objects.requireNonNull(originalCapture, "originalCapture");
        Objects.requireNonNull(finalGate, "finalGate");
        Objects.requireNonNull(prepared, "prepared");
        Objects.requireNonNull(backupStore, "backupStore");
        Objects.requireNonNull(verifiedBackupFile, "verifiedBackupFile");
        Objects.requireNonNull(serializedCandidate, "serializedCandidate");
        Objects.requireNonNull(parser, "parser");
        if (nowEpochMillis <= 0) throw new IllegalArgumentException("Save time must be positive");
        if (serializedCandidate.length == 0
                || serializedCandidate.length > ServerSetupConfigCapture.MAX_CONFIG_BYTES) {
            throw new IOException("Serialized setup candidate is empty or exceeds the 8 MiB limit");
        }
        if (!finalGate.ready()
                || !finalGate.ownerId().equals(prepared.ownerId())
                || !finalGate.planFingerprint().equals(prepared.planFingerprint())
                || !finalGate.snapshotFingerprint().equals(prepared.snapshotFingerprint())
                || !finalGate.sourceSha256().equals(originalCapture.sourceSha256())
                || !originalCapture.snapshotSha256().equals(finalGate.snapshotFingerprint())) {
            throw new IOException("Final execution gate evidence does not match the prepared setup write");
        }
        ServerSetupConfigBackupStore.Backup verifiedBackup = backupStore.readVerified(verifiedBackupFile);
        if (!verifiedBackup.sourceFileName().equals(originalCapture.sourcePath().getFileName().toString())
                || !verifiedBackup.sha256().equals(originalCapture.sourceSha256())
                || !MessageDigest.isEqual(verifiedBackup.content(), originalCapture.sourceBytes())
                || !verifiedBackupFile.getFileName().toString().equals(finalGate.backupFileName())
                || !verifiedBackup.sha256().equals(finalGate.backupSha256())) {
            throw new IOException("Verified backup no longer matches the exact approved original configuration");
        }
        if (nowEpochMillis < prepared.preparedAtEpochMillis()
                || nowEpochMillis - prepared.preparedAtEpochMillis()
                        > ServerSetupPlanReadiness.APPROVAL_VALIDITY_MILLIS) {
            throw new IOException("Prepared setup write has expired or is future-dated");
        }

        Path target = originalCapture.sourcePath().toAbsolutePath().normalize();
        Path parent = target.getParent();
        if (parent == null || !Files.isDirectory(parent, LinkOption.NOFOLLOW_LINKS)) {
            throw new IOException("Configuration parent directory is missing or unsafe");
        }
        rejectSymlinkComponents(target);
        Path lockPath = parent.resolve(target.getFileName() + ".platinumbridge-setup.lock");
        rejectSymlinkComponents(lockPath);
        Path temporary = null;

        try (FileChannel lockChannel = FileChannel.open(lockPath,
                StandardOpenOption.CREATE, StandardOpenOption.WRITE, LinkOption.NOFOLLOW_LINKS)) {
            FileLock lock;
            try {
                lock = lockChannel.tryLock();
            } catch (OverlappingFileLockException busy) {
                throw new IOException("Another setup save is already in progress", busy);
            }
            if (lock == null) throw new IOException("Another setup save is already in progress");
            try (lock) {
                ServerSetupSnapshot candidateSnapshot = parseSnapshot(parser, serializedCandidate);
                ServerSetupSnapshot expected = prepared.expectedResultSnapshot();
                if (!candidateSnapshot.snapshotFingerprint().equals(expected.snapshotFingerprint())) {
                    throw new IOException("Serialized candidate does not contain exactly the approved setup result");
                }

                temporary = Files.createTempFile(parent, ".platinumbridge-setup-", ".tmp");
                try (FileChannel output = FileChannel.open(temporary,
                        StandardOpenOption.WRITE, StandardOpenOption.TRUNCATE_EXISTING,
                        LinkOption.NOFOLLOW_LINKS)) {
                    ByteBuffer bytes = ByteBuffer.wrap(serializedCandidate);
                    while (bytes.hasRemaining()) output.write(bytes);
                    output.force(true);
                }

                byte[] stagedBytes = Files.readAllBytes(temporary);
                if (!MessageDigest.isEqual(serializedCandidate, stagedBytes)
                        || !sha256(stagedBytes).equals(sha256(serializedCandidate))) {
                    throw new IOException("Temporary configuration candidate failed byte verification");
                }
                ServerSetupSnapshot stagedSnapshot = parseSnapshot(parser, stagedBytes);
                if (!stagedSnapshot.snapshotFingerprint().equals(expected.snapshotFingerprint())) {
                    throw new IOException("Temporary configuration candidate failed snapshot verification");
                }

                ServerSetupConfigCapture.Capture<ServerSetupSnapshot> latest =
                        ServerSetupConfigCapture.capture(target,
                                bytes -> parser.parse(bytes),
                                ServerSetupSnapshot::snapshotFingerprint);
                if (!sameOriginal(originalCapture, latest)) {
                    throw new IOException("Live configuration changed after approval; refusing atomic replacement");
                }

                try {
                    Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE,
                            StandardCopyOption.REPLACE_EXISTING);
                } catch (AtomicMoveNotSupportedException unsupported) {
                    throw new IOException("Atomic configuration replacement is unavailable; no fallback was attempted",
                            unsupported);
                }
                temporary = null;

                return new SaveResult(target, prepared.ownerId(), prepared.planFingerprint(),
                        originalCapture.sourceSha256(), sha256(serializedCandidate),
                        stagedSnapshot.snapshotFingerprint(), serializedCandidate.length);
            }
        } catch (UnsupportedOperationException unsupported) {
            throw new IOException("Filesystem does not support the required safe setup-save operation", unsupported);
        } finally {
            if (temporary != null) Files.deleteIfExists(temporary);
        }
    }

    private static ServerSetupSnapshot parseSnapshot(SnapshotParser parser, byte[] bytes)
            throws IOException {
        try {
            return Objects.requireNonNull(parser.parse(bytes.clone()), "parsed setup snapshot");
        } catch (Exception invalid) {
            throw new IOException("Could not parse the exact serialized configuration candidate", invalid);
        }
    }

    private static boolean sameOriginal(
            ServerSetupConfigCapture.Capture<ServerSetupSnapshot> expected,
            ServerSetupConfigCapture.Capture<ServerSetupSnapshot> actual) {
        return expected.sourcePath().equals(actual.sourcePath())
                && expected.fileIdentity().equals(actual.fileIdentity())
                && expected.sourceSize() == actual.sourceSize()
                && expected.sourceModifiedAtEpochMillis() == actual.sourceModifiedAtEpochMillis()
                && expected.sourceSha256().equals(actual.sourceSha256())
                && expected.snapshotSha256().equals(actual.snapshotSha256())
                && expected.snapshot().snapshotFingerprint().equals(actual.snapshot().snapshotFingerprint())
                && MessageDigest.isEqual(expected.sourceBytes(), actual.sourceBytes());
    }

    private static void rejectSymlinkComponents(Path path) throws IOException {
        Path current = path.getRoot();
        if (current == null) throw new IOException("Setup save path must be absolute");
        for (Path part : path) {
            current = current.resolve(part);
            if (Files.exists(current, LinkOption.NOFOLLOW_LINKS) && Files.isSymbolicLink(current)) {
                throw new IOException("Symbolic links are not allowed in setup save paths");
            }
        }
    }

    private static String sha256(byte[] bytes) throws IOException {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException impossible) {
            throw new IOException("SHA-256 is unavailable", impossible);
        }
    }

    private static String requireDigest(String value, String name) {
        Objects.requireNonNull(value, name);
        if (!value.matches("[a-f0-9]{64}")) {
            throw new IllegalArgumentException(name + " must be a lowercase SHA-256 digest");
        }
        return value;
    }
}
