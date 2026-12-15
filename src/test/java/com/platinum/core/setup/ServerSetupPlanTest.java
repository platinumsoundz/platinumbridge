package com.platinum.core.setup;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ServerSetupPlanTest {
    @Test
    void planIsImmutableAndCountsOnlyEffectiveDifferences() {
        List<ServerSetupChange> source = new ArrayList<>();
        source.add(new ServerSetupChange("core.spawn.mode", "WORLD_SPAWN", "CUSTOM",
                "Use the owner-selected arrival point."));
        source.add(new ServerSetupChange("core.modules.trade.enabled", "false", "false",
                "Keep trading disabled until its acceptance gate is met."));

        ServerSetupPlan plan = new ServerSetupPlan(ServerSetupProfile.SURVIVAL, source);
        source.clear();

        assertEquals(2, plan.changes().size());
        assertTrue(plan.isPreviewOnly());
        assertTrue(plan.hasEffectiveChanges());
        assertTrue(plan.requiresOwnerConfirmation());
        assertEquals(1, plan.effectiveChangeCount());
        assertThrows(UnsupportedOperationException.class, () -> plan.changes().clear());
    }

    @Test
    void unchangedValuesDoNotRequireApproval() {
        ServerSetupChange unchanged = new ServerSetupChange(
                "core.spawn.mode", "WORLD_SPAWN", "WORLD_SPAWN", "Keep the current safe default.");
        ServerSetupPlan plan = new ServerSetupPlan(ServerSetupProfile.CUSTOM, List.of(unchanged));

        assertFalse(unchanged.isEffectiveChange());
        assertFalse(unchanged.requiresOwnerConfirmation());
        assertFalse(plan.hasEffectiveChanges());
        assertFalse(plan.requiresOwnerConfirmation());
        assertEquals(0, plan.effectiveChangeCount());
    }

    @Test
    void duplicateSettingPathsAreRejected() {
        ServerSetupChange first = new ServerSetupChange("core.spawn.mode", "WORLD_SPAWN", "CUSTOM", "Reason one.");
        ServerSetupChange second = new ServerSetupChange("core.spawn.mode", "CUSTOM", "WORLD_SPAWN", "Reason two.");

        assertThrows(IllegalArgumentException.class,
                () -> new ServerSetupPlan(ServerSetupProfile.CUSTOM, List.of(first, second)));
    }

    @Test
    void invalidChangeFieldsAreRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new ServerSetupChange(" ", "a", "b", "Reason."));
        assertThrows(IllegalArgumentException.class,
                () -> new ServerSetupChange("core.spawn.mode", "a", "b", " "));
        assertThrows(NullPointerException.class,
                () -> new ServerSetupChange("core.spawn.mode", null, "b", "Reason."));
    }

    @Test
    void fingerprintIsStableAcrossOrderingButChangesWithPlanContent() {
        ServerSetupChange spawn = new ServerSetupChange(
                "core.spawn.mode", "WORLD_SPAWN", "CUSTOM", "Use the configured safe arrival.");
        ServerSetupChange respawn = new ServerSetupChange(
                "core.spawn.respawn-mode", "WORLD_DEFAULT", "SERVER_SPAWN", "Use server arrival on respawn.");

        ServerSetupPlan first = new ServerSetupPlan(ServerSetupProfile.SURVIVAL, List.of(spawn, respawn));
        ServerSetupPlan reordered = new ServerSetupPlan(ServerSetupProfile.SURVIVAL, List.of(respawn, spawn));
        ServerSetupPlan changed = new ServerSetupPlan(ServerSetupProfile.SURVIVAL, List.of(
                new ServerSetupChange("core.spawn.mode", "WORLD_SPAWN", "CUSTOM", "A different explanation."),
                respawn));

        assertEquals(first.previewFingerprint(), reordered.previewFingerprint());
        assertNotEquals(first.previewFingerprint(), changed.previewFingerprint());
        assertEquals(64, first.previewFingerprint().length());
    }
}
