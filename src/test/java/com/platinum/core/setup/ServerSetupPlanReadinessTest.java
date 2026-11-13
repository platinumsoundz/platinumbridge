package com.platinum.core.setup;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ServerSetupPlanReadinessTest {
    private ServerSetupSnapshot snapshot(String spawnMode) {
        return new ServerSetupSnapshot(Map.of(
                "core.spawn-village.mode", spawnMode,
                "core.spawn-village.respawn-mode", "WORLD_DEFAULT",
                "core.spawn-village.spawn-location.world", "world",
                "core.spawn-village.spawn-location.x", "0",
                "core.spawn-village.spawn-location.y", "80",
                "core.spawn-village.spawn-location.z", "0",
                "core.spawn-village.spawn-location.yaw", "0",
                "core.spawn-village.spawn-location.pitch", "0"));
    }

    private ServerSetupPlan plan() {
        return new ServerSetupPlan(ServerSetupProfile.CUSTOM, List.of(
                new ServerSetupChange("core.spawn-village.mode", "WORLD_SPAWN", "CUSTOM",
                        "Use the configured safe arrival.")));
    }

    private ServerSetupApprovalSet approvalFor(ServerSetupPlan plan, ServerSetupSnapshot snapshot) {
        return new ServerSetupApprovalSet(List.of(new ServerSetupApproval(
                "core.spawn-village.mode", plan.previewFingerprint(), snapshot.snapshotFingerprint(),
                "owner-uuid", 1_800_000_000_000L)));
    }

    @Test
    void readinessRequiresFreshSnapshotAndMatchingOwnerApproval() {
        ServerSetupSnapshot snapshot = snapshot("WORLD_SPAWN");
        ServerSetupPlan plan = plan();
        ServerSetupApprovalSet approvals = approvalFor(plan, snapshot);

        ServerSetupPlanReadiness.ReadinessResult result =
                ServerSetupPlanReadiness.check(plan, snapshot, approvals, "owner-uuid");

        assertTrue(result.isReady());
        assertTrue(result.blockers().isEmpty());
    }

    @Test
    void changedCurrentValueBlocksOldPreview() {
        ServerSetupSnapshot original = snapshot("WORLD_SPAWN");
        ServerSetupPlan plan = plan();
        ServerSetupApprovalSet approvals = approvalFor(plan, original);

        ServerSetupPlanReadiness.ReadinessResult result =
                ServerSetupPlanReadiness.check(plan, snapshot("VILLAGE_HUB"), approvals, "owner-uuid");

        assertFalse(result.isReady());
        assertTrue(result.blockers().stream().anyMatch(message -> message.contains("changed since preview")));
    }

    @Test
    void missingApprovalOrWrongOwnerBlocksReadiness() {
        ServerSetupSnapshot snapshot = snapshot("WORLD_SPAWN");
        ServerSetupPlan plan = plan();

        assertFalse(ServerSetupPlanReadiness.check(
                plan, snapshot, new ServerSetupApprovalSet(List.of()), "owner-uuid").isReady());
        assertFalse(ServerSetupPlanReadiness.check(
                plan, snapshot, approvalFor(plan, snapshot), "other-owner").isReady());
    }

    @Test
    void invalidProposedSpawnModeBlocksReadiness() {
        ServerSetupSnapshot snapshot = snapshot("WORLD_SPAWN");
        ServerSetupPlan plan = new ServerSetupPlan(ServerSetupProfile.CUSTOM, List.of(
                new ServerSetupChange("core.spawn-village.mode", "WORLD_SPAWN", "INVALID",
                        "Invalid test proposal.")));
        ServerSetupApprovalSet approvals = approvalFor(plan, snapshot);

        ServerSetupPlanReadiness.ReadinessResult result =
                ServerSetupPlanReadiness.check(plan, snapshot, approvals, "owner-uuid");

        assertFalse(result.isReady());
        assertTrue(result.blockers().stream().anyMatch(message -> message.contains("Unsupported spawn mode")));
    }

    @Test
    void noOpPlanDoesNotRequireIndividualApproval() {
        ServerSetupSnapshot snapshot = snapshot("WORLD_SPAWN");
        ServerSetupPlan plan = new ServerSetupPlan(ServerSetupProfile.SURVIVAL, List.of(
                new ServerSetupChange("core.spawn-village.mode",
                        "WORLD_SPAWN", "WORLD_SPAWN", "Keep the current mode.")));

        assertTrue(ServerSetupPlanReadiness.check(
                plan, snapshot, new ServerSetupApprovalSet(List.of()), "owner-uuid").isReady());
    }
}
