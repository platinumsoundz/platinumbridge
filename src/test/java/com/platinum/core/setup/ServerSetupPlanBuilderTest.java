package com.platinum.core.setup;

import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ServerSetupPlanBuilderTest {
    @Test
    void buildsPreviewFromExplicitProposalsWithoutChangingSnapshot() {
        ServerSetupSnapshot snapshot = new ServerSetupSnapshot(Map.of(
                "core.spawn-village.mode", "WORLD_SPAWN",
                "core.spawn-village.respawn-mode", "WORLD_DEFAULT"));
        Map<String, ServerSetupPlanBuilder.Proposal> proposals = Map.of(
                "core.spawn-village.mode",
                new ServerSetupPlanBuilder.Proposal("CUSTOM", "Use the configured safe arrival point."),
                "core.spawn-village.respawn-mode",
                new ServerSetupPlanBuilder.Proposal("WORLD_DEFAULT", "Preserve bed and anchor respawns."));

        ServerSetupPlan plan = ServerSetupPlanBuilder.build(
                ServerSetupProfile.SURVIVAL, snapshot, proposals);

        assertEquals(2, plan.changes().size());
        assertEquals(1, plan.effectiveChangeCount());
        assertTrue(plan.requiresOwnerConfirmation());
        assertEquals("WORLD_SPAWN", snapshot.valueOf("core.spawn-village.mode"));
    }

    @Test
    void rejectsProposalForSettingNotCaptured() {
        ServerSetupSnapshot snapshot = new ServerSetupSnapshot(
                Map.of("core.spawn-village.mode", "WORLD_SPAWN"));
        Map<String, ServerSetupPlanBuilder.Proposal> proposals = Map.of(
                "core.spawn-village.respawn-mode",
                new ServerSetupPlanBuilder.Proposal("SERVER_SPAWN", "Owner-selected server respawn."));

        assertThrows(IllegalArgumentException.class,
                () -> ServerSetupPlanBuilder.build(ServerSetupProfile.CUSTOM, snapshot, proposals));
    }

    @Test
    void rejectsUnsupportedProposalEvenIfSnapshotIsOtherwiseValid() {
        ServerSetupSnapshot snapshot = new ServerSetupSnapshot(
                Map.of("core.spawn-village.mode", "WORLD_SPAWN"));
        Map<String, ServerSetupPlanBuilder.Proposal> proposals = new LinkedHashMap<>();
        proposals.put("core.modules.trade.enabled",
                new ServerSetupPlanBuilder.Proposal("true", "Enable trading."));

        assertThrows(IllegalArgumentException.class,
                () -> ServerSetupPlanBuilder.build(ServerSetupProfile.RPG, snapshot, proposals));
    }

    @Test
    void emptyProposalSetProducesNoOpPlan() {
        ServerSetupSnapshot snapshot = new ServerSetupSnapshot(
                Map.of("core.spawn-village.mode", "WORLD_SPAWN"));
        ServerSetupPlan plan = ServerSetupPlanBuilder.build(
                ServerSetupProfile.CUSTOM, snapshot, Map.of());

        assertTrue(plan.changes().isEmpty());
        assertFalse(plan.hasEffectiveChanges());
        assertFalse(plan.requiresOwnerConfirmation());
    }
}
