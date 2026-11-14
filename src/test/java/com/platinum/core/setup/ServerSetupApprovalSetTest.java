package com.platinum.core.setup;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ServerSetupApprovalSetTest {
    private ServerSetupSnapshot snapshot(String mode) {
        return new ServerSetupSnapshot(Map.of(
                "core.spawn-village.mode", mode,
                "core.spawn-village.respawn-mode", "WORLD_DEFAULT"));
    }

    private ServerSetupPlan plan(String reason) {
        return new ServerSetupPlan(ServerSetupProfile.SURVIVAL, List.of(
                new ServerSetupChange("core.spawn-village.mode", "WORLD_SPAWN", "CUSTOM", reason),
                new ServerSetupChange("core.spawn-village.respawn-mode",
                        "WORLD_DEFAULT", "WORLD_DEFAULT", "Preserve vanilla respawns.")));
    }

    private ServerSetupApproval approval(
            ServerSetupPlan plan, ServerSetupSnapshot snapshot, String path) {
        return new ServerSetupApproval(path, plan.previewFingerprint(),
                snapshot.snapshotFingerprint(), "owner-uuid", 1_800_000_000_000L);
    }

    @Test
    void requiresAnIndividualApprovalForEveryEffectiveChange() {
        ServerSetupSnapshot snapshot = snapshot("WORLD_SPAWN");
        ServerSetupPlan plan = plan("Use the configured safe arrival.");
        ServerSetupApprovalSet none = new ServerSetupApprovalSet(List.of());
        ServerSetupApprovalSet one = new ServerSetupApprovalSet(List.of(
                approval(plan, snapshot, "core.spawn-village.mode")));

        assertFalse(none.fullyApprovesWithin(plan, snapshot, "owner-uuid", 1_800_000_000_000L, 10_000_000L));
        assertEquals(0, none.matchingApprovalCount(plan, snapshot, "owner-uuid", 1_800_000_000_000L, 10_000_000L));
        assertTrue(one.fullyApprovesWithin(plan, snapshot, "owner-uuid", 1_800_000_000_000L, 10_000_000L));
        assertEquals(1, one.matchingApprovalCount(plan, snapshot, "owner-uuid", 1_800_000_000_000L, 10_000_000L));
    }

    @Test
    void approvalsExpireWhenPlanOrSnapshotChanges() {
        ServerSetupSnapshot snapshot = snapshot("WORLD_SPAWN");
        ServerSetupPlan original = plan("Use the configured safe arrival.");
        ServerSetupApprovalSet approvals = new ServerSetupApprovalSet(List.of(
                approval(original, snapshot, "core.spawn-village.mode")));

        assertFalse(approvals.fullyApprovesWithin(plan("Different proposed reason."), snapshot, "owner-uuid", 1_800_000_000_000L, 10_000_000L));
        assertFalse(approvals.fullyApprovesWithin(original, snapshot("CUSTOM"), "owner-uuid", 1_800_000_000_000L, 10_000_000L));
    }

    @Test
    void noOpPlanNeedsNoApproval() {
        ServerSetupSnapshot snapshot = snapshot("WORLD_SPAWN");
        ServerSetupPlan noOp = new ServerSetupPlan(ServerSetupProfile.CUSTOM, List.of(
                new ServerSetupChange("core.spawn-village.mode",
                        "WORLD_SPAWN", "WORLD_SPAWN", "Keep current mode.")));

        assertTrue(new ServerSetupApprovalSet(List.of()).fullyApprovesWithin(noOp, snapshot, "owner-uuid", 1_800_000_000_000L, 10_000_000L));
    }

    @Test
    void approvalsFromAnotherOwnerDoNotCount() {
        ServerSetupSnapshot snapshot = snapshot("WORLD_SPAWN");
        ServerSetupPlan plan = plan("Use the configured safe arrival.");
        ServerSetupApprovalSet approvals = new ServerSetupApprovalSet(List.of(
                approval(plan, snapshot, "core.spawn-village.mode")));

        assertFalse(approvals.fullyApprovesWithin(plan, snapshot, "different-owner", 1_800_000_000_000L, 10_000_000L));
        assertEquals(0, approvals.matchingApprovalCount(plan, snapshot, "different-owner"));
    }

    @Test
    void approvalRequiresValidIdentityAndDigest() {
        assertThrows(IllegalArgumentException.class,
                () -> new ServerSetupApproval("core.spawn-village.mode", "bad",
                        "a".repeat(64), "owner", 1));
        assertThrows(IllegalArgumentException.class,
                () -> new ServerSetupApproval("core.spawn-village.mode", "a".repeat(64),
                        "b".repeat(64), "owner", 0));
        assertThrows(IllegalArgumentException.class,
                () -> new ServerSetupApproval(" ", "a".repeat(64),
                        "b".repeat(64), "owner", 1));
    }

    @Test
    void duplicateApprovalForSamePlanSnapshotAndSettingIsRejected() {
        ServerSetupSnapshot snapshot = snapshot("WORLD_SPAWN");
        ServerSetupPlan plan = plan("Use the configured safe arrival.");
        ServerSetupApproval first = approval(plan, snapshot, "core.spawn-village.mode");
        ServerSetupApproval second = approval(plan, snapshot, "core.spawn-village.mode");

        assertThrows(IllegalArgumentException.class,
                () -> new ServerSetupApprovalSet(List.of(first, second)));
    }
}
