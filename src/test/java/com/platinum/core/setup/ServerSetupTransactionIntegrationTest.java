package com.platinum.core.setup;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Composes the existing transaction primitives in isolated temporary files.
 *
 * This is an integration contract test, not a production executor test:
 * the candidate bytes are written directly to model the already-tested
 * durable writer boundary. Production orchestration and crash journalling
 * remain separate, explicitly blocked work.
 */
class ServerSetupTransactionIntegrationTest {
    @TempDir
    Path directory;

    private static final String OWNER = "configured-owner";
    private static final String PLAN = "a".repeat(64);

    private byte[] yaml(String mode) {
        return ("core:\n  spawn-village:\n    mode: " + mode + "\n"
                + "    respawn-mode: WORLD_DEFAULT\n"
                + "    spawn-location:\n      world: world\n      x: 1\n      y: 64\n"
                + "      z: 2\n      yaw: 0\n      pitch: 0\n")
                .getBytes(StandardCharsets.UTF_8);
    }

    private ServerSetupSnapshot parse(byte[] bytes) throws Exception {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.loadFromString(new String(bytes, StandardCharsets.UTF_8));
        return ServerSetupSnapshotReader.capture(yaml);
    }

    private static String sha256(byte[] bytes) throws Exception {
        return HexFormat.of().formatHex(
                MessageDigest.getInstance("SHA-256").digest(bytes));
    }

    private Fixture fixture() throws Exception {
        Path config = directory.resolve("config.yml");
        byte[] original = yaml("WORLD_SPAWN");
        byte[] candidate = yaml("CUSTOM");
        Files.write(config, original);

        var capture = ServerSetupConfigCapture.capture(config, this::parse,
                ServerSetupSnapshot::snapshotFingerprint);
        var backups = new ServerSetupConfigBackupStore(directory.resolve("backups"));
        Path backup = backups.createBackup(capture);

        var save = new ServerSetupDurableConfigWriter.SaveResult(
                config, OWNER, PLAN, capture.sourceSha256(),
                sha256(candidate), parse(candidate).snapshotFingerprint(), candidate.length);

        var state = ServerSetupTransactionCoordinator.begin(OWNER, PLAN,
                capture.snapshotSha256(), capture.sourceSha256(), 1_000L);
        state = ServerSetupTransactionCoordinator.advance(state,
                ServerSetupTransactionCoordinator.Phase.BACKUP_VERIFIED, 1_001L,
                "Backup verified", backup.getFileName().toString(), capture.sourceSha256());
        state = ServerSetupTransactionCoordinator.advance(state,
                ServerSetupTransactionCoordinator.Phase.PREFLIGHTED, 1_002L,
                "Preflight passed", "", "");
        return new Fixture(config, original, candidate, capture, backups, backup, save, state);
    }

    private ServerSetupTransactionCoordinator.State writeAndReloadAttempted(Fixture fixture)
            throws Exception {
        // Models the output of the independently tested atomic durable writer.
        Files.write(fixture.config(), fixture.candidate());
        var state = ServerSetupTransactionCoordinator.advance(fixture.state(),
                ServerSetupTransactionCoordinator.Phase.WRITE_ATTEMPTED, 1_003L,
                "Durable writer returned a save result", "", "");
        return ServerSetupTransactionCoordinator.advance(state,
                ServerSetupTransactionCoordinator.Phase.RELOAD_ATTEMPTED, 1_004L,
                "Post-save reload verification started", "", "");
    }

    @Test
    void successfulSaveVerificationAndAuditProduceAppliedOutcome() throws Exception {
        Fixture f = fixture();
        var state = writeAndReloadAttempted(f);

        var verification = ServerSetupPostSaveVerifier.verify(f.save(), this::parse,
                () -> { }, () -> parse(f.candidate()));
        assertTrue(verification.fullyVerified());

        state = ServerSetupTransactionCoordinator.advance(state,
                ServerSetupTransactionCoordinator.Phase.VERIFIED, 1_005L,
                "Persisted bytes and runtime snapshot verified", "", "");
        var audit = new ServerSetupAuditStore(directory.resolve("success-audit.bin"));
        ServerSetupTransactionAuditor.appendTerminal(audit, state, 1_006L);

        assertEquals(ServerSetupAuditStore.Outcome.APPLIED, audit.load().get(0).outcome());
        assertTrue(Files.exists(f.config()));
        assertArrayEquals(f.candidate(), Files.readAllBytes(f.config()));
    }

    @Test
    void reloadFailureCanRecoverOriginalBytesAndRecordRolledBack() throws Exception {
        Fixture f = fixture();
        var state = writeAndReloadAttempted(f);

        var verification = ServerSetupPostSaveVerifier.verify(f.save(), this::parse,
                () -> { throw new IllegalStateException("module reload failed"); },
                () -> parse(f.candidate()));
        assertTrue(verification.recoveryRequired());

        state = ServerSetupTransactionCoordinator.advance(state,
                ServerSetupTransactionCoordinator.Phase.ROLLBACK_ATTEMPTED, 1_005L,
                "Post-save verification failed; restoring verified backup", "", "");
        var recovery = ServerSetupRollbackRecovery.recover(f.save(), f.backups(), f.backup(),
                f.capture().sourceSha256(), f.capture().snapshotSha256(),
                this::parse, () -> { }, () -> parse(f.original()));
        assertTrue(recovery.fullyRecovered());

        state = ServerSetupTransactionCoordinator.advance(state,
                ServerSetupTransactionCoordinator.Phase.ROLLED_BACK, 1_006L,
                "Original bytes restored and runtime verified", "", "");
        var audit = new ServerSetupAuditStore(directory.resolve("rollback-audit.bin"));
        ServerSetupTransactionAuditor.appendTerminal(audit, state, 1_007L);

        assertArrayEquals(f.original(), Files.readAllBytes(f.config()));
        assertEquals(ServerSetupAuditStore.Outcome.ROLLED_BACK, audit.load().get(0).outcome());
    }

    @Test
    void externalEditAfterFailedSaveIsPreservedAndMarkedRecoveryFailed() throws Exception {
        Fixture f = fixture();
        var state = writeAndReloadAttempted(f);
        byte[] external = (new String(f.candidate(), StandardCharsets.UTF_8)
                + "# external operator edit\n").getBytes(StandardCharsets.UTF_8);
        Files.write(f.config(), external);

        state = ServerSetupTransactionCoordinator.advance(state,
                ServerSetupTransactionCoordinator.Phase.ROLLBACK_ATTEMPTED, 1_005L,
                "Verification failed; rollback safety check started", "", "");
        var recovery = ServerSetupRollbackRecovery.recover(f.save(), f.backups(), f.backup(),
                f.capture().sourceSha256(), f.capture().snapshotSha256(),
                this::parse, () -> { }, () -> parse(f.original()));

        assertTrue(recovery.recoveryFailed());
        assertFalse(recovery.restoreAttempted());
        assertArrayEquals(external, Files.readAllBytes(f.config()));

        state = ServerSetupTransactionCoordinator.advance(state,
                ServerSetupTransactionCoordinator.Phase.RECOVERY_FAILED, 1_006L,
                "External edit detected; operator intervention required", "", "");
        var audit = new ServerSetupAuditStore(directory.resolve("recovery-failed-audit.bin"));
        ServerSetupTransactionAuditor.appendTerminal(audit, state, 1_007L);
        assertEquals(ServerSetupAuditStore.Outcome.RECOVERY_FAILED, audit.load().get(0).outcome());
    }

    @Test
    void auditPersistenceFailureIsSurfacedAfterTerminalFailure() throws Exception {
        var state = ServerSetupTransactionCoordinator.begin(OWNER, PLAN,
                "b".repeat(64), "c".repeat(64), 2_000L);
        state = ServerSetupTransactionCoordinator.advance(state,
                ServerSetupTransactionCoordinator.Phase.FAILED, 2_001L,
                "Pre-write capture or preflight failed", "", "");

        Path directoryAsFile = directory.resolve("not-a-file");
        Files.createDirectory(directoryAsFile);
        var unusableAudit = new ServerSetupAuditStore(directoryAsFile);

        var terminalState = state;
        assertThrows(IOException.class,
                () -> ServerSetupTransactionAuditor.appendTerminal(unusableAudit, terminalState, 2_002L));
        assertEquals(ServerSetupTransactionCoordinator.Phase.FAILED, terminalState.phase());
    }

    private record Fixture(
            Path config,
            byte[] original,
            byte[] candidate,
            ServerSetupConfigCapture.Capture<ServerSetupSnapshot> capture,
            ServerSetupConfigBackupStore backups,
            Path backup,
            ServerSetupDurableConfigWriter.SaveResult save,
            ServerSetupTransactionCoordinator.State state) {
        private Fixture {
            original = original.clone();
            candidate = candidate.clone();
        }
    }
}
