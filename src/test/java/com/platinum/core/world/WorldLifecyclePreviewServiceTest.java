package com.platinum.core.world;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class WorldLifecyclePreviewServiceTest {
    @TempDir Path temporary;

    @Test void composesManagedPathAndLiveSnapshotWithoutMutation() throws Exception {
        Path root = Files.createDirectory(temporary.resolve("managed"));
        Path existing = Files.createDirectory(root.resolve("resource"));
        WorldLifecyclePreviewService service = new WorldLifecyclePreviewService(root,
                (operation, name, path) -> new WorldLifecycleRules.Snapshot(
                        true, false, 0, 0, 0, 0, false, true, true, true));

        var result = service.preview(WorldLifecycleRules.Operation.RESET, "resource");

        assertTrue(result.path().permitted());
        assertTrue(result.preview().permitted());
        assertTrue(result.preview().requiresOwnerConfirmation());
        assertEquals(existing, result.path().path());
        assertTrue(Files.exists(existing));
    }

    @Test void rejectsUnsafePathBeforeCallingSnapshotProvider() throws Exception {
        Path root = Files.createDirectory(temporary.resolve("managed"));
        boolean[] called = {false};
        WorldLifecyclePreviewService service = new WorldLifecyclePreviewService(root,
                (operation, name, path) -> { called[0] = true; return null; });

        var result = service.preview(WorldLifecycleRules.Operation.CREATE, "../outside");

        assertFalse(result.path().permitted());
        assertFalse(called[0]);
        assertFalse(result.permittedForOwnerReview());
    }

    @Test void missingDestructiveTargetCannotBecomePermitted() throws Exception {
        Path root = Files.createDirectory(temporary.resolve("managed"));
        WorldLifecyclePreviewService service = new WorldLifecyclePreviewService(root,
                (operation, name, path) -> new WorldLifecycleRules.Snapshot(
                        false, false, 0, 0, 0, 0, false, true, true, true));

        var result = service.preview(WorldLifecycleRules.Operation.DELETE, "missing");

        assertFalse(result.preview().permitted());
        assertFalse(result.permittedForOwnerReview());
    }

    @Test void unavailableLiveSnapshotFailsClosed() throws Exception {
        Path root = Files.createDirectory(temporary.resolve("managed"));
        Files.createDirectory(root.resolve("existing"));
        WorldLifecyclePreviewService service = new WorldLifecyclePreviewService(root,
                (operation, name, path) -> { throw new IllegalStateException("snapshot unavailable"); });

        var result = service.preview(WorldLifecycleRules.Operation.EXPORT, "existing");

        assertFalse(result.preview().permitted());
        assertFalse(result.permittedForOwnerReview());
    }
}
