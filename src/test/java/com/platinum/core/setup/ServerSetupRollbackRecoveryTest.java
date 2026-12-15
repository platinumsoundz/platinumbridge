package com.platinum.core.setup;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;

import static org.junit.jupiter.api.Assertions.*;

class ServerSetupRollbackRecoveryTest {
    @TempDir
    Path directory;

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

    private String sha256(byte[] bytes) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    }

    private Fixture fixture() throws Exception {
        Path config = directory.resolve("config.yml");
        byte[] original = yaml("WORLD_SPAWN");
        byte[] saved = yaml("CUSTOM");
        Files.write(config, original);
        var capture = ServerSetupConfigCapture.capture(config, this::parse,
                ServerSetupSnapshot::snapshotFingerprint);
        var backups = new ServerSetupConfigBackupStore(directory.resolve("backups"));
        Path backup = backups.createBackup(capture);
        Files.write(config, saved);
        var save = new ServerSetupDurableConfigWriter.SaveResult(config, "owner",
                "a".repeat(64), capture.sourceSha256(), sha256(saved),
                parse(saved).snapshotFingerprint(), saved.length);
        return new Fixture(config, original, saved, capture.snapshot().snapshotFingerprint(),
                backups, backup, save);
    }

    @Test
    void restoresExactBackupAndVerifiesReloadedRuntime() throws Exception {
        Fixture f = fixture();
        var result = ServerSetupRollbackRecovery.recover(f.save, f.backups, f.backup,
                sha256(f.original), f.originalSnapshot, this::parse, () -> { },
                () -> parse(f.original));

        assertTrue(result.fullyRecovered());
        assertTrue(result.backupVerified());
        assertTrue(result.liveSaveMatched());
        assertTrue(result.fileRestored());
        assertTrue(result.restoredFileVerified());
        assertTrue(result.reloadSucceeded());
        assertTrue(result.runtimeVerified());
        assertFalse(result.recoveryFailed());
        assertArrayEquals(f.original, Files.readAllBytes(f.config));
    }

    @Test
    void refusesToOverwriteExternalChangeAfterFailedSave() throws Exception {
        Fixture f = fixture();
        byte[] external = (new String(f.saved, StandardCharsets.UTF_8) + "# external edit\n")
                .getBytes(StandardCharsets.UTF_8);
        Files.write(f.config, external);

        var result = ServerSetupRollbackRecovery.recover(f.save, f.backups, f.backup,
                sha256(f.original), f.originalSnapshot, this::parse, () -> { },
                () -> parse(f.original));

        assertTrue(result.backupVerified());
        assertFalse(result.liveSaveMatched());
        assertFalse(result.restoreAttempted());
        assertTrue(result.recoveryFailed());
        assertArrayEquals(external, Files.readAllBytes(f.config));
    }

    @Test
    void refusesBackupWithWrongExpectedDigest() throws Exception {
        Fixture f = fixture();

        var result = ServerSetupRollbackRecovery.recover(f.save, f.backups, f.backup,
                "f".repeat(64), f.originalSnapshot, this::parse, () -> { },
                () -> parse(f.original));

        assertFalse(result.backupVerified());
        assertFalse(result.restoreAttempted());
        assertTrue(result.recoveryFailed());
        assertArrayEquals(f.saved, Files.readAllBytes(f.config));
    }

    @Test
    void reportsCriticalRecoveryFailureWhenReloadFails() throws Exception {
        Fixture f = fixture();

        var result = ServerSetupRollbackRecovery.recover(f.save, f.backups, f.backup,
                sha256(f.original), f.originalSnapshot, this::parse,
                () -> { throw new IllegalStateException("reload rejected"); },
                () -> parse(f.original));

        assertTrue(result.fileRestored());
        assertTrue(result.restoredFileVerified());
        assertFalse(result.reloadSucceeded());
        assertFalse(result.runtimeVerified());
        assertTrue(result.recoveryFailed());
        assertArrayEquals(f.original, Files.readAllBytes(f.config));
    }

    @Test
    void reportsCriticalRecoveryFailureWhenRuntimeDoesNotMatchOriginal() throws Exception {
        Fixture f = fixture();

        var result = ServerSetupRollbackRecovery.recover(f.save, f.backups, f.backup,
                sha256(f.original), f.originalSnapshot, this::parse, () -> { },
                () -> parse(f.saved));

        assertTrue(result.restoredFileVerified());
        assertTrue(result.reloadSucceeded());
        assertFalse(result.runtimeVerified());
        assertTrue(result.recoveryFailed());
        assertArrayEquals(f.original, Files.readAllBytes(f.config));
    }


    @Test
    void refusesRecoveryWhenBackupFileIsMissing() throws Exception {
        Fixture f = fixture();
        Files.delete(f.backup);

        var result = ServerSetupRollbackRecovery.recover(f.save, f.backups, f.backup,
                sha256(f.original), f.originalSnapshot, this::parse, () -> { },
                () -> parse(f.original));

        assertFalse(result.backupVerified());
        assertFalse(result.restoreAttempted());
        assertTrue(result.recoveryFailed());
        assertArrayEquals(f.saved, Files.readAllBytes(f.config));
    }

    @Test
    void refusesRecoveryWhenBackupFileIsTruncated() throws Exception {
        Fixture f = fixture();
        Files.write(f.backup, new byte[] { 0x50, 0x42, 0x43 });

        var result = ServerSetupRollbackRecovery.recover(f.save, f.backups, f.backup,
                sha256(f.original), f.originalSnapshot, this::parse, () -> { },
                () -> parse(f.original));

        assertFalse(result.backupVerified());
        assertFalse(result.restoreAttempted());
        assertTrue(result.recoveryFailed());
        assertArrayEquals(f.saved, Files.readAllBytes(f.config));
    }

    @Test
    void reportsCriticalRecoveryFailureWhenRuntimeReaderThrowsAfterRestore() throws Exception {
        Fixture f = fixture();

        var result = ServerSetupRollbackRecovery.recover(f.save, f.backups, f.backup,
                sha256(f.original), f.originalSnapshot, this::parse, () -> {
                }, () -> { throw new IllegalStateException("runtime unavailable"); });

        assertTrue(result.backupVerified());
        assertTrue(result.liveSaveMatched());
        assertTrue(result.fileRestored());
        assertTrue(result.restoredFileVerified());
        assertTrue(result.reloadSucceeded());
        assertFalse(result.runtimeVerified());
        assertTrue(result.recoveryFailed());
        assertArrayEquals(f.original, Files.readAllBytes(f.config));
    }

    private record Fixture(Path config, byte[] original, byte[] saved, String originalSnapshot,
                           ServerSetupConfigBackupStore backups, Path backup,
                           ServerSetupDurableConfigWriter.SaveResult save) {
        private Fixture {
            original = original.clone();
            saved = saved.clone();
        }
    }
}
