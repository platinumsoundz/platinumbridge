package com.platinum.core.setup;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ServerSetupDurableConfigWriterTest {
    @TempDir
    Path directory;

    private static final long NOW = 20_000L;
    private static final String OWNER = "configured-owner";
    private static final String MODE = "core.spawn-village.mode";

    private ServerSetupSnapshot parse(byte[] bytes) throws Exception {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.loadFromString(new String(bytes, StandardCharsets.UTF_8));
        return ServerSetupSnapshotReader.capture(yaml);
    }

    private byte[] originalYaml() {
        return ("core:\n  spawn-village:\n    mode: WORLD_SPAWN\n"
                + "    respawn-mode: WORLD_DEFAULT\n"
                + "    spawn-location:\n      world: world\n      x: 1\n      y: 64\n"
                + "      z: 2\n      yaw: 0\n      pitch: 0\n")
                .getBytes(StandardCharsets.UTF_8);
    }

    @Test
    void atomicallySavesOnlyThePreparedAndVerifiedCandidate() throws Exception {
        Path configFile = directory.resolve("config.yml");
        byte[] original = originalYaml();
        Files.write(configFile, original);
        var capture = ServerSetupConfigCapture.capture(configFile, this::parse,
                ServerSetupSnapshot::snapshotFingerprint);
        ServerSetupSnapshot snapshot = capture.snapshot();
        ServerSetupPlan plan = ServerSetupPlanBuilder.build(ServerSetupProfile.SURVIVAL,
                snapshot, Map.of(MODE, new ServerSetupPlanBuilder.Proposal(
                        "CUSTOM", "Owner-approved setup change.")));
        var approval = new ServerSetupApproval(MODE, plan.previewFingerprint(),
                snapshot.snapshotFingerprint(), OWNER, NOW);
        var prepared = ServerSetupConfigurationWriter.prepare(plan, snapshot,
                new ServerSetupApprovalSet(List.of(approval)), OWNER, NOW + 1);
        assertTrue(prepared.ready());

        YamlConfiguration candidate = new YamlConfiguration();
        candidate.loadFromString(new String(capture.sourceBytes(), StandardCharsets.UTF_8));
        ServerSetupConfigurationWriter.applyToCandidate(candidate, prepared.preparedWrite(), NOW + 2);
        byte[] serialized = candidate.saveToString().getBytes(StandardCharsets.UTF_8);
        var backupStore = new ServerSetupConfigBackupStore(directory.resolve("backups"));
        Path backupFile = backupStore.createBackup(capture);
        var gate = new ServerSetupFinalExecutionGate.Result(true, List.of(), OWNER,
                plan.previewFingerprint(), snapshot.snapshotFingerprint(), capture.sourceSha256(),
                backupFile.getFileName().toString(), capture.sourceSha256());

        var saved = ServerSetupDurableConfigWriter.save(capture, gate,
                prepared.preparedWrite(), backupStore, backupFile, serialized, this::parse, NOW + 3);

        assertEquals(sha256(original), saved.previousSha256());
        assertEquals(sha256(serialized), saved.writtenSha256());
        assertArrayEquals(serialized, Files.readAllBytes(configFile));
        assertEquals("CUSTOM", parse(Files.readAllBytes(configFile)).valueOf(MODE));
        assertTrue(Files.exists(directory.resolve("config.yml.platinumbridge-setup.lock")));
    }

    @Test
    void rejectsChangedLiveFileWithoutReplacingIt() throws Exception {
        Path configFile = directory.resolve("config.yml");
        Files.write(configFile, originalYaml());
        var capture = ServerSetupConfigCapture.capture(configFile, this::parse,
                ServerSetupSnapshot::snapshotFingerprint);
        ServerSetupSnapshot snapshot = capture.snapshot();
        ServerSetupPlan noOp = ServerSetupPlanBuilder.build(ServerSetupProfile.SURVIVAL, snapshot, Map.of());
        var prepared = ServerSetupConfigurationWriter.prepare(noOp, snapshot,
                new ServerSetupApprovalSet(List.of()), OWNER, NOW + 1);
        var backupStore = new ServerSetupConfigBackupStore(directory.resolve("backups"));
        Path backupFile = backupStore.createBackup(capture);
        byte[] changed = (new String(capture.sourceBytes(), StandardCharsets.UTF_8) + "# external edit\n")
                .getBytes(StandardCharsets.UTF_8);
        Files.write(configFile, changed);
        var gate = new ServerSetupFinalExecutionGate.Result(true, List.of(), OWNER,
                noOp.previewFingerprint(), snapshot.snapshotFingerprint(), capture.sourceSha256(),
                backupFile.getFileName().toString(), capture.sourceSha256());

        assertThrows(java.io.IOException.class, () -> ServerSetupDurableConfigWriter.save(
                capture, gate, prepared.preparedWrite(), backupStore, backupFile,
                changed, this::parse, NOW + 2));
        assertArrayEquals(changed, Files.readAllBytes(configFile));
    }

    @Test
    void rejectsCandidateWithUnapprovedSnapshotValues() throws Exception {
        Path configFile = directory.resolve("config.yml");
        Files.write(configFile, originalYaml());
        var capture = ServerSetupConfigCapture.capture(configFile, this::parse,
                ServerSetupSnapshot::snapshotFingerprint);
        ServerSetupSnapshot snapshot = capture.snapshot();
        ServerSetupPlan noOp = ServerSetupPlanBuilder.build(ServerSetupProfile.SURVIVAL, snapshot, Map.of());
        var prepared = ServerSetupConfigurationWriter.prepare(noOp, snapshot,
                new ServerSetupApprovalSet(List.of()), OWNER, NOW + 1);
        byte[] altered = (new String(capture.sourceBytes(), StandardCharsets.UTF_8)
                .replace("WORLD_SPAWN", "CUSTOM")).getBytes(StandardCharsets.UTF_8);
        var backupStore = new ServerSetupConfigBackupStore(directory.resolve("backups"));
        Path backupFile = backupStore.createBackup(capture);
        var gate = new ServerSetupFinalExecutionGate.Result(true, List.of(), OWNER,
                noOp.previewFingerprint(), snapshot.snapshotFingerprint(), capture.sourceSha256(),
                backupFile.getFileName().toString(), capture.sourceSha256());

        assertThrows(java.io.IOException.class, () -> ServerSetupDurableConfigWriter.save(
                capture, gate, prepared.preparedWrite(), backupStore, backupFile,
                altered, this::parse, NOW + 2));
        assertArrayEquals(capture.sourceBytes(), Files.readAllBytes(configFile));
    }

    private static String sha256(byte[] bytes) throws Exception {
        return java.util.HexFormat.of().formatHex(
                java.security.MessageDigest.getInstance("SHA-256").digest(bytes));
    }
}
