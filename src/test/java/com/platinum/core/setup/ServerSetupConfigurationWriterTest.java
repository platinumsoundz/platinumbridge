package com.platinum.core.setup;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ServerSetupConfigurationWriterTest {
    private static final String OWNER = "configured-owner";
    private static final long APPROVED_AT = 10_000L;
    private static final String MODE = "core.spawn-village.mode";
    private static final String RESPAWN = "core.spawn-village.respawn-mode";
    private static final String WORLD = "core.spawn-village.spawn-location.world";
    private static final String X = "core.spawn-village.spawn-location.x";

    private ServerSetupSnapshot snapshot() {
        return new ServerSetupSnapshot(Map.of(
                MODE, "WORLD_SPAWN",
                RESPAWN, "WORLD_DEFAULT",
                WORLD, "world",
                X, "1",
                "core.spawn-village.spawn-location.y", "64",
                "core.spawn-village.spawn-location.z", "2",
                "core.spawn-village.spawn-location.yaw", "0",
                "core.spawn-village.spawn-location.pitch", "0"));
    }

    private YamlConfiguration candidate() {
        YamlConfiguration config = new YamlConfiguration();
        config.set(MODE, "WORLD_SPAWN");
        config.set(RESPAWN, "WORLD_DEFAULT");
        config.set(WORLD, "world");
        config.set(X, 1);
        config.set("core.spawn-village.spawn-location.y", 64);
        config.set("core.spawn-village.spawn-location.z", 2);
        config.set("core.spawn-village.spawn-location.yaw", 0);
        config.set("core.spawn-village.spawn-location.pitch", 0);
        return config;
    }

    private ServerSetupPlan plan(ServerSetupSnapshot snapshot, String path, String proposed) {
        return ServerSetupPlanBuilder.build(
                ServerSetupProfile.SURVIVAL,
                snapshot,
                Map.of(path, new ServerSetupPlanBuilder.Proposal(proposed, "Owner-approved setup change.")));
    }

    private ServerSetupApprovalSet approval(ServerSetupPlan plan, ServerSetupSnapshot snapshot, String path) {
        return new ServerSetupApprovalSet(java.util.List.of(new ServerSetupApproval(
                path, plan.previewFingerprint(), snapshot.snapshotFingerprint(), OWNER, APPROVED_AT)));
    }

    @Test
    void preparesAndAppliesOnlyApprovedAllowlistedValueToMemory() {
        ServerSetupSnapshot snapshot = snapshot();
        ServerSetupPlan plan = plan(snapshot, MODE, "CUSTOM");
        var prepared = ServerSetupConfigurationWriter.prepare(
                plan, snapshot, approval(plan, snapshot, MODE), OWNER, APPROVED_AT + 1);

        assertTrue(prepared.ready());
        assertEquals(java.util.List.of(MODE), prepared.preparedWrite().settingPaths());

        YamlConfiguration candidate = candidate();
        var result = ServerSetupConfigurationWriter.applyToCandidate(
                candidate, prepared.preparedWrite(), APPROVED_AT + 2);

        assertEquals("CUSTOM", candidate.getString(MODE));
        assertEquals("WORLD_DEFAULT", candidate.getString(RESPAWN));
        assertEquals(java.util.List.of(MODE), result.changedPaths());
        assertEquals(plan.previewFingerprint(), result.planFingerprint());
    }

    @Test
    void refusesMissingIndividualApprovalWithoutMutatingCandidate() {
        ServerSetupSnapshot snapshot = snapshot();
        ServerSetupPlan plan = plan(snapshot, MODE, "CUSTOM");
        var prepared = ServerSetupConfigurationWriter.prepare(
                plan, snapshot, new ServerSetupApprovalSet(java.util.List.of()), OWNER, APPROVED_AT + 1);
        YamlConfiguration candidate = candidate();
        String before = candidate.saveToString();

        assertFalse(prepared.ready());
        assertNull(prepared.preparedWrite());
        assertFalse(prepared.blockers().isEmpty());
        assertEquals(before, candidate.saveToString());
    }

    @Test
    void rejectsCandidateWhoseSnapshotChangedAfterPreparation() {
        ServerSetupSnapshot snapshot = snapshot();
        ServerSetupPlan plan = plan(snapshot, MODE, "CUSTOM");
        var prepared = ServerSetupConfigurationWriter.prepare(
                plan, snapshot, approval(plan, snapshot, MODE), OWNER, APPROVED_AT + 1);
        YamlConfiguration candidate = candidate();
        candidate.set(RESPAWN, "SERVER_SPAWN");

        assertThrows(IllegalStateException.class, () ->
                ServerSetupConfigurationWriter.applyToCandidate(
                        candidate, prepared.preparedWrite(), APPROVED_AT + 2));
        assertEquals("WORLD_SPAWN", candidate.getString(MODE));
    }

    @Test
    void rejectsExpiredOrFuturePreparedWrite() {
        ServerSetupSnapshot snapshot = snapshot();
        ServerSetupPlan plan = plan(snapshot, MODE, "CUSTOM");
        var prepared = ServerSetupConfigurationWriter.prepare(
                plan, snapshot, approval(plan, snapshot, MODE), OWNER, APPROVED_AT + 1);
        YamlConfiguration candidate = candidate();

        assertThrows(IllegalStateException.class, () ->
                ServerSetupConfigurationWriter.applyToCandidate(
                        candidate, prepared.preparedWrite(), APPROVED_AT));
        assertThrows(IllegalStateException.class, () ->
                ServerSetupConfigurationWriter.applyToCandidate(
                        candidate, prepared.preparedWrite(),
                        APPROVED_AT + 1 + ServerSetupPlanReadiness.APPROVAL_VALIDITY_MILLIS + 1));
        assertEquals("WORLD_SPAWN", candidate.getString(MODE));
    }

    @Test
    void rejectsUnsupportedPathsAndInvalidCoordinates() {
        ServerSetupSnapshot snapshot = snapshot();
        ServerSetupPlan unsupported = new ServerSetupPlan(ServerSetupProfile.CUSTOM,
                java.util.List.of(new ServerSetupChange(
                        "core.modules.trade.enabled", "false", "true", "Enable trading.")));
        var unsupportedResult = ServerSetupConfigurationWriter.prepare(
                unsupported, snapshot, new ServerSetupApprovalSet(java.util.List.of()), OWNER, APPROVED_AT + 1);
        assertFalse(unsupportedResult.ready());

        ServerSetupPlan invalidCoordinate = plan(snapshot, X, "NaN");
        var invalidResult = ServerSetupConfigurationWriter.prepare(
                invalidCoordinate, snapshot, approval(invalidCoordinate, snapshot, X), OWNER, APPROVED_AT + 1);
        assertFalse(invalidResult.ready());
        assertTrue(invalidResult.blockers().stream().anyMatch(message -> message.contains("finite")));
    }

    @Test
    void noOpPlanNeedsNoApprovalAndProducesNoWrites() {
        ServerSetupSnapshot snapshot = snapshot();
        ServerSetupPlan noOp = ServerSetupPlanBuilder.build(
                ServerSetupProfile.SURVIVAL, snapshot, Map.of());
        var prepared = ServerSetupConfigurationWriter.prepare(
                noOp, snapshot, new ServerSetupApprovalSet(java.util.List.of()), OWNER, APPROVED_AT + 1);

        assertTrue(prepared.ready());
        assertTrue(prepared.preparedWrite().settingPaths().isEmpty());
    }
}
