package com.platinum.core.world;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class WorldLifecycleRulesTest {
    private WorldLifecycleRules.Snapshot safeExistingWorld() {
        return new WorldLifecycleRules.Snapshot(true, false, 0, 0, 0, 0,
                false, true, true, true);
    }

    @Test
    void createAndImportPreviewsRejectExistingTargets() {
        var snapshot = safeExistingWorld();
        assertFalse(WorldLifecycleRules.preview(
                WorldLifecycleRules.Operation.CREATE, "resource", snapshot).permitted());
        assertFalse(WorldLifecycleRules.preview(
                WorldLifecycleRules.Operation.IMPORT, "resource", snapshot).permitted());
    }

    @Test
    void destructivePreviewRequiresEmptyUnloadedUnprotectedWorldAndVerifiedBackup() {
        var allowed = WorldLifecycleRules.preview(
                WorldLifecycleRules.Operation.RESET, "resource", safeExistingWorld());
        assertTrue(allowed.permitted());
        assertTrue(allowed.destructive());
        assertTrue(allowed.requiresOwnerConfirmation());

        var unsafe = new WorldLifecycleRules.Snapshot(true, true, 2, 1, 1, 1,
                true, false, true, true);
        var blocked = WorldLifecycleRules.preview(
                WorldLifecycleRules.Operation.DELETE, "resource", unsafe);
        assertFalse(blocked.permitted());
        assertTrue(blocked.blockers().size() >= 7);
        assertTrue(blocked.requiresOwnerConfirmation());
    }

    @Test
    void importExportAndDestructiveOperationsRequireManagedReadableWorldPaths() {
        var outsideRoot = new WorldLifecycleRules.Snapshot(true, false, 0, 0, 0, 0,
                false, true, false, true);
        assertTrue(WorldLifecycleRules.preview(
                WorldLifecycleRules.Operation.IMPORT, "archive", outsideRoot)
                .blockers().contains("World source is outside the approved managed root."));
        assertTrue(WorldLifecycleRules.preview(
                WorldLifecycleRules.Operation.EXPORT, "resource", outsideRoot)
                .blockers().contains("World source is outside the approved managed root."));
        assertTrue(WorldLifecycleRules.preview(
                WorldLifecycleRules.Operation.DELETE, "resource", outsideRoot)
                .blockers().contains("World source is outside the approved managed root."));

        var unreadable = new WorldLifecycleRules.Snapshot(true, false, 0, 0, 0, 0,
                false, true, true, false);
        assertTrue(WorldLifecycleRules.preview(
                WorldLifecycleRules.Operation.RESET, "resource", unreadable)
                .blockers().contains("World source is not readable."));
    }

    @Test
    void exportRequiresExistingUnloadedEmptySource() {
        var loadedExport = new WorldLifecycleRules.Snapshot(true, true, 1, 0, 0, 0,
                false, false, true, true);
        var blocked = WorldLifecycleRules.preview(
                WorldLifecycleRules.Operation.EXPORT, "resource", loadedExport);
        assertFalse(blocked.permitted());
        assertTrue(blocked.blockers().contains("World must be safely unloaded before export."));
        assertTrue(blocked.blockers().contains("Players are still present in the world."));

        var activeClaim = new WorldLifecycleRules.Snapshot(true, false, 0, 1, 0, 0,
                false, true, true, true);
        assertTrue(WorldLifecycleRules.preview(
                WorldLifecycleRules.Operation.EXPORT, "resource", activeClaim)
                .blockers().contains("World still contains active property claims."));

        var activeEvent = new WorldLifecycleRules.Snapshot(true, false, 0, 0, 1, 0,
                false, true, true, true);
        assertTrue(WorldLifecycleRules.preview(
                WorldLifecycleRules.Operation.EXPORT, "resource", activeEvent)
                .blockers().contains("World still has active events or encounters."));
    }

    @Test
    void invalidNamesMissingSnapshotsAndInconsistentStateFailClosed() {
        assertFalse(WorldLifecycleRules.preview(
                WorldLifecycleRules.Operation.CREATE, "../world", safeExistingWorld()).permitted());
        assertFalse(WorldLifecycleRules.preview(
                WorldLifecycleRules.Operation.DELETE, "resource", null).permitted());

        var impossible = new WorldLifecycleRules.Snapshot(false, true, 0, 0, 0, 0,
                false, false, true, true);
        assertTrue(WorldLifecycleRules.preview(
                WorldLifecycleRules.Operation.CREATE, "resource", impossible)
                .blockers().contains("World state snapshot is inconsistent: a missing world cannot be loaded."));
    }
}
