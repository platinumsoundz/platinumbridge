package com.platinum.core.setup;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ServerSetupApprovalStoreTest {
    @TempDir
    Path temporaryDirectory;

    private ServerSetupApprovalSet approvals() {
        ServerSetupSnapshot snapshot = new ServerSetupSnapshot(Map.of(
                "core.spawn-village.mode", "WORLD_SPAWN",
                "core.spawn-village.respawn-mode", "WORLD_DEFAULT"));
        ServerSetupPlan plan = new ServerSetupPlan(ServerSetupProfile.CUSTOM, List.of(
                new ServerSetupChange("core.spawn-village.mode", "WORLD_SPAWN", "CUSTOM",
                        "Owner-approved staging change.")));
        return new ServerSetupApprovalSet(List.of(new ServerSetupApproval(
                "core.spawn-village.mode", plan.previewFingerprint(),
                snapshot.snapshotFingerprint(), "owner-uuid", 1_800_000_000_000L)));
    }

    @Test
    void missingStoreLoadsAsEmpty() throws IOException {
        ServerSetupApprovalStore store = new ServerSetupApprovalStore(
                temporaryDirectory.resolve("setup-approvals.bin"));

        assertTrue(store.load().approvals().isEmpty());
    }

    @Test
    void savesAndReloadsApprovalRecords() throws IOException {
        ServerSetupApprovalStore store = new ServerSetupApprovalStore(
                temporaryDirectory.resolve("setup-approvals.bin"));
        ServerSetupApprovalSet expected = approvals();

        store.save(expected);

        assertEquals(expected, store.load());
    }

    @Test
    void malformedStoreFailsClosed() throws IOException {
        Path file = temporaryDirectory.resolve("broken.bin");
        Files.write(file, new byte[] {1, 2, 3, 4});

        assertThrows(IOException.class, () -> new ServerSetupApprovalStore(file).load());
    }

    @Test
    void symbolicLinkStoreIsRejectedWhenSupported() throws IOException {
        Path target = temporaryDirectory.resolve("target.bin");
        Path link = temporaryDirectory.resolve("linked.bin");
        Files.write(target, new byte[] {1});
        try {
            Files.createSymbolicLink(link, target.getFileName());
        } catch (UnsupportedOperationException | SecurityException | IOException unavailable) {
            return;
        }

        assertThrows(IOException.class, () -> new ServerSetupApprovalStore(link).load());
        assertThrows(IOException.class, () -> new ServerSetupApprovalStore(link).save(approvals()));
    }

    @Test
    void symbolicLinkParentDirectoryIsRejectedWhenSupported() throws IOException {
        Path realDirectory = temporaryDirectory.resolve("real");
        Files.createDirectory(realDirectory);
        Path linkedDirectory = temporaryDirectory.resolve("linked");
        try {
            Files.createSymbolicLink(linkedDirectory, realDirectory.getFileName());
        } catch (UnsupportedOperationException | SecurityException | IOException unavailable) {
            return;
        }
        ServerSetupApprovalStore store = new ServerSetupApprovalStore(
                linkedDirectory.resolve("setup-approvals.bin"));

        assertThrows(IOException.class, store::load);
        assertThrows(IOException.class, () -> store.save(approvals()));
    }

    @Test
    void storeRejectsUnexpectedTrailingBytes() throws IOException {
        Path file = temporaryDirectory.resolve("trailing.bin");
        ServerSetupApprovalStore store = new ServerSetupApprovalStore(file);
        store.save(new ServerSetupApprovalSet(List.of()));
        Files.write(file, new byte[] {99}, java.nio.file.StandardOpenOption.APPEND);

        assertThrows(IOException.class, store::load);
    }
}
