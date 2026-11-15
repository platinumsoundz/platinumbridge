package com.platinum.core.economy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.Assumptions;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class NativeEconomyProviderStorageTest {

    @TempDir
    Path temporaryDirectory;

    @Test
    void acceptsSmallRegularSnapshotFiles() throws Exception {
        Path snapshot = temporaryDirectory.resolve("balances.yml");
        Files.writeString(snapshot, "balances: {}\n");

        assertDoesNotThrow(() -> NativeEconomyProvider.validateSnapshotFile(snapshot));
    }

    @Test
    void rejectsSnapshotsAboveTheConfiguredSizeLimit() throws Exception {
        Path snapshot = temporaryDirectory.resolve("balances.yml");
        try (FileChannel channel = FileChannel.open(snapshot,
                StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE)) {
            channel.position(NativeEconomyProvider.MAX_SNAPSHOT_BYTES);
            channel.write(ByteBuffer.wrap(new byte[] { 0 }));
        }

        assertThrows(IOException.class, () -> NativeEconomyProvider.validateSnapshotFile(snapshot));
    }

    @Test
    void rejectsSymbolicLinkSnapshotPaths() throws Exception {
        Path outside = temporaryDirectory.resolve("outside.yml");
        Path linked = temporaryDirectory.resolve("balances.yml");
        Files.writeString(outside, "balances: {}\n");
        try {
            Files.createSymbolicLink(linked, outside.getFileName());
        } catch (UnsupportedOperationException | SecurityException | IOException unsupported) {
            Assumptions.assumeTrue(false, "Symbolic links are not supported in this test environment.");
            return;
        }

        assertThrows(IOException.class, () -> NativeEconomyProvider.validateSnapshotFile(linked));
    }
}
