package com.platinum.core.setup;

import com.platinum.Platinum;
import org.bukkit.entity.Player;

import java.io.IOException;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;

/**
 * Production owner-only setup transaction orchestrator.
 *
 * This is deliberately synchronous and intended to be invoked by a command on
 * the Paper primary thread. Every irreversible boundary is journaled first.
 * Any uncertain post-write outcome enters exact-byte rollback or a critical
 * manual-recovery result; no branch reports success on file-write alone.
 */
public final class ServerSetupTransactionExecutor {
    private final Platinum plugin;
    private final Path configFile;
    private final ServerSetupApprovalWorkflow approvals;
    private final ServerSetupConfigBackupStore backups;
    private final ServerSetupAuditStore audit;
    private final ServerSetupTransactionJournal journal;
    private final TestModeStorageScope storageScope;

    public ServerSetupTransactionExecutor(Platinum plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        var registry = Objects.requireNonNull(plugin.getModuleRegistry(),
                "module registry must be initialised before setup transactions");
        this.storageScope = registry.storageScope();
        requireLiveScope(this.storageScope);
        this.configFile = plugin.getDataFolder().toPath().resolve("config.yml");
        this.approvals = new ServerSetupApprovalWorkflow(
                plugin.getDataFolder().toPath().resolve("setup-approvals.bin"));
        this.backups = new ServerSetupConfigBackupStore(
                plugin.getDataFolder().toPath().resolve("setup-backups"));
        this.audit = new ServerSetupAuditStore(
                plugin.getDataFolder().toPath().resolve("setup-audit.bin"));
        this.journal = new ServerSetupTransactionJournal(
                plugin.getDataFolder().toPath().resolve("setup-transaction.journal"));
    }

    /**
     * Protected setup transactions mutate the one shared server config.yml and
     * inspect LIVE recovery evidence. They are not session-scoped and therefore
     * must never be constructed or invoked from a Test Mode runtime.
     */
    static void requireLiveScope(TestModeStorageScope scope) {
        Objects.requireNonNull(scope, "scope");
        if (scope.isTest()) {
            throw new IllegalStateException(
                    "Protected setup apply and recovery are unavailable in Test Mode because config.yml and recovery evidence are server-wide.");
        }
    }

    public Result apply(Player player, ServerSetupPlan plan) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(plan, "plan");
        try {
            requireLiveScope(storageScope);
        } catch (IllegalStateException testMode) {
            return Result.failed(testMode.getMessage(), null, false);
        }
        if (!plugin.getServer().isPrimaryThread()) {
            return Result.failed("Setup apply must run on the Paper primary thread.", null, false);
        }

        var ownerOptional = ServerSetupOwnerIdentity.fromPlayer(
                player, plugin.getConfig().getString("core.setup.owner-uuid", ""));
        if (ownerOptional.isEmpty()) {
            return Result.failed("Only the configured setup owner can apply this plan.", null, false);
        }
        ServerSetupOwnerIdentity owner = ownerOptional.orElseThrow();
        if (plan.changes().stream().noneMatch(ServerSetupChange::isEffectiveChange)) {
            return Result.failed("The current preview contains no effective setting changes; nothing was written.", null, false);
        }

        ServerSetupTransactionCoordinator.State state = null;
        ServerSetupConfigCapture.Capture<ServerSetupSnapshot> original = null;
        Path backupFile = null;
        ServerSetupConfigBackupStore.Backup backup = null;
        byte[] candidateBytes = null;
        String candidateSha = "";
        ServerSetupDurableConfigWriter.SaveResult save = null;
        long now = System.currentTimeMillis();

        try {
            refuseUnreconciledJournal();

            original = capture(configFile);
            if (requiresConfiguredSpawn(original.snapshot())
                    && !isConfiguredSpawnSafe(original.snapshot())) {
                return Result.failed("The existing configured spawn destination is not currently safe; rollback could not be guaranteed.", null, false);
            }
            // Refuse before the write boundary if the existing audit history is unreadable.
            audit.load();
            ServerSetupApprovalSet approvalSet = approvals.load();
            ServerSetupConfigurationWriter.PreparationResult preparation =
                    ServerSetupConfigurationWriter.prepare(plan, original.snapshot(),
                            approvalSet, owner.ownerId(), now);
            if (!preparation.ready()) {
                return Result.failed("Setup preparation refused: "
                        + String.join("; ", preparation.blockers()), null, false);
            }
            ServerSetupConfigurationWriter.PreparedWrite prepared = preparation.preparedWrite();
            if (requiresConfiguredSpawn(prepared.expectedResultSnapshot())
                    && !isConfiguredSpawnSafe(prepared.expectedResultSnapshot())) {
                return Result.failed("The proposed spawn destination is not loaded and safe in the live world; no configuration was written.", null, false);
            }
            candidateBytes = ServerSetupYamlCodec.serializePreparedCandidate(
                    original.sourceBytes(), prepared, now);
            candidateSha = sha256(candidateBytes);

            state = ServerSetupTransactionCoordinator.begin(owner.ownerId(),
                    plan.previewFingerprint(), original.snapshot().snapshotFingerprint(),
                    original.sourceSha256(), now);
            writeJournal(state, candidateSha, null, null);

            backupFile = backups.createBackup(original);
            backup = backups.readVerified(backupFile);
            if (!backup.sha256().equals(original.sourceSha256())
                    || !MessageDigest.isEqual(backup.content(), original.sourceBytes())) {
                throw new IOException("New setup backup does not match the exact captured original bytes");
            }
            state = advance(state, ServerSetupTransactionCoordinator.Phase.BACKUP_VERIFIED,
                    "Exact original backup independently verified.", backupFile, backup);
            writeJournal(state, candidateSha, backupFile, backup);

            var fresh = capture(configFile);
            var gate = ServerSetupFinalExecutionGate.check(owner, plan, approvalSet,
                    original, fresh, backups, backupFile, System.currentTimeMillis());
            if (!gate.ready()) {
                return finishPreWriteFailure(state, candidateSha, backupFile, backup,
                        "Final execution gate refused: " + String.join("; ", gate.blockers()));
            }

            state = advance(state, ServerSetupTransactionCoordinator.Phase.PREFLIGHTED,
                    "Owner, approvals, exact source capture and backup passed final preflight.",
                    backupFile, backup);
            writeJournal(state, candidateSha, backupFile, backup);

            ServerSetupTransactionCoordinator.State writeAttemptState = advance(state,
                    ServerSetupTransactionCoordinator.Phase.WRITE_ATTEMPTED,
                    "Durable atomic replacement is about to be attempted.", backupFile, backup);
            // Do not move the in-memory coordinator beyond PREFLIGHTED until the
            // WRITE_ATTEMPTED journal record is durably persisted.
            writeJournal(writeAttemptState, candidateSha, backupFile, backup);
            state = writeAttemptState;

            try {
                save = ServerSetupDurableConfigWriter.save(original, gate, prepared,
                        backups, backupFile, candidateBytes, ServerSetupYamlCodec::parseSnapshot,
                        System.currentTimeMillis());
            } catch (IOException | RuntimeException writeFailure) {
                var live = capture(configFile);
                if (live.sourceSha256().equals(original.sourceSha256())) {
                    state = advance(state, ServerSetupTransactionCoordinator.Phase.WRITE_NOT_APPLIED,
                            "Save invocation failed and the live file still matches the exact original bytes: "
                                    + safeMessage(writeFailure), backupFile, backup);
                    return finishTerminal(state, candidateSha, backupFile, backup,
                            Status.FAILED_BEFORE_WRITE, false);
                }
                if (live.sourceSha256().equals(candidateSha)) {
                    save = new ServerSetupDurableConfigWriter.SaveResult(configFile, owner.ownerId(),
                            plan.previewFingerprint(), original.sourceSha256(), candidateSha,
                            prepared.expectedResultSnapshot().snapshotFingerprint(), candidateBytes.length);
                } else {
                    state = advance(state, ServerSetupTransactionCoordinator.Phase.RECOVERY_FAILED,
                            "RECOVERY_FAILED: live configuration matches neither approved original nor candidate. "
                                    + safeMessage(writeFailure), backupFile, backup);
                    return finishTerminal(state, candidateSha, backupFile, backup,
                            Status.RECOVERY_FAILED, true);
                }
            }

            state = advance(state, ServerSetupTransactionCoordinator.Phase.RELOAD_ATTEMPTED,
                    "Durable save returned; persisted bytes and runtime reload are being verified.",
                    backupFile, backup);
            try {
                writeJournal(state, candidateSha, backupFile, backup);
            } catch (IOException journalFailure) {
                return rollbackAfterJournalFailure(state, save, original, backupFile, backup,
                        candidateSha, journalFailure);
            }

            ServerSetupSnapshot originalSnapshot = original.snapshot();
            ServerSetupPostSaveVerifier.VerificationResult verification;
            try {
                verification = ServerSetupPostSaveVerifier.verify(save, ServerSetupYamlCodec::parseSnapshot,
                        () -> {
                            if (!plugin.getConfigEngine().reloadSetupSettings(
                                    prepared.expectedResultSnapshot())) {
                                throw new IllegalStateException("Settings-safe setup reload or runtime snapshot verification failed");
                            }
                        },
                        () -> readRuntimeSnapshot(prepared.expectedResultSnapshot()));
            } catch (RuntimeException | LinkageError verificationFailure) {
                verification = new ServerSetupPostSaveVerifier.VerificationResult(
                        false, false, false, false, true, "", "",
                        List.of("Post-save verifier failed unexpectedly: " + safeMessage(verificationFailure)));
            }

            if (verification.fullyVerified()) {
                state = advance(state, ServerSetupTransactionCoordinator.Phase.VERIFIED,
                        "Persisted bytes and active runtime snapshot match the approved result.",
                        backupFile, backup);
                return finishTerminal(state, candidateSha, backupFile, backup, Status.APPLIED, false);
            }

            state = advance(state, ServerSetupTransactionCoordinator.Phase.ROLLBACK_ATTEMPTED,
                    "Post-save verification failed; exact-byte rollback is being attempted: "
                            + String.join("; ", verification.blockers()), backupFile, backup);
            try {
                writeJournal(state, candidateSha, backupFile, backup);
            } catch (IOException journalFailure) {
                plugin.getLogger().severe("[Setup] Could not persist rollback-attempt journal state; "
                        + "continuing only with exact-backup guarded recovery: " + safeMessage(journalFailure));
            }
            ServerSetupRollbackRecovery.RecoveryResult recovery =
                    ServerSetupRollbackRecovery.recover(save, backups, backupFile, backup.sha256(),
                            original.snapshot().snapshotFingerprint(), ServerSetupYamlCodec::parseSnapshot,
                            () -> {
                                if (!plugin.getConfigEngine().reloadSetupSettings(originalSnapshot)) {
                                    throw new IllegalStateException("Original setup settings could not be safely reloaded");
                                }
                            },
                            () -> readRuntimeSnapshot(originalSnapshot));

            if (recovery.fullyRecovered()) {
                state = advance(state, ServerSetupTransactionCoordinator.Phase.ROLLED_BACK,
                        "Original exact bytes and original runtime snapshot were restored and verified.",
                        backupFile, backup);
                return finishTerminal(state, candidateSha, backupFile, backup, Status.ROLLED_BACK, false);
            }
            state = advance(state, ServerSetupTransactionCoordinator.Phase.RECOVERY_FAILED,
                    "RECOVERY_FAILED: " + String.join("; ", recovery.blockers()), backupFile, backup);
            return finishTerminal(state, candidateSha, backupFile, backup, Status.RECOVERY_FAILED, true);

        } catch (IOException | RuntimeException | LinkageError failure) {
            if (state != null && state.phase() != ServerSetupTransactionCoordinator.Phase.WRITE_ATTEMPTED
                    && state.phase() != ServerSetupTransactionCoordinator.Phase.RELOAD_ATTEMPTED
                    && state.phase() != ServerSetupTransactionCoordinator.Phase.ROLLBACK_ATTEMPTED
                    && state.phase() != ServerSetupTransactionCoordinator.Phase.VERIFIED
                    && state.phase() != ServerSetupTransactionCoordinator.Phase.ROLLED_BACK
                    && state.phase() != ServerSetupTransactionCoordinator.Phase.WRITE_NOT_APPLIED
                    && state.phase() != ServerSetupTransactionCoordinator.Phase.FAILED
                    && state.phase() != ServerSetupTransactionCoordinator.Phase.RECOVERY_FAILED) {
                try {
                    state = advance(state, ServerSetupTransactionCoordinator.Phase.FAILED,
                            "Pre-write failure: " + safeMessage(failure), backupFile, backup);
                    return finishTerminal(state, candidateSha, backupFile, backup,
                            Status.FAILED_BEFORE_WRITE, false);
                } catch (IOException | RuntimeException journalFailure) {
                    return Result.failed("Setup stopped before a confirmed write, but its journal/audit could not be reconciled: "
                            + safeMessage(journalFailure), state.transactionId(), true);
                }
            }
            if (state != null && state.phase() == ServerSetupTransactionCoordinator.Phase.VERIFIED) {
                return Result.auditPending(Status.APPLIED, state.transactionId(),
                        "Configuration and runtime were verified, but terminal journal/audit closure failed: "
                                + safeMessage(failure));
            }
            if (state != null && state.phase() == ServerSetupTransactionCoordinator.Phase.ROLLED_BACK) {
                return Result.auditPending(Status.ROLLED_BACK, state.transactionId(),
                        "Original configuration and runtime were restored, but terminal journal/audit closure failed: "
                                + safeMessage(failure));
            }
            if (state != null && state.phase() == ServerSetupTransactionCoordinator.Phase.WRITE_NOT_APPLIED) {
                return Result.auditPending(Status.FAILED_BEFORE_WRITE, state.transactionId(),
                        "Original configuration bytes remain unchanged, but terminal journal/audit closure failed: "
                                + safeMessage(failure));
            }
            if (state != null && (state.phase() == ServerSetupTransactionCoordinator.Phase.WRITE_ATTEMPTED
                    || state.phase() == ServerSetupTransactionCoordinator.Phase.RELOAD_ATTEMPTED
                    || state.phase() == ServerSetupTransactionCoordinator.Phase.ROLLBACK_ATTEMPTED
                    || state.phase() == ServerSetupTransactionCoordinator.Phase.RECOVERY_FAILED)) {
                return new Result(Status.RECOVERY_FAILED, state.transactionId(),
                        "CRITICAL: transaction stopped after the write boundary; inspect the backup and journal. "
                                + safeMessage(failure), true, false);
            }
            return Result.failed("Setup transaction stopped before the write boundary: " + safeMessage(failure),
                    state == null ? null : state.transactionId(), state != null);
        }
    }

    private void refuseUnreconciledJournal() throws IOException {
        ServerSetupTransactionJournal.Record prior = journal.read();
        if (prior == null) return;
        if (prior.phase() == ServerSetupTransactionCoordinator.Phase.VERIFIED
                || prior.phase() == ServerSetupTransactionCoordinator.Phase.ROLLED_BACK
                || prior.phase() == ServerSetupTransactionCoordinator.Phase.FAILED
                || prior.phase() == ServerSetupTransactionCoordinator.Phase.WRITE_NOT_APPLIED) {
            if (prior.detail().startsWith("AUDIT_RECORDED:")) return;
        }
        throw new IOException("A previous setup transaction needs manual recovery/audit review before another apply ("
                + prior.transactionId() + ", " + prior.phase() + ").");
    }

    private boolean requiresConfiguredSpawn(ServerSetupSnapshot snapshot) {
        String mode = snapshot.valueOf("core.spawn-village.mode");
        String respawn = snapshot.valueOf("core.spawn-village.respawn-mode");
        return com.platinum.core.spawn.SpawnMode.fromConfig(mode).usesConfiguredLocation()
                || com.platinum.core.spawn.SpawnRespawnMode.fromConfig(respawn).usesConfiguredLocation();
    }

    private boolean isConfiguredSpawnSafe(ServerSetupSnapshot snapshot) {
        try {
            return plugin.getSpawnVillageModule().service().isConfiguredArrivalSafe(snapshot);
        } catch (RuntimeException | LinkageError unavailable) {
            return false;
        }
    }

    private ServerSetupSnapshot readRuntimeSnapshot(ServerSetupSnapshot expected) {
        ServerSetupSnapshot runtime = ServerSetupSnapshotReader.capture(plugin.getConfig());
        if (!runtime.snapshotFingerprint().equals(expected.snapshotFingerprint())) {
            throw new IllegalStateException("Active runtime setup snapshot differs from the expected transaction state");
        }
        if (requiresConfiguredSpawn(expected) && !isConfiguredSpawnSafe(expected)) {
            throw new IllegalStateException("Configured spawn destination is not safe in the active world");
        }
        return runtime;
    }

    private ServerSetupConfigCapture.Capture<ServerSetupSnapshot> capture(Path path) throws IOException {
        return ServerSetupConfigCapture.capture(path, ServerSetupYamlCodec::parseSnapshot,
                ServerSetupSnapshot::snapshotFingerprint);
    }

    private ServerSetupTransactionCoordinator.State advance(
            ServerSetupTransactionCoordinator.State current,
            ServerSetupTransactionCoordinator.Phase next,
            String detail, Path backupFile,
            ServerSetupConfigBackupStore.Backup backup) {
        String name = next == ServerSetupTransactionCoordinator.Phase.BACKUP_VERIFIED && backupFile != null
                ? backupFile.getFileName().toString() : "";
        String digest = next == ServerSetupTransactionCoordinator.Phase.BACKUP_VERIFIED && backup != null
                ? backup.sha256() : "";
        long timestamp = Math.max(System.currentTimeMillis(), current.updatedAtEpochMillis() + 1);
        return ServerSetupTransactionCoordinator.advance(current, next, timestamp,
                compact(detail), name, digest);
    }

    private void writeJournal(ServerSetupTransactionCoordinator.State state, String candidateSha,
                              Path backupFile, ServerSetupConfigBackupStore.Backup backup) throws IOException {
        String name = backupFile == null ? "" : backupFile.getFileName().toString();
        String digest = backup == null ? "" : backup.sha256();
        journal.write(new ServerSetupTransactionJournal.Record(state.updatedAtEpochMillis(),
                state.transactionId(), state.phase(), state.ownerId(), state.planFingerprint(),
                state.snapshotFingerprint(), state.originalConfigSha256(), candidateSha,
                name, digest, state.detail()));
    }

    private Result finishPreWriteFailure(ServerSetupTransactionCoordinator.State state, String candidateSha,
                                         Path backupFile, ServerSetupConfigBackupStore.Backup backup,
                                         String reason) {
        try {
            state = advance(state, ServerSetupTransactionCoordinator.Phase.FAILED,
                    reason, backupFile, backup);
            return finishTerminal(state, candidateSha, backupFile, backup, Status.FAILED_BEFORE_WRITE, false);
        } catch (IOException | RuntimeException failure) {
            return Result.auditPending(Status.FAILED_BEFORE_WRITE, state.transactionId(),
                    reason + " Journal/audit reconciliation failed: " + safeMessage(failure));
        }
    }

    private Result finishTerminal(ServerSetupTransactionCoordinator.State state, String candidateSha,
                                  Path backupFile, ServerSetupConfigBackupStore.Backup backup,
                                  Status status, boolean manualRecovery) throws IOException {
        writeJournal(state, candidateSha, backupFile, backup);
        try {
            ServerSetupTransactionAuditor.appendTerminal(audit, state, System.currentTimeMillis());
        } catch (IOException | RuntimeException auditFailure) {
            try {
                writeJournalRecord(state, candidateSha, backupFile, backup,
                        "AUDIT_PENDING: " + safeMessage(auditFailure));
            } catch (IOException journalFailure) {
                return Result.auditPending(status, state.transactionId(),
                        "Transaction outcome: " + status + ". Audit failed and the journal could not record the pending reconciliation: "
                                + safeMessage(journalFailure));
            }
            return Result.auditPending(status, state.transactionId(),
                    "Transaction outcome: " + status + ". Audit persistence failed; manual reconciliation is required.");
        }
        try {
            writeJournalRecord(state, candidateSha, backupFile, backup,
                    "AUDIT_RECORDED: terminal audit record persisted.");
        } catch (IOException journalFailure) {
            return Result.auditPending(status, state.transactionId(),
                    "Transaction outcome: " + status + ". Audit was written, but the journal could not record reconciliation.");
        }
        return new Result(status, state.transactionId(),
                state.detail(), manualRecovery, false);
    }

    private void writeJournalRecord(ServerSetupTransactionCoordinator.State state, String candidateSha,
                                    Path backupFile, ServerSetupConfigBackupStore.Backup backup,
                                    String detail) throws IOException {
        String name = backupFile == null ? "" : backupFile.getFileName().toString();
        String digest = backup == null ? "" : backup.sha256();
        ServerSetupTransactionJournal.Record previous = journal.read();
        long timestamp = Math.max(System.currentTimeMillis(),
                previous == null ? 1L : previous.updatedAtEpochMillis() + 1L);
        journal.write(new ServerSetupTransactionJournal.Record(timestamp,
                state.transactionId(), state.phase(), state.ownerId(), state.planFingerprint(),
                state.snapshotFingerprint(), state.originalConfigSha256(), candidateSha,
                name, digest, compact(detail)));
    }

    private Result rollbackAfterJournalFailure(ServerSetupTransactionCoordinator.State state,
            ServerSetupDurableConfigWriter.SaveResult save,
            ServerSetupConfigCapture.Capture<ServerSetupSnapshot> original,
            Path backupFile, ServerSetupConfigBackupStore.Backup backup,
            String candidateSha, IOException journalFailure) {
        try {
            state = advance(state, ServerSetupTransactionCoordinator.Phase.ROLLBACK_ATTEMPTED,
                    "Journal update failed after durable save; attempting exact-byte rollback.",
                    backupFile, backup);
            ServerSetupRollbackRecovery.RecoveryResult recovery =
                    ServerSetupRollbackRecovery.recover(save, backups, backupFile, backup.sha256(),
                            original.snapshot().snapshotFingerprint(), ServerSetupYamlCodec::parseSnapshot,
                            () -> {
                                if (!plugin.getConfigEngine().reloadSetupSettings(original.snapshot())) {
                                    throw new IllegalStateException("Original setup settings could not be safely reloaded");
                                }
                            },
                            () -> readRuntimeSnapshot(original.snapshot()));
            if (recovery.fullyRecovered()) {
                // The earlier RELOAD_ATTEMPTED journal write failed. Persist the
                // rollback phase now; the durable journal may still be at WRITE_ATTEMPTED.
                writeJournal(state, candidateSha, backupFile, backup);
                state = advance(state, ServerSetupTransactionCoordinator.Phase.ROLLED_BACK,
                        "Rolled back after journal update failure: " + safeMessage(journalFailure),
                        backupFile, backup);
                return finishTerminal(state, candidateSha, backupFile, backup, Status.ROLLED_BACK, false);
            }
            state = advance(state, ServerSetupTransactionCoordinator.Phase.RECOVERY_FAILED,
                    "RECOVERY_FAILED after journal update failure: "
                            + String.join("; ", recovery.blockers()), backupFile, backup);
            return finishTerminal(state, candidateSha, backupFile, backup, Status.RECOVERY_FAILED, true);
        } catch (IOException | RuntimeException failure) {
            if (state.phase() == ServerSetupTransactionCoordinator.Phase.ROLLED_BACK) {
                return Result.auditPending(Status.ROLLED_BACK, state.transactionId(),
                        "Original configuration and runtime were restored, but journal/audit closure failed: "
                                + safeMessage(failure));
            }
            if (state.phase() == ServerSetupTransactionCoordinator.Phase.RECOVERY_FAILED) {
                return Result.auditPending(Status.RECOVERY_FAILED, state.transactionId(),
                        "Recovery failed and terminal journal/audit closure also failed: "
                                + safeMessage(failure));
            }
            return new Result(Status.RECOVERY_FAILED, state.transactionId(),
                    "CRITICAL: journal update failed after the file save and rollback could not be confirmed: "
                            + safeMessage(failure), true, false);
        }
    }

    private static String sha256(byte[] bytes) throws IOException {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException impossible) {
            throw new IOException("SHA-256 is unavailable", impossible);
        }
    }

    private static String compact(String value) {
        String flattened = Objects.requireNonNull(value, "value").replace('\n', ' ').replace('\r', ' ');
        return flattened.length() <= 512 ? flattened : flattened.substring(0, 512);
    }

    private static String safeMessage(Throwable failure) {
        String message = failure.getMessage();
        if (message == null || message.isBlank()) return failure.getClass().getSimpleName();
        return compact(message);
    }

    public enum Status {
        APPLIED, ROLLED_BACK, FAILED_BEFORE_WRITE, RECOVERY_FAILED,
        APPLIED_AUDIT_PENDING, ROLLED_BACK_AUDIT_PENDING,
        FAILED_AUDIT_PENDING, RECOVERY_FAILED_AUDIT_PENDING
    }

    public record Result(Status status, java.util.UUID transactionId, String detail,
                         boolean manualRecoveryRequired, boolean auditPending) {
        public Result {
            status = Objects.requireNonNull(status, "status");
            detail = Objects.requireNonNull(detail, "detail");
        }

        static Result failed(String detail, java.util.UUID id, boolean manual) {
            return new Result(Status.FAILED_BEFORE_WRITE, id, detail, manual, false);
        }

        static Result auditPending(Status status, java.util.UUID id, String detail) {
            Status pending = switch (status) {
                case APPLIED -> Status.APPLIED_AUDIT_PENDING;
                case ROLLED_BACK -> Status.ROLLED_BACK_AUDIT_PENDING;
                case RECOVERY_FAILED -> Status.RECOVERY_FAILED_AUDIT_PENDING;
                default -> Status.FAILED_AUDIT_PENDING;
            };
            return new Result(pending, id, detail, true, true);
        }

        public boolean successful() { return status == Status.APPLIED && !auditPending; }
    }
}
