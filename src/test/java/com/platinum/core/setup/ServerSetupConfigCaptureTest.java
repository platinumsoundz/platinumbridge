package com.platinum.core.setup;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class ServerSetupConfigCaptureTest {
    @TempDir
    Path temporaryDirectory;

    private static String sha256(byte[] bytes) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    }

    @Test
    void derivesSnapshotFromTheExactCapturedBytes() throws Exception {
        byte[] original = "spawn:\n  mode: WORLD_SPAWN\n".getBytes(StandardCharsets.UTF_8);
        Path config = temporaryDirectory.resolve("config.yml");
        Files.write(config, original);
        AtomicReference<byte[]> parserInput = new AtomicReference<>();

        var capture = ServerSetupConfigCapture.capture(
                config,
                bytes -> {
                    parserInput.set(bytes.clone());
                    return new String(bytes, StandardCharsets.UTF_8);
                },
                ignored -> "a".repeat(64));

        assertArrayEquals(original, capture.sourceBytes());
        assertArrayEquals(original, parserInput.get());
        assertEquals(sha256(original), capture.sourceSha256());
        assertEquals("a".repeat(64), capture.snapshotSha256());
        assertEquals(new String(original, StandardCharsets.UTF_8), capture.snapshot());
        assertEquals(original.length, capture.sourceSize());
    }

    @Test
    void capturedBytesAreDefensivelyCopied() throws Exception {
        byte[] original = "settings: true\n".getBytes(StandardCharsets.UTF_8);
        Path config = temporaryDirectory.resolve("config.yml");
        Files.write(config, original);

        var capture = ServerSetupConfigCapture.capture(
                config, bytes -> bytes.length, ignored -> "b".repeat(64));
        byte[] returned = capture.sourceBytes();
        returned[0] = 0;

        assertArrayEquals(original, capture.sourceBytes());
        assertEquals(sha256(original), capture.sourceSha256());
    }

    @Test
    void rejectsMissingAndNonRegularSources() throws Exception {
        Path missing = temporaryDirectory.resolve("missing.yml");
        assertThrows(Exception.class, () -> ServerSetupConfigCapture.capture(
                missing, bytes -> bytes.length, ignored -> "c".repeat(64)));

        Path directory = temporaryDirectory.resolve("config-directory");
        Files.createDirectory(directory);
        assertThrows(Exception.class, () -> ServerSetupConfigCapture.capture(
                directory, bytes -> bytes.length, ignored -> "c".repeat(64)));
    }

    @Test
    void rejectsInvalidSnapshotFingerprint() throws Exception {
        Path config = temporaryDirectory.resolve("config.yml");
        Files.writeString(config, "settings: true\n");
        assertThrows(java.io.IOException.class, () -> ServerSetupConfigCapture.capture(
                config, bytes -> bytes.length, ignored -> "not-a-digest"));
    }

    @Test
    void parserFailureRejectsTheEntireCapture() throws Exception {
        Path config = temporaryDirectory.resolve("config.yml");
        Files.writeString(config, "settings: true\n");
        assertThrows(java.io.IOException.class, () -> ServerSetupConfigCapture.capture(
                config, bytes -> { throw new IllegalArgumentException("invalid yaml"); },
                ignored -> "d".repeat(64)));
    }

    @Test
    void rejectsSymbolicLinkSourceWhenSupported() throws Exception {
        Path target = temporaryDirectory.resolve("real-config.yml");
        Path link = temporaryDirectory.resolve("linked-config.yml");
        Files.writeString(target, "settings: true\n");
        try {
            Files.createSymbolicLink(link, target.getFileName());
        } catch (UnsupportedOperationException | java.io.IOException | SecurityException unavailable) {
            return;
        }
        assertThrows(java.io.IOException.class, () -> ServerSetupConfigCapture.capture(
                link, bytes -> bytes.length, ignored -> "e".repeat(64)));
    }
}
