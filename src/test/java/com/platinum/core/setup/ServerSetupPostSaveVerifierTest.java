package com.platinum.core.setup;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;

class ServerSetupPostSaveVerifierTest {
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

    private ServerSetupDurableConfigWriter.SaveResult result(Path file, byte[] bytes)
            throws Exception {
        return new ServerSetupDurableConfigWriter.SaveResult(file, "owner", "a".repeat(64),
                "b".repeat(64), sha256(bytes), parse(bytes).snapshotFingerprint(), bytes.length);
    }

    private static String sha256(byte[] bytes) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    }

    @Test
    void verifiesPersistedBytesReloadAndRuntimeSnapshot() throws Exception {
        Path file = directory.resolve("config.yml");
        byte[] saved = yaml("CUSTOM");
        Files.write(file, saved);
        AtomicBoolean reloaded = new AtomicBoolean();

        var outcome = ServerSetupPostSaveVerifier.verify(result(file, saved), this::parse,
                () -> reloaded.set(true), () -> parse(saved));

        assertTrue(reloaded.get());
        assertTrue(outcome.fullyVerified());
        assertTrue(outcome.persistedVerified());
        assertTrue(outcome.reloadSucceeded());
        assertTrue(outcome.runtimeVerified());
        assertFalse(outcome.recoveryRequired());
    }

    @Test
    void refusesReloadWhenPersistedBytesDoNotMatchSaveResult() throws Exception {
        Path file = directory.resolve("config.yml");
        byte[] expected = yaml("CUSTOM");
        Files.write(file, yaml("WORLD_SPAWN"));
        AtomicBoolean reloaded = new AtomicBoolean();

        var outcome = ServerSetupPostSaveVerifier.verify(result(file, expected), this::parse,
                () -> reloaded.set(true), () -> parse(expected));

        assertFalse(reloaded.get());
        assertFalse(outcome.persistedVerified());
        assertFalse(outcome.reloadAttempted());
        assertTrue(outcome.recoveryRequired());
    }

    @Test
    void marksRecoveryRequiredWhenReloadFails() throws Exception {
        Path file = directory.resolve("config.yml");
        byte[] saved = yaml("CUSTOM");
        Files.write(file, saved);

        var outcome = ServerSetupPostSaveVerifier.verify(result(file, saved), this::parse,
                () -> { throw new IllegalStateException("reload rejected"); }, () -> parse(saved));

        assertTrue(outcome.persistedVerified());
        assertTrue(outcome.reloadAttempted());
        assertFalse(outcome.reloadSucceeded());
        assertFalse(outcome.runtimeVerified());
        assertTrue(outcome.recoveryRequired());
    }

    @Test
    void marksRecoveryRequiredWhenRuntimeSnapshotDoesNotMatch() throws Exception {
        Path file = directory.resolve("config.yml");
        byte[] saved = yaml("CUSTOM");
        byte[] staleRuntime = yaml("WORLD_SPAWN");
        Files.write(file, saved);

        var outcome = ServerSetupPostSaveVerifier.verify(result(file, saved), this::parse,
                () -> { }, () -> parse(staleRuntime));

        assertTrue(outcome.persistedVerified());
        assertTrue(outcome.reloadSucceeded());
        assertFalse(outcome.runtimeVerified());
        assertTrue(outcome.recoveryRequired());
    }

    @Test
    void parserFailureAfterSaveDoesNotAttemptReload() throws Exception {
        Path file = directory.resolve("config.yml");
        byte[] saved = yaml("CUSTOM");
        Files.write(file, saved);
        AtomicBoolean reloaded = new AtomicBoolean();

        var outcome = ServerSetupPostSaveVerifier.verify(result(file, saved),
                bytes -> { throw new IllegalArgumentException("invalid yaml"); },
                () -> reloaded.set(true), () -> parse(saved));

        assertFalse(reloaded.get());
        assertFalse(outcome.persistedVerified());
        assertFalse(outcome.reloadAttempted());
        assertTrue(outcome.recoveryRequired());
    }
}
