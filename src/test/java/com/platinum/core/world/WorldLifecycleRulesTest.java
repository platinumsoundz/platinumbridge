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
    void importRequiresManagedReadableSourceAndExportRequiresUnloadedSource() {
        var invalidImport = new WorldLifecycleRules.Snapshot(false, false, 0, 0, 0, 0,
                false, false, false, false);
        assertFalse(WorldLifecycleRules.preview(
                WorldLifecycleRules.Operation.IMPORT, "archive", invalidImport).permitted());

        var loadedExport = new WorldLifecycleRules.Snapshot(true, true, 0, 0, 0, 0,
                false, false, true, true);
        assertFalse(WorldLifecycleRules.preview(
                WorldLifecycleRules.Operation.EXPORT, "resource", loadedExport).permitted());
    }

    @Test
    void invalidNamesAndMissingSnapshotsFailClosed() {
        assertFalse(WorldLifecycleRules.preview(
                WorldLifecycleRules.Operation.CREATE, "../world", safeExistingWorld()).permitted());
        assertFalse(WorldLifecycleRules.preview(
                WorldLifecycleRules.Operation.DELETE, "resource", null).permitted());
    }
}
