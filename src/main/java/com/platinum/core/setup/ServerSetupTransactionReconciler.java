package com.platinum.core.setup;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;

/**
 * Reconciles a terminal transaction's audit event with its durable journal.
 * This operation never changes config.yml or attempts runtime recovery.
 */
public final class ServerSetupTransactionReconciler {
    private ServerSetupTransactionReconciler() { }

    public static Result reconcile(
            ServerSetupTransactionJournal journal,
            ServerSetupAuditStore audit,
            ServerSetupConfigBackupStore backups,
            Path backupDirectory,
            String expectedConfigFileName,
            String authenticatedOwnerId,
            long nowEpochMillis) {
        Objects.requireNonNull(journal, "journal");
        Objects.requireNonNull(audit, "audit");
        Objects.requireNonNull(backups, "backups");
        Objects.requireNonNull(backupDirectory, "backupDirectory");
        Objects.requireNonNull(expectedConfigFileName, "expectedConfigFileName");
        Objects.requireNonNull(authenticatedOwnerId, "authenticatedOwnerId");
        if (nowEpochMillis <= 0) throw new IllegalArgumentException("Reconciliation time must be positive");

        try {
            ServerSetupTransactionJournal.Record record = journal.read();
            if (record == null) return Result.refused("No setup transaction journal exists.");
            if (!record.ownerId().equals(authenticatedOwnerId)) {
                return Result.refused("Authenticated owner does not match the transaction owner.");
            }
            if (!isTerminal(record.phase())) {
                return Result.refused("Only a terminal transaction can have its audit record reconciled.");
            }

            if (!record.backupFileName().isBlank()) {
                ServerSetupConfigBackupStore.Backup backup = backups.readVerified(
                        backupDirectory.resolve(record.backupFileName()));
                if (!backup.sourceFileName().equals(expectedConfigFileName)
                        || !backup.sha256().equals(record.backupSha256())
                        || !backup.sha256().equals(record.originalSha256())) {
                    return Result.refused("Transaction backup does not match the journal's original config evidence.");
                }
            } else if (ServerSetupTransactionJournal.backupRequired(record.phase())) {
                return Result.refused("Transaction journal is missing required backup evidence.");
            }

            ServerSetupTransactionCoordinator.State state = new ServerSetupTransactionCoordinator.State(
                    record.transactionId(), record.phase(), record.updatedAtEpochMillis(),
                    record.ownerId(), record.planFingerprint(), record.snapshotFingerprint(),
                    record.originalSha256(), record.backupFileName(), record.backupSha256(),
                    record.detail());
            ServerSetupAuditStore.AuditRecord expected =
                    ServerSetupTransactionAuditor.terminalRecord(state, nowEpochMillis);
            List<ServerSetupAuditStore.AuditRecord> existing = audit.load();
            String transactionMarker = "transaction=" + record.transactionId() + ";";
            ServerSetupAuditStore.AuditRecord matching = null;
            for (ServerSetupAuditStore.AuditRecord candidate : existing) {
                if (!candidate.detail().contains(transactionMarker)) continue;
                if (matching != null) {
                    return Result.refused("Multiple audit records already reference this transaction; manual review is required.");
                }
                matching = candidate;
            }

            if (matching != null) {
                if (!sameAuditIdentity(matching, expected)) {
                    return Result.refused("An existing audit record references this transaction but its evidence does not match the journal.");
                }
            } else {
                audit.append(expected);
            }

            if (record.detail().startsWith("AUDIT_RECORDED:")) {
                return new Result(matching == null ? Status.RECONCILED : Status.ALREADY_RECONCILED,
                        record.phase() == ServerSetupTransactionCoordinator.Phase.RECOVERY_FAILED,
                        matching == null
                                ? "The audit record was restored to match the existing journal reconciliation marker."
                                : "The matching terminal audit record already exists and the journal is reconciled.");
            }

            long timestamp = Math.max(nowEpochMillis, record.updatedAtEpochMillis() + 1L);
            journal.write(new ServerSetupTransactionJournal.Record(timestamp,
                    record.transactionId(), record.phase(), record.ownerId(),
                    record.planFingerprint(), record.snapshotFingerprint(),
                    record.originalSha256(), record.candidateSha256(),
                    record.backupFileName(), record.backupSha256(),
                    "AUDIT_RECORDED: terminal audit record reconciled by the configured owner."));
            return new Result(Status.RECONCILED,
                    record.phase() == ServerSetupTransactionCoordinator.Phase.RECOVERY_FAILED,
                    matching == null
                            ? "The missing terminal audit record was appended and the journal was reconciled."
                            : "The existing matching audit record was verified and the journal was reconciled.");
        } catch (IOException | RuntimeException failure) {
            return new Result(Status.FAILED, true,
                    "Audit reconciliation did not complete: " + safeMessage(failure));
        }
    }

    private static boolean sameAuditIdentity(ServerSetupAuditStore.AuditRecord actual,
                                             ServerSetupAuditStore.AuditRecord expected) {
        return actual.outcome() == expected.outcome()
                && actual.ownerId().equals(expected.ownerId())
                && actual.planFingerprint().equals(expected.planFingerprint())
                && actual.snapshotFingerprint().equals(expected.snapshotFingerprint())
                && actual.backupFileName().equals(expected.backupFileName())
                && actual.detail().startsWith(stableEvidencePrefix(expected.detail()));
    }

    private static String stableEvidencePrefix(String detail) {
        int first = detail.indexOf("; ");
        if (first < 0) return detail;
        int second = detail.indexOf("; ", first + 2);
        if (second < 0) return detail;
        int third = detail.indexOf("; ", second + 2);
        return third < 0 ? detail : detail.substring(0, third);
    }

    private static boolean isTerminal(ServerSetupTransactionCoordinator.Phase phase) {
        return phase == ServerSetupTransactionCoordinator.Phase.VERIFIED
                || phase == ServerSetupTransactionCoordinator.Phase.ROLLED_BACK
                || phase == ServerSetupTransactionCoordinator.Phase.FAILED
                || phase == ServerSetupTransactionCoordinator.Phase.WRITE_NOT_APPLIED
                || phase == ServerSetupTransactionCoordinator.Phase.RECOVERY_FAILED;
    }

    private static String safeMessage(Throwable failure) {
        String message = failure.getMessage();
        if (message == null || message.isBlank()) return failure.getClass().getSimpleName();
        String flattened = message.replace('\n', ' ').replace('\r', ' ');
        return flattened.length() <= 512 ? flattened : flattened.substring(0, 512);
    }

    public enum Status { RECONCILED, ALREADY_RECONCILED, REFUSED, FAILED }

    public record Result(Status status, boolean manualRecoveryRequired, String detail) {
        public Result {
            status = Objects.requireNonNull(status, "status");
            detail = Objects.requireNonNull(detail, "detail");
        }
        private static Result refused(String detail) {
            return new Result(Status.REFUSED, true, detail);
        }
    }
}
