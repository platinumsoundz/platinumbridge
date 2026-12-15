package com.platinum.core.setup;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Last read-only authorization/evidence check before a future durable setup
 * write. The caller must freshly capture the live file immediately before
 * invoking this gate, using a parser that derives the snapshot from those
 * exact captured bytes.
 *
 * This class does not create backups, mutate configuration, save files,
 * reload Bukkit, or issue a durable/executable write token.
 */
public final class ServerSetupFinalExecutionGate {
    private ServerSetupFinalExecutionGate() {
    }

    public record Result(
            boolean ready,
            List<String> blockers,
            String ownerId,
            String planFingerprint,
            String snapshotFingerprint,
            String sourceSha256,
            String backupFileName,
            String backupSha256) {
        public Result {
            blockers = List.copyOf(Objects.requireNonNull(blockers, "blockers"));
            ownerId = Objects.requireNonNull(ownerId, "ownerId");
            planFingerprint = Objects.requireNonNull(planFingerprint, "planFingerprint");
            snapshotFingerprint = Objects.requireNonNull(snapshotFingerprint, "snapshotFingerprint");
            sourceSha256 = Objects.requireNonNull(sourceSha256, "sourceSha256");
            backupFileName = Objects.requireNonNull(backupFileName, "backupFileName");
            backupSha256 = Objects.requireNonNull(backupSha256, "backupSha256");
            if (ready != blockers.isEmpty()) {
                throw new IllegalArgumentException("Ready state must agree with the blocker list");
            }
        }
    }

    /**
     * Compares the original approved capture with a fresh capture, rechecks
     * individual approvals and proves the verified backup contains the exact
     * original bytes. All inputs are evidence only; nothing is changed.
     */
    public static Result check(
            ServerSetupOwnerIdentity authenticatedOwner,
            ServerSetupPlan approvedPlan,
            ServerSetupApprovalSet approvals,
            ServerSetupConfigCapture.Capture<ServerSetupSnapshot> approvedCapture,
            ServerSetupConfigCapture.Capture<ServerSetupSnapshot> freshCapture,
            ServerSetupConfigBackupStore backupStore,
            Path backupFile,
            long nowEpochMillis) {
        Objects.requireNonNull(authenticatedOwner, "authenticatedOwner");
        Objects.requireNonNull(approvedPlan, "approvedPlan");
        Objects.requireNonNull(approvals, "approvals");
        Objects.requireNonNull(approvedCapture, "approvedCapture");
        Objects.requireNonNull(freshCapture, "freshCapture");
        Objects.requireNonNull(backupStore, "backupStore");
        Objects.requireNonNull(backupFile, "backupFile");
        if (nowEpochMillis <= 0) throw new IllegalArgumentException("Review time must be positive");

        List<String> blockers = new ArrayList<>();
        ServerSetupSnapshot approvedSnapshot = approvedCapture.snapshot();
        ServerSetupSnapshot freshSnapshot = freshCapture.snapshot();

        if (!approvedCaptureMatchesSnapshot(approvedCapture)
                || !approvedCaptureMatchesSnapshot(freshCapture)) {
            blockers.add("A captured snapshot fingerprint does not match its parsed snapshot.");
        }
        if (!sameCapture(approvedCapture, freshCapture)) {
            blockers.add("Live configuration bytes, file identity, metadata or parsed snapshot changed after approval.");
        }
        if (!approvedCapture.sourcePath().equals(freshCapture.sourcePath())) {
            blockers.add("Fresh configuration capture came from a different source path.");
        }

        ServerSetupPlanReadiness.ReadinessResult readiness = ServerSetupPlanReadiness.check(
                approvedPlan, freshSnapshot, approvals, authenticatedOwner.ownerId(),
                nowEpochMillis, ServerSetupPlanReadiness.APPROVAL_VALIDITY_MILLIS);
        blockers.addAll(readiness.blockers());

        String backupName = backupFile.getFileName() == null ? "" : backupFile.getFileName().toString();
        String backupDigest = "";
        try {
            Path expectedSource = freshCapture.sourcePath().toAbsolutePath().normalize();
            if (!Files.isRegularFile(expectedSource, java.nio.file.LinkOption.NOFOLLOW_LINKS)
                    || Files.isSymbolicLink(expectedSource)) {
                blockers.add("Live configuration is missing or is not a regular non-symbolic-link file.");
            }
            ServerSetupConfigBackupStore.Backup backup = backupStore.readVerified(backupFile);
            backupDigest = backup.sha256();
            if (!backup.sourceFileName().equals(expectedSource.getFileName().toString())) {
                blockers.add("Backup identifies a different source configuration file.");
            }
            if (!backup.sha256().equals(approvedCapture.sourceSha256())
                    || !MessageDigest.isEqual(backup.content(), approvedCapture.sourceBytes())) {
                blockers.add("Verified backup does not contain the exact approved original configuration bytes.");
            }
        } catch (IOException | RuntimeException failure) {
            blockers.add("Configuration backup could not be verified: " + failure.getMessage());
        }

        return new Result(blockers.isEmpty(), blockers, authenticatedOwner.ownerId(),
                approvedPlan.previewFingerprint(), freshSnapshot.snapshotFingerprint(),
                freshCapture.sourceSha256(), backupName, backupDigest);
    }

    private static boolean approvedCaptureMatchesSnapshot(
            ServerSetupConfigCapture.Capture<ServerSetupSnapshot> capture) {
        return capture.snapshotSha256().equals(capture.snapshot().snapshotFingerprint());
    }

    private static boolean sameCapture(
            ServerSetupConfigCapture.Capture<ServerSetupSnapshot> approved,
            ServerSetupConfigCapture.Capture<ServerSetupSnapshot> fresh) {
        return approved.sourcePath().equals(fresh.sourcePath())
                && approved.fileIdentity().equals(fresh.fileIdentity())
                && approved.sourceSize() == fresh.sourceSize()
                && approved.sourceModifiedAtEpochMillis() == fresh.sourceModifiedAtEpochMillis()
                && approved.sourceSha256().equals(fresh.sourceSha256())
                && approved.snapshotSha256().equals(fresh.snapshotSha256())
                && approved.snapshot().snapshotFingerprint().equals(fresh.snapshot().snapshotFingerprint())
                && MessageDigest.isEqual(approved.sourceBytes(), fresh.sourceBytes());
    }
}
