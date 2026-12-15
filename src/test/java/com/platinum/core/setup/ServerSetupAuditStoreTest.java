package com.platinum.core.setup;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ServerSetupAuditStoreTest {
    @TempDir
    Path temporaryDirectory;

    private ServerSetupAuditStore.AuditRecord record(long time, String detail) {
        return new ServerSetupAuditStore.AuditRecord(time,
                ServerSetupAuditStore.Outcome.PREPARED, "owner-uuid",
                "a".repeat(64), "b".repeat(64), "backup-001.backup", detail);
    }

    @Test
    void appendsAndReloadsAuditRecordsInOrder() throws IOException {
        ServerSetupAuditStore store = new ServerSetupAuditStore(
                temporaryDirectory.resolve("setup-audit.bin"));
        store.append(record(100L, "preflight complete"));
        store.append(new ServerSetupAuditStore.AuditRecord(200L,
                ServerSetupAuditStore.Outcome.APPLIED, "owner-uuid",
                "a".repeat(64), "b".repeat(64), "backup-001.backup", "settings applied"));

        List<ServerSetupAuditStore.AuditRecord> loaded = store.load();
        assertEquals(2, loaded.size());
        assertEquals(ServerSetupAuditStore.Outcome.PREPARED, loaded.get(0).outcome());
        assertEquals(ServerSetupAuditStore.Outcome.APPLIED, loaded.get(1).outcome());
        assertEquals("settings applied", loaded.get(1).detail());
    }

    @Test
    void missingStoreLoadsAsEmptyAndCorruptStoreFailsClosed() throws IOException {
        Path file = temporaryDirectory.resolve("setup-audit.bin");
        ServerSetupAuditStore store = new ServerSetupAuditStore(file);
        assertTrue(store.load().isEmpty());

        Files.write(file, new byte[] {1, 2, 3});
        assertThrows(IOException.class, store::load);
    }

    @Test
    void rejectsInvalidFingerprintAndOversizedText() {
        assertThrows(IllegalArgumentException.class, () ->
                new ServerSetupAuditStore.AuditRecord(1L,
                        ServerSetupAuditStore.Outcome.FAILED, "owner",
                        "not-a-hash", "b".repeat(64), "", ""));
        assertThrows(IllegalArgumentException.class, () -> record(1L, "x".repeat(513)));
    }

    @Test
    void refusesConcurrentAuditAppendWhenTheCrossProcessLockIsHeld() throws IOException {
        Path file = temporaryDirectory.resolve("setup-audit.bin");
        Path lockFile = temporaryDirectory.resolve("setup-audit.bin.lock");
        ServerSetupAuditStore store = new ServerSetupAuditStore(file);
        try (FileChannel channel = FileChannel.open(lockFile,
                StandardOpenOption.CREATE, StandardOpenOption.WRITE);
             FileLock ignored = channel.lock()) {
            assertThrows(IOException.class, () -> store.append(record(100L, "concurrent append")));
        }
    }

    @Test
    void rejectsSymbolicLinkAuditStoreWhenSupported() throws IOException {
        Path real = temporaryDirectory.resolve("real.bin");
        Path link = temporaryDirectory.resolve("linked.bin");
        Files.write(real, new byte[] {1});
        try {
            Files.createSymbolicLink(link, real.getFileName());
        } catch (UnsupportedOperationException | SecurityException | IOException unavailable) {
            return;
        }
        ServerSetupAuditStore store = new ServerSetupAuditStore(link);
        assertThrows(IOException.class, store::load);
    }
}
