package com.platinum.core.setup;

import java.util.Objects;
import java.util.UUID;

/**
 * Immutable state-machine contract for a protected server-setup transaction.
 *
 * This class records permitted transaction progression only. It performs no
 * filesystem, Bukkit, configuration, reload or audit-store operations.
 */
public final class ServerSetupTransactionCoordinator {
    private ServerSetupTransactionCoordinator() {
    }

    public enum Phase {
        CAPTURED,
        BACKUP_VERIFIED,
        PREFLIGHTED,
        WRITE_ATTEMPTED,
        WRITE_NOT_APPLIED,
        RELOAD_ATTEMPTED,
        VERIFIED,
        ROLLBACK_ATTEMPTED,
        ROLLED_BACK,
        FAILED,
        RECOVERY_FAILED
    }

    public record State(
            UUID transactionId,
            Phase phase,
            long updatedAtEpochMillis,
            String ownerId,
            String planFingerprint,
            String snapshotFingerprint,
            String originalConfigSha256,
            String backupFileName,
            String backupSha256,
            String detail) {
        public State {
            transactionId = Objects.requireNonNull(transactionId, "transactionId");
            phase = Objects.requireNonNull(phase, "phase");
            ownerId = requireText(ownerId, "ownerId");
            planFingerprint = requireFingerprint(planFingerprint, "planFingerprint");
            snapshotFingerprint = requireFingerprint(snapshotFingerprint, "snapshotFingerprint");
            originalConfigSha256 = requireFingerprint(originalConfigSha256, "originalConfigSha256");
            backupFileName = Objects.requireNonNull(backupFileName, "backupFileName");
            backupSha256 = Objects.requireNonNull(backupSha256, "backupSha256");
            detail = Objects.requireNonNull(detail, "detail");
            if (updatedAtEpochMillis <= 0) {
                throw new IllegalArgumentException("Transaction timestamp must be positive");
            }
            if (backupFileName.length() > 255 || backupSha256.length() > 64 || detail.length() > 512) {
                throw new IllegalArgumentException("Transaction evidence exceeds its size limit");
            }
            if (backupSha256.isEmpty() != backupFileName.isEmpty()) {
                throw new IllegalArgumentException("Backup filename and digest must be supplied together");
            }
            if (!backupSha256.isEmpty() && !backupSha256.matches("[a-f0-9]{64}")) {
                throw new IllegalArgumentException("Backup digest must be a lowercase SHA-256 value");
            }
            if (requiresBackup(phase) && backupFileName.isBlank()) {
                throw new IllegalArgumentException("This transaction phase requires verified backup evidence");
            }
        }
    }

    /** Begins only after the caller has captured one exact config byte sequence and snapshot. */
    public static State begin(
            String ownerId,
            String planFingerprint,
            String snapshotFingerprint,
            String originalConfigSha256,
            long capturedAtEpochMillis) {
        return new State(UUID.randomUUID(), Phase.CAPTURED, capturedAtEpochMillis,
                ownerId, planFingerprint, snapshotFingerprint, originalConfigSha256,
                "", "", "Exact source capture recorded; no mutation has occurred.");
    }

    /**
     * Advances the state only through the permitted order. Backup evidence is
     * attached at BACKUP_VERIFIED and retained for every later state.
     */
    public static State advance(
            State current,
            Phase next,
            long timestampEpochMillis,
            String detail,
            String backupFileName,
            String backupSha256) {
        Objects.requireNonNull(current, "current");
        Objects.requireNonNull(next, "next");
        Objects.requireNonNull(detail, "detail");
        Objects.requireNonNull(backupFileName, "backupFileName");
        Objects.requireNonNull(backupSha256, "backupSha256");
        if (timestampEpochMillis <= current.updatedAtEpochMillis()) {
            throw new IllegalArgumentException("Transaction timestamps must increase");
        }
        if (!isAllowed(current.phase(), next)) {
            throw new IllegalStateException("Illegal setup transaction transition: "
                    + current.phase() + " -> " + next);
        }

        String retainedName = current.backupFileName();
        String retainedDigest = current.backupSha256();
        if (next == Phase.BACKUP_VERIFIED) {
            if (backupFileName.isBlank() || !backupSha256.matches("[a-f0-9]{64}")) {
                throw new IllegalArgumentException("A verified backup requires a filename and SHA-256 digest");
            }
            retainedName = backupFileName;
            retainedDigest = backupSha256;
        } else if (!backupFileName.isEmpty() || !backupSha256.isEmpty()) {
            throw new IllegalArgumentException("Backup evidence can only be attached at BACKUP_VERIFIED");
        }
        return new State(current.transactionId(), next, timestampEpochMillis,
                current.ownerId(), current.planFingerprint(), current.snapshotFingerprint(),
                current.originalConfigSha256(), retainedName, retainedDigest, detail);
    }

    private static boolean isAllowed(Phase current, Phase next) {
        return switch (current) {
            case CAPTURED -> next == Phase.BACKUP_VERIFIED || next == Phase.FAILED;
            case BACKUP_VERIFIED -> next == Phase.PREFLIGHTED || next == Phase.FAILED;
            case PREFLIGHTED -> next == Phase.WRITE_ATTEMPTED || next == Phase.FAILED;
            case WRITE_ATTEMPTED -> next == Phase.RELOAD_ATTEMPTED || next == Phase.ROLLBACK_ATTEMPTED || next == Phase.WRITE_NOT_APPLIED || next == Phase.RECOVERY_FAILED;
            case RELOAD_ATTEMPTED -> next == Phase.VERIFIED || next == Phase.ROLLBACK_ATTEMPTED;
            case ROLLBACK_ATTEMPTED -> next == Phase.ROLLED_BACK || next == Phase.RECOVERY_FAILED;
            case WRITE_NOT_APPLIED, VERIFIED, ROLLED_BACK, FAILED, RECOVERY_FAILED -> false;
        };
    }

    private static boolean requiresBackup(Phase phase) {
        return switch (phase) {
            case BACKUP_VERIFIED, PREFLIGHTED, WRITE_ATTEMPTED, WRITE_NOT_APPLIED, RELOAD_ATTEMPTED,
                    VERIFIED, ROLLBACK_ATTEMPTED, ROLLED_BACK, RECOVERY_FAILED -> true;
            case CAPTURED, FAILED -> false;
        };
    }

    private static String requireText(String value, String name) {
        Objects.requireNonNull(value, name);
        if (value.isBlank() || value.length() > 255) {
            throw new IllegalArgumentException(name + " must be non-blank and at most 255 characters");
        }
        return value;
    }

    private static String requireFingerprint(String value, String name) {
        Objects.requireNonNull(value, name);
        if (!value.matches("[a-f0-9]{64}")) {
            throw new IllegalArgumentException(name + " must be a lowercase SHA-256 fingerprint");
        }
        return value;
    }
}
