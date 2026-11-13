package com.platinum.core.setup;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

class ServerSetupConfigBackupStoreTest {
    @TempDir
    Path temporaryDirectory;

    @Test
    void createsAndVerifiesExactConfigurationCopy() throws IOException {
        Path config = temporaryDirectory.resolve("config.yml");
        byte[] original = "core:\n  enabled: true\n".getBytes(java.nio.charset.StandardCharsets.UTF_8);
        Files.write(config, original);
        ServerSetupConfigBackupStore store =
                new ServerSetupConfigBackupStore(temporaryDirectory.resolve("backups"));

        Path backupPath = store.createBackup(config);
        ServerSetupConfigBackupStore.Backup backup = store.readVerified(backupPath);

        assertArrayEquals(original, backup.content());
        assertEquals("config.yml", backup.sourceFileName());
        assertEquals(64, backup.sha256().length());
        assertEquals(1, store.listBackups().size());
        assertArrayEquals(original, Files.readAllBytes(config));
    }

    @Test
    void rejectsModifiedBackupPayload() throws IOException {
        Path config = temporaryDirectory.resolve("config.yml");
        Files.writeString(config, "safe: true\n");
        ServerSetupConfigBackupStore store =
                new ServerSetupConfigBackupStore(temporaryDirectory.resolve("backups"));
        Path backup = store.createBackup(config);
        byte[] bytes = Files.readAllBytes(backup);
        bytes[bytes.length - 1] ^= 1;
        Files.write(backup, bytes);

        assertThrows(IOException.class, () -> store.readVerified(backup));
    }

    @Test
    void rejectsSymbolicLinkConfigurationSourceWhenSupported() throws IOException {
        Path real = temporaryDirectory.resolve("real.yml");
        Path link = temporaryDirectory.resolve("linked.yml");
        Files.writeString(real, "safe: true\n");
        try {
            Files.createSymbolicLink(link, real.getFileName());
        } catch (UnsupportedOperationException | SecurityException | IOException unavailable) {
            return;
        }
        ServerSetupConfigBackupStore store =
                new ServerSetupConfigBackupStore(temporaryDirectory.resolve("backups"));

        assertThrows(IOException.class, () -> store.createBackup(link));
    }

    @Test
    void backupContentAccessorReturnsDefensiveCopy() throws IOException {
        Path config = temporaryDirectory.resolve("config.yml");
        Files.writeString(config, "safe: true\n");
        ServerSetupConfigBackupStore store =
                new ServerSetupConfigBackupStore(temporaryDirectory.resolve("backups"));
        var backup = store.readVerified(store.createBackup(config));
        byte[] first = backup.content();
        first[0] ^= 1;

        assertFalse(Arrays.equals(first, backup.content()));
    }

    @Test
    void refusesOversizedConfigurationBeforeBackup() throws IOException {
        Path config = temporaryDirectory.resolve("large.yml");
        try (var output = Files.newOutputStream(config)) {
            output.write(new byte[1]);
            output.write(new byte[0]);
        }
        // The explicit upper-bound branch is exercised by a sparse file without loading it.
        try (var channel = java.nio.channels.FileChannel.open(config,
                java.nio.file.StandardOpenOption.WRITE)) {
            channel.position(ServerSetupConfigBackupStore.MAX_CONFIG_BYTES);
            channel.write(java.nio.ByteBuffer.wrap(new byte[] {1}));
        }
        ServerSetupConfigBackupStore store =
                new ServerSetupConfigBackupStore(temporaryDirectory.resolve("backups"));

        assertThrows(IOException.class, () -> store.createBackup(config));
    }
}
