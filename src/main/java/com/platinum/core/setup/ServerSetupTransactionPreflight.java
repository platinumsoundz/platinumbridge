package com.platinum.core.setup;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;

/**
 * Read-only final transaction preflight.
 *
 * This gate proves that the current plan, snapshot, owner approvals and a
 * verified backup agree. It deliberately does not write configuration,
 * reload Bukkit, restore files or issue an executable apply token.
 */
public final class ServerSetupTransactionPreflight {
    private ServerSetupTransactionPreflight() {
    }

    public record Result(
            boolean ready,
            List<String> blockers,
            String planFingerprint,
            String snapshotFingerprint,
            String backupFileName,
            String backupSha256) {
        public Result {
            blockers = List.copyOf(Objects.requireNonNull(blockers, "blockers"));
            planFingerprint = Objects.requireNonNull(planFingerprint, "planFingerprint");
            snapshotFingerprint = Objects.requireNonNull(snapshotFingerprint, "snapshotFingerprint");
            backupFileName = Objects.requireNonNull(backupFileName, "backupFileName");
            backupSha256 = Objects.requireNonNull(backupSha256, "backupSha256");
            if (ready != blockers.isEmpty()) {
                throw new IllegalArgumentException("Ready state must agree with the blocker list");
            }
        }
    }

    /**
     * Checks all currently available safeguards without mutating the server.
     * The backup must already exist and pass its independent integrity check.
     */
    public static Result check(
            ServerSetupOwnerIdentity owner,
            ServerSetupPlan plan,
            ServerSetupSnapshot latestSnapshot,
            ServerSetupApprovalSet approvals,
            Path liveConfigFile,
            ServerSetupConfigBackupStore backupStore,
            Path backupFile,
            long nowEpochMillis) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(plan, "plan");
        Objects.requireNonNull(latestSnapshot, "latestSnapshot");
        Objects.requireNonNull(approvals, "approvals");
        Objects.requireNonNull(liveConfigFile, "liveConfigFile");
        Objects.requireNonNull(backupStore, "backupStore");
        Objects.requireNonNull(backupFile, "backupFile");
        if (nowEpochMillis <= 0) throw new IllegalArgumentException("Review time must be positive");

        java.util.ArrayList<String> blockers = new java.util.ArrayList<>();
        ServerSetupPlanReadiness.ReadinessResult readiness = ServerSetupPlanReadiness.check(
                plan, latestSnapshot, approvals, owner.ownerId(), nowEpochMillis,
                ServerSetupPlanReadiness.APPROVAL_VALIDITY_MILLIS);
        blockers.addAll(readiness.blockers());

        String backupName = backupFile.getFileName() == null ? "" : backupFile.getFileName().toString();
        String backupDigest = "";
        try {
            if (Files.isSymbolicLink(liveConfigFile)
                    || !Files.isRegularFile(liveConfigFile, java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
                blockers.add("Live configuration is missing or is not a regular file.");
            } else {
                ServerSetupConfigBackupStore.Backup backup = backupStore.readVerified(backupFile);
                if (!backup.sourceFileName().equals(liveConfigFile.getFileName().toString())) {
                    blockers.add("Verified backup does not identify the expected live configuration file.");
                }
                backupDigest = backup.sha256();
                if (backup.content().length == 0) {
                    blockers.add("Verified backup payload is empty.");
                }
            }
        } catch (IOException | RuntimeException failure) {
            blockers.add("Configuration backup could not be verified: " + failure.getMessage());
        }

        return new Result(blockers.isEmpty(), blockers, plan.previewFingerprint(),
                latestSnapshot.snapshotFingerprint(), backupName, backupDigest);
    }
}
