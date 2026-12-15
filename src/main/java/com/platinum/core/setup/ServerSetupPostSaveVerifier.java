package com.platinum.core.setup;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Verifies the durable setup save after replacement, then delegates the
 * platform-specific reload and checks the resulting runtime snapshot.
 *
 * This class deliberately does not call JavaPlugin.reloadConfig() itself:
 * the caller must supply a reload action that is safe for the settings being
 * changed and a reader of the active runtime configuration.
 */
public final class ServerSetupPostSaveVerifier {
    private ServerSetupPostSaveVerifier() {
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

    public record VerificationResult(
            boolean persistedVerified,
            boolean reloadAttempted,
            boolean reloadSucceeded,
            boolean runtimeVerified,
            boolean recoveryRequired,
            String persistedSha256,
            String runtimeSnapshotFingerprint,
            List<String> blockers) {
        public VerificationResult {
            persistedSha256 = Objects.requireNonNull(persistedSha256, "persistedSha256");
            runtimeSnapshotFingerprint = Objects.requireNonNull(
                    runtimeSnapshotFingerprint, "runtimeSnapshotFingerprint");
            blockers = List.copyOf(Objects.requireNonNull(blockers, "blockers"));
            if (reloadSucceeded && !reloadAttempted) {
                throw new IllegalArgumentException("Reload cannot succeed unless it was attempted");
            }
            if (runtimeVerified && (!reloadSucceeded || !persistedVerified)) {
                throw new IllegalArgumentException("Runtime cannot verify before persistence and reload succeed");
            }
            boolean incompleteAfterSave = !persistedVerified
                    || (reloadAttempted && !reloadSucceeded)
                    || (reloadSucceeded && !runtimeVerified);
            if (recoveryRequired != incompleteAfterSave) {
                throw new IllegalArgumentException("Recovery-required state must match post-save verification outcome");
            }
            if (recoveryRequired == blockers.isEmpty()) {
                throw new IllegalArgumentException("Incomplete verification needs blockers; success must have none");
            }
        }

        public boolean fullyVerified() {
            return persistedVerified && reloadSucceeded && runtimeVerified && !recoveryRequired;
        }
    }

    /**
     * Verifies the saved file by capturing and parsing the exact persisted
     * bytes, invokes the caller's reload action, then compares the active
     * runtime snapshot with the exact expected saved snapshot.
     *
     * The caller must invoke this on the appropriate server thread when the
     * reload action touches Bukkit/Paper state. A failure after the durable
     * save always returns recoveryRequired=true; this method never rolls back.
     */
    public static VerificationResult verify(
            ServerSetupDurableConfigWriter.SaveResult saveResult,
            SnapshotParser parser,
            ReloadAction reloadAction,
            RuntimeSnapshotReader runtimeReader) {
        Objects.requireNonNull(saveResult, "saveResult");
        Objects.requireNonNull(parser, "parser");
        Objects.requireNonNull(reloadAction, "reloadAction");
        Objects.requireNonNull(runtimeReader, "runtimeReader");

        List<String> blockers = new ArrayList<>();
        ServerSetupConfigCapture.Capture<ServerSetupSnapshot> persisted;
        try {
            persisted = ServerSetupConfigCapture.capture(
                    saveResult.configFile(),
                    bytes -> parser.parse(bytes),
                    ServerSetupSnapshot::snapshotFingerprint);
        } catch (IOException | RuntimeException failure) {
            blockers.add("Persisted configuration could not be safely captured and parsed: "
                    + safeMessage(failure));
            return failed(false, false, false, "", "", blockers);
        }

        String persistedDigest = persisted.sourceSha256();
        if (persisted.sourceSize() != saveResult.writtenBytes()
                || !persistedDigest.equals(saveResult.writtenSha256())
                || !persisted.snapshotSha256().equals(saveResult.writtenSnapshotFingerprint())) {
            blockers.add("Persisted bytes or parsed setup snapshot do not match the durable save result.");
            return failed(false, false, false, persistedDigest, "", blockers);
        }

        try {
            reloadAction.reload();
        } catch (Exception | LinkageError failure) {
            blockers.add("Configuration reload failed after the durable save: " + safeMessage(failure));
            return failed(true, true, false, persistedDigest, "", blockers);
        }

        ServerSetupSnapshot runtime;
        try {
            runtime = Objects.requireNonNull(runtimeReader.read(), "runtime snapshot");
        } catch (Exception | LinkageError failure) {
            blockers.add("Runtime configuration could not be read after reload: " + safeMessage(failure));
            return failed(true, true, true, persistedDigest, "", blockers);
        }

        String runtimeFingerprint = runtime.snapshotFingerprint();
        if (!runtimeFingerprint.equals(saveResult.writtenSnapshotFingerprint())) {
            blockers.add("Reload completed, but the active runtime setup snapshot differs from the saved result.");
            return failed(true, true, true, persistedDigest, runtimeFingerprint, blockers);
        }

        return new VerificationResult(true, true, true, true, false,
                persistedDigest, runtimeFingerprint, List.of());
    }

    private static VerificationResult failed(
            boolean persistedVerified,
            boolean reloadAttempted,
            boolean reloadSucceeded,
            String persistedDigest,
            String runtimeFingerprint,
            List<String> blockers) {
        return new VerificationResult(persistedVerified, reloadAttempted, reloadSucceeded,
                false, true, persistedDigest, runtimeFingerprint, blockers);
    }

    private static String safeMessage(Throwable failure) {
        String message = failure.getMessage();
        if (message == null || message.isBlank()) return failure.getClass().getSimpleName();
        String flattened = message.replace('\n', ' ').replace('\r', ' ');
        return flattened.length() <= 240 ? flattened : flattened.substring(0, 240);
    }
}
