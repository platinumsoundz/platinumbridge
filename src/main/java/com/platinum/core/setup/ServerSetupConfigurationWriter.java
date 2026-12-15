package com.platinum.core.setup;

import org.bukkit.configuration.ConfigurationSection;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Applies individually approved setup changes to an isolated in-memory
 * ConfigurationSection candidate. It never saves or reloads a live file.
 */
public final class ServerSetupConfigurationWriter {
    private ServerSetupConfigurationWriter() {
    }

    public static PreparationResult prepare(
            ServerSetupPlan plan,
            ServerSetupSnapshot snapshot,
            ServerSetupApprovalSet approvals,
            String authenticatedOwnerId,
            long nowEpochMillis) {
        Objects.requireNonNull(plan, "plan");
        Objects.requireNonNull(snapshot, "snapshot");
        Objects.requireNonNull(approvals, "approvals");
        Objects.requireNonNull(authenticatedOwnerId, "authenticatedOwnerId");
        if (authenticatedOwnerId.isBlank() || nowEpochMillis <= 0) {
            throw new IllegalArgumentException("Authenticated owner and positive review time are required");
        }

        ServerSetupPlanReadiness.ReadinessResult readiness = ServerSetupPlanReadiness.check(
                plan, snapshot, approvals, authenticatedOwnerId, nowEpochMillis,
                ServerSetupPlanReadiness.APPROVAL_VALIDITY_MILLIS);
        List<String> blockers = new ArrayList<>(readiness.blockers());
        List<SettingWrite> writes = new ArrayList<>();

        for (ServerSetupChange change : plan.changes()) {
            if (!ServerSetupSnapshot.supportedPaths().contains(change.settingPath())) {
                blockers.add("Unsupported setup setting path: " + change.settingPath());
                continue;
            }
            if (!change.isEffectiveChange()) {
                continue;
            }
            if (!snapshot.contains(change.settingPath())
                    || !change.currentValue().equals(snapshot.valueOf(change.settingPath()))) {
                blockers.add("Setup setting no longer matches its captured value: " + change.settingPath());
                continue;
            }
            try {
                writes.add(new SettingWrite(change.settingPath(), change.currentValue(),
                        convertValue(change.settingPath(), change.proposedValue())));
            } catch (IllegalArgumentException invalid) {
                blockers.add(invalid.getMessage());
            }
        }

        if (!blockers.isEmpty()) {
            return new PreparationResult(null, blockers);
        }
        Map<String, String> expectedResultValues = new LinkedHashMap<>(snapshot.values());
        for (SettingWrite write : writes) {
            expectedResultValues.put(write.path(), String.valueOf(write.proposedValue()));
        }
        return new PreparationResult(new PreparedWrite(
                authenticatedOwnerId.trim(), plan.previewFingerprint(),
                snapshot.snapshotFingerprint(), nowEpochMillis, writes,
                expectedResultValues), List.of());
    }

    /**
     * Applies the prepared allowlisted values to a disposable candidate only.
     * All candidate checks run before the first in-memory set operation.
     */
    public static InMemoryWriteResult applyToCandidate(
            ConfigurationSection candidate,
            PreparedWrite prepared,
            long nowEpochMillis) {
        Objects.requireNonNull(candidate, "candidate");
        Objects.requireNonNull(prepared, "prepared");
        if (nowEpochMillis < prepared.preparedAtEpochMillis()
                || nowEpochMillis - prepared.preparedAtEpochMillis()
                        > ServerSetupPlanReadiness.APPROVAL_VALIDITY_MILLIS) {
            throw new IllegalStateException("Prepared setup write has expired or is future-dated");
        }

        ServerSetupSnapshot current = ServerSetupSnapshotReader.capture(candidate);
        if (!current.snapshotFingerprint().equals(prepared.snapshotFingerprint())) {
            throw new IllegalStateException("Candidate configuration no longer matches the approved snapshot");
        }

        for (SettingWrite write : prepared.writes) {
            if (!ServerSetupSnapshot.supportedPaths().contains(write.path())) {
                throw new IllegalStateException("Prepared write contains an unsupported setting path");
            }
            if (!current.contains(write.path())
                    || !write.expectedCurrentValue().equals(current.valueOf(write.path()))) {
                throw new IllegalStateException("Candidate setting changed before in-memory write: " + write.path());
            }
        }

        for (SettingWrite write : prepared.writes) {
            candidate.set(write.path(), write.proposedValue());
        }

        return new InMemoryWriteResult(prepared.ownerId(), prepared.planFingerprint(),
                prepared.snapshotFingerprint(),
                prepared.writes.stream().map(SettingWrite::path).toList());
    }

    private static Object convertValue(String path, String value) {
        Objects.requireNonNull(value, "value");
        if (path.endsWith(".x") || path.endsWith(".y") || path.endsWith(".z")
                || path.endsWith(".yaw") || path.endsWith(".pitch")) {
            try {
                double parsed = Double.parseDouble(value.trim());
                if (!Double.isFinite(parsed)) {
                    throw new IllegalArgumentException("Setup coordinate must be finite: " + path);
                }
                return parsed;
            } catch (NumberFormatException invalid) {
                throw new IllegalArgumentException("Setup coordinate must be numeric: " + path, invalid);
            }
        }
        if (path.equals("core.spawn-village.mode")) {
            try {
                return com.platinum.core.spawn.SpawnMode.valueOf(
                        value.trim().toUpperCase(java.util.Locale.ROOT)).name();
            } catch (IllegalArgumentException invalid) {
                throw new IllegalArgumentException("Unsupported spawn mode: " + value, invalid);
            }
        }
        if (path.equals("core.spawn-village.respawn-mode")) {
            String normalized = value.trim().toUpperCase(java.util.Locale.ROOT);
            if (!normalized.equals("WORLD_DEFAULT") && !normalized.equals("SERVER_SPAWN")) {
                throw new IllegalArgumentException("Unsupported respawn mode: " + value);
            }
            return normalized;
        }
        if (path.equals("core.spawn-village.spawn-location.world")) {
            return value.trim();
        }
        throw new IllegalArgumentException("No safe value converter exists for setup setting: " + path);
    }

    private record SettingWrite(String path, String expectedCurrentValue, Object proposedValue) {
        private SettingWrite {
            path = Objects.requireNonNull(path, "path");
            expectedCurrentValue = Objects.requireNonNull(expectedCurrentValue, "expectedCurrentValue");
            proposedValue = Objects.requireNonNull(proposedValue, "proposedValue");
            if (!(proposedValue instanceof String || proposedValue instanceof Double)) {
                throw new IllegalArgumentException("Setup writer accepts only string and finite numeric values");
            }
        }
    }

    public static final class PreparedWrite {
        private final String ownerId;
        private final String planFingerprint;
        private final String snapshotFingerprint;
        private final long preparedAtEpochMillis;
        private final List<SettingWrite> writes;
        private final Map<String, String> expectedResultValues;

        private PreparedWrite(String ownerId, String planFingerprint, String snapshotFingerprint,
                              long preparedAtEpochMillis, List<SettingWrite> writes,
                              Map<String, String> expectedResultValues) {
            this.ownerId = Objects.requireNonNull(ownerId, "ownerId");
            this.planFingerprint = Objects.requireNonNull(planFingerprint, "planFingerprint");
            this.snapshotFingerprint = Objects.requireNonNull(snapshotFingerprint, "snapshotFingerprint");
            this.preparedAtEpochMillis = preparedAtEpochMillis;
            this.writes = List.copyOf(writes);
            this.expectedResultValues = Map.copyOf(expectedResultValues);
        }

        /** Exact allowlisted snapshot expected after the prepared writes. */
        public ServerSetupSnapshot expectedResultSnapshot() {
            return new ServerSetupSnapshot(expectedResultValues);
        }

        public String ownerId() { return ownerId; }
        public String planFingerprint() { return planFingerprint; }
        public String snapshotFingerprint() { return snapshotFingerprint; }
        public long preparedAtEpochMillis() { return preparedAtEpochMillis; }
        public List<String> settingPaths() { return writes.stream().map(SettingWrite::path).toList(); }
    }

    public record PreparationResult(PreparedWrite preparedWrite, List<String> blockers) {
        public PreparationResult {
            blockers = List.copyOf(Objects.requireNonNull(blockers, "blockers"));
            if ((preparedWrite == null) == blockers.isEmpty()) {
                throw new IllegalArgumentException("Preparation must contain either a write or blockers");
            }
        }

        public boolean ready() {
            return preparedWrite != null;
        }
    }

    public record InMemoryWriteResult(
            String ownerId,
            String planFingerprint,
            String snapshotFingerprint,
            List<String> changedPaths) {
        public InMemoryWriteResult {
            ownerId = Objects.requireNonNull(ownerId, "ownerId");
            planFingerprint = Objects.requireNonNull(planFingerprint, "planFingerprint");
            snapshotFingerprint = Objects.requireNonNull(snapshotFingerprint, "snapshotFingerprint");
            changedPaths = List.copyOf(Objects.requireNonNull(changedPaths, "changedPaths"));
        }
    }
}
