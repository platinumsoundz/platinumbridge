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
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;

/**
 * Restores the exact original configuration after an unsuccessful durable
 * setup save, then verifies the restored file and caller-reloaded runtime.
 *
 * This is an explicit recovery primitive, not an automatic command or
 * lifecycle integration. The caller must run Bukkit/Paper reload and runtime
 * inspection on the appropriate server thread.
 */
public final class ServerSetupRollbackRecovery {
    private ServerSetupRollbackRecovery() {
    }

    @FunctionalInterface
    public interface SnapshotParser {
        ServerSetupSnapshot parse(byte[] exactBytes) throws Exception;
    }

    @FunctionalInterface
    public interface ReloadAction {
        void reload() throws Exception;
    }

    @FunctionalInterface
    public interface RuntimeSnapshotReader {
        ServerSetupSnapshot read() throws Exception;
    }

    public record RecoveryResult(
            boolean backupVerified,
            boolean liveSaveMatched,
            boolean restoreAttempted,
            boolean fileRestored,
            boolean restoredFileVerified,
            boolean reloadAttempted,
            boolean reloadSucceeded,
            boolean runtimeVerified,
            boolean recoveryFailed,
            String restoredSha256,
            String runtimeSnapshotFingerprint,
            List<String> blockers) {
        public RecoveryResult {
            restoredSha256 = Objects.requireNonNull(restoredSha256, "restoredSha256");
            runtimeSnapshotFingerprint = Objects.requireNonNull(
                    runtimeSnapshotFingerprint, "runtimeSnapshotFingerprint");
            blockers = List.copyOf(Objects.requireNonNull(blockers, "blockers"));
            if (fileRestored && !restoreAttempted) {
                throw new IllegalArgumentException("A restore cannot complete unless it was attempted");
            }
            if (restoredFileVerified && !fileRestored) {
                throw new IllegalArgumentException("Restored file cannot verify before restoration");
            }
            if (reloadAttempted && !restoredFileVerified) {
                throw new IllegalArgumentException("Reload cannot begin before restored-file verification");
            }
            if (reloadSucceeded && !reloadAttempted) {
                throw new IllegalArgumentException("Reload cannot succeed unless it was attempted");
            }
            if (runtimeVerified && !reloadSucceeded) {
                throw new IllegalArgumentException("Runtime cannot verify before reload succeeds");
            }
            boolean complete = backupVerified && liveSaveMatched && restoredFileVerified
                    && reloadSucceeded && runtimeVerified;
            if (recoveryFailed == complete) {
                throw new IllegalArgumentException("Recovery-failed state must reflect incomplete recovery");
            }
            if (recoveryFailed == blockers.isEmpty()) {
                throw new IllegalArgumentException("Failed recovery needs blockers; successful recovery must have none");
            }
        }

        public boolean fullyRecovered() {
            return backupVerified && liveSaveMatched && fileRestored && restoredFileVerified
                    && reloadSucceeded && runtimeVerified && !recoveryFailed;
        }
    }

    /**
     * Restores the verified backup only if the live file still exactly matches
     * the failed save result. The replacement is same-directory and atomic;
     * unsupported atomic replacement fails closed.
     *
     * The expected original snapshot fingerprint must come from the original
     * exact capture/transaction evidence, not from the backup being restored.
     */
    public static RecoveryResult recover(
            ServerSetupDurableConfigWriter.SaveResult failedSave,
            ServerSetupConfigBackupStore backupStore,
            Path backupFile,
            String expectedBackupSha256,
            String expectedOriginalSnapshotFingerprint,
            SnapshotParser parser,
            ReloadAction reloadAction,
            RuntimeSnapshotReader runtimeReader) {
        Objects.requireNonNull(failedSave, "failedSave");
        Objects.requireNonNull(backupStore, "backupStore");
        Objects.requireNonNull(backupFile, "backupFile");
        requireDigest(expectedBackupSha256, "expectedBackupSha256");
        requireDigest(expectedOriginalSnapshotFingerprint, "expectedOriginalSnapshotFingerprint");
        Objects.requireNonNull(parser, "parser");
        Objects.requireNonNull(reloadAction, "reloadAction");
        Objects.requireNonNull(runtimeReader, "runtimeReader");

        List<String> blockers = new ArrayList<>();
        Path target = failedSave.configFile().toAbsolutePath().normalize();
        byte[] originalBytes;
        try {
            ServerSetupConfigBackupStore.Backup backup = backupStore.readVerified(backupFile);
            if (!backup.sourceFileName().equals(target.getFileName().toString())
                    || !backup.sha256().equals(expectedBackupSha256)
                    || !backup.sha256().equals(failedSave.previousSha256())) {
                throw new IOException("Backup does not match the original configuration evidence");
            }
            originalBytes = backup.content();
            if (!sha256(originalBytes).equals(failedSave.previousSha256())) {
                throw new IOException("Original backup bytes do not match the pre-save digest");
            }
        } catch (IOException | RuntimeException failure) {
            blockers.add("Original backup could not be independently verified: " + safeMessage(failure));
            return failed(false, false, false, false, false, false, false, "", "", blockers);
        }

        Path parent = target.getParent();
        if (parent == null || !Files.isDirectory(parent, LinkOption.NOFOLLOW_LINKS)) {
            blockers.add("Configuration parent directory is missing or unsafe.");
            return failed(true, false, false, false, false, false, false, "", "", blockers);
        }

        Path lockPath = parent.resolve(target.getFileName() + ".platinumbridge-setup.lock");
        Path temporary = null;
        boolean liveSaveMatched = false;
        boolean restoreAttempted = false;
        boolean fileRestored = false;
        boolean restoredFileVerified = false;
        boolean reloadAttempted = false;
        boolean reloadSucceeded = false;
        boolean runtimeVerified = false;
        String restoredDigest = "";
        String runtimeFingerprint = "";

        try {
            rejectSymlinkComponents(target);
            rejectSymlinkComponents(lockPath);
            try (FileChannel lockChannel = FileChannel.open(lockPath,
                    StandardOpenOption.CREATE, StandardOpenOption.WRITE, LinkOption.NOFOLLOW_LINKS)) {
                FileLock lock;
                try {
                    lock = lockChannel.tryLock();
                } catch (OverlappingFileLockException busy) {
                    throw new IOException("Another setup save or recovery is already in progress", busy);
                }
                if (lock == null) {
                    throw new IOException("Another setup save or recovery is already in progress");
                }
                try (lock) {
                    ServerSetupConfigCapture.Capture<ServerSetupSnapshot> current =
                            ServerSetupConfigCapture.capture(target,
                                    bytes -> parser.parse(bytes),
                                    ServerSetupSnapshot::snapshotFingerprint);
                    if (!current.sourceSha256().equals(failedSave.writtenSha256())
                            || current.sourceSize() != failedSave.writtenBytes()) {
                        throw new IOException("Live configuration no longer matches the failed save; refusing to overwrite external changes");
                    }

                    liveSaveMatched = true;
                    temporary = Files.createTempFile(parent, ".platinumbridge-rollback-", ".tmp");
                    try (FileChannel output = FileChannel.open(temporary,
                            StandardOpenOption.WRITE, StandardOpenOption.TRUNCATE_EXISTING,
                            LinkOption.NOFOLLOW_LINKS)) {
                        ByteBuffer bytes = ByteBuffer.wrap(originalBytes);
                        while (bytes.hasRemaining()) output.write(bytes);
                        output.force(true);
                    }
                    byte[] staged = Files.readAllBytes(temporary);
                    if (!MessageDigest.isEqual(originalBytes, staged)
                            || !sha256(staged).equals(expectedBackupSha256)) {
                        throw new IOException("Staged rollback file failed exact-byte verification");
                    }
                    ServerSetupSnapshot stagedSnapshot = parseSnapshot(parser, staged);
                    if (!stagedSnapshot.snapshotFingerprint().equals(expectedOriginalSnapshotFingerprint)) {
                        throw new IOException("Backup snapshot does not match the original transaction snapshot");
                    }

                    // Recheck the target immediately before the atomic replacement.
                    ServerSetupConfigCapture.Capture<ServerSetupSnapshot> latest =
                            ServerSetupConfigCapture.capture(target,
                                    bytes -> parser.parse(bytes),
                                    ServerSetupSnapshot::snapshotFingerprint);
                    if (!latest.sourceSha256().equals(failedSave.writtenSha256())
                            || latest.sourceSize() != failedSave.writtenBytes()
                            || !MessageDigest.isEqual(latest.sourceBytes(), current.sourceBytes())) {
                        throw new IOException("Live configuration changed during recovery preparation; refusing replacement");
                    }

                    restoreAttempted = true;
                    try {
                        Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE,
                                StandardCopyOption.REPLACE_EXISTING);
                    } catch (AtomicMoveNotSupportedException unsupported) {
                        throw new IOException("Atomic rollback replacement is unavailable; no fallback was attempted",
                                unsupported);
                    }
                    temporary = null;
                    fileRestored = true;
                }
            }

            ServerSetupConfigCapture.Capture<ServerSetupSnapshot> restored =
                    ServerSetupConfigCapture.capture(target,
                            bytes -> parser.parse(bytes),
                            ServerSetupSnapshot::snapshotFingerprint);
            restoredDigest = restored.sourceSha256();
            if (!restoredDigest.equals(failedSave.previousSha256())
                    || !restored.snapshotSha256().equals(expectedOriginalSnapshotFingerprint)
                    || !MessageDigest.isEqual(restored.sourceBytes(), originalBytes)) {
                throw new IOException("Restored configuration failed exact-byte or original-snapshot verification");
            }
            restoredFileVerified = true;

            reloadAttempted = true;
            try {
                reloadAction.reload();
            } catch (Exception | LinkageError reloadFailure) {
                throw new IOException("Original configuration was restored, but reload failed: "
                        + safeMessage(reloadFailure), reloadFailure);
            }
            reloadSucceeded = true;

            ServerSetupSnapshot runtime;
            try {
                runtime = Objects.requireNonNull(runtimeReader.read(), "runtime snapshot");
            } catch (Exception runtimeFailure) {
                throw new IOException("Restored configuration was reloaded, but runtime state could not be read: "
                        + safeMessage(runtimeFailure), runtimeFailure);
            }
            runtimeFingerprint = runtime.snapshotFingerprint();
            if (!runtimeFingerprint.equals(expectedOriginalSnapshotFingerprint)) {
                throw new IOException("Reload completed, but runtime snapshot does not match the original configuration");
            }
            runtimeVerified = true;
        } catch (IOException | RuntimeException | LinkageError failure) {
            blockers.add(safeMessage(failure));
        } finally {
            if (temporary != null) {
                try {
                    Files.deleteIfExists(temporary);
                } catch (IOException cleanupFailure) {
                    blockers.add("Temporary recovery file could not be removed: " + safeMessage(cleanupFailure));
                }
            }
        }

        boolean recoveryFailed = !(backupVerifiedAndMatched(originalBytes, failedSave, expectedBackupSha256)
                && restoredFileVerified && reloadSucceeded && runtimeVerified);
        // liveSaveMatched is true only after the guarded current-file check passed.
        return new RecoveryResult(true, liveSaveMatched, restoreAttempted, fileRestored,
                restoredFileVerified, reloadAttempted, reloadSucceeded, runtimeVerified,
                recoveryFailed, restoredDigest, runtimeFingerprint, blockers);
    }

    private static boolean backupVerifiedAndMatched(
            byte[] bytes, ServerSetupDurableConfigWriter.SaveResult save, String expectedDigest) {
        return bytes != null && sha256Unchecked(bytes).equals(expectedDigest)
                && expectedDigest.equals(save.previousSha256());
    }

    private static RecoveryResult failed(
            boolean backupVerified,
            boolean liveSaveMatched,
            boolean restoreAttempted,
            boolean fileRestored,
            boolean restoredFileVerified,
            boolean reloadAttempted,
            boolean reloadSucceeded,
            String restoredDigest,
            String runtimeFingerprint,
            List<String> blockers) {
        return new RecoveryResult(backupVerified, liveSaveMatched, restoreAttempted,
                fileRestored, restoredFileVerified, reloadAttempted, reloadSucceeded,
                false, true, restoredDigest, runtimeFingerprint, blockers);
    }

    private static ServerSetupSnapshot parseSnapshot(SnapshotParser parser, byte[] bytes)
            throws IOException {
        try {
            return Objects.requireNonNull(parser.parse(bytes.clone()), "parsed setup snapshot");
        } catch (Exception failure) {
            throw new IOException("Could not parse exact original backup bytes", failure);
        }
    }

    private static void rejectSymlinkComponents(Path path) throws IOException {
        Path current = path.getRoot();
        if (current == null) throw new IOException("Recovery path must be absolute");
        for (Path part : path) {
            current = current.resolve(part);
            if (Files.exists(current, LinkOption.NOFOLLOW_LINKS) && Files.isSymbolicLink(current)) {
                throw new IOException("Symbolic links are not allowed in recovery paths");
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

    private static String sha256Unchecked(byte[] bytes) {
        try {
            return sha256(bytes);
        } catch (IOException impossible) {
            throw new IllegalStateException(impossible);
        }
    }

    private static void requireDigest(String value, String name) {
        Objects.requireNonNull(value, name);
        if (!value.matches("[a-f0-9]{64}")) {
            throw new IllegalArgumentException(name + " must be a lowercase SHA-256 digest");
        }
    }

    private static String safeMessage(Throwable failure) {
        String message = failure.getMessage();
        if (message == null || message.isBlank()) return failure.getClass().getSimpleName();
        String flattened = message.replace('\n', ' ').replace('\r', ' ');
        return flattened.length() <= 240 ? flattened : flattened.substring(0, 240);
    }
}
