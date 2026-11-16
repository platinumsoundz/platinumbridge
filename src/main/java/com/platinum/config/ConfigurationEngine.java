package com.platinum.config;

import com.platinum.core.diagnostics.DiagnosticPhase;
import com.platinum.core.diagnostics.DiagnosticService;
import com.platinum.core.diagnostics.DiagnosticSeverity;
import com.platinum.core.setup.ServerSetupConfigCapture;
import com.platinum.core.setup.ServerSetupSnapshot;
import com.platinum.core.setup.ServerSetupSnapshotReader;
import com.platinum.core.setup.ServerSetupYamlCodec;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.Collections;
import java.util.Objects;
import java.util.LinkedHashMap;
import java.util.Map;

/** Owns safe loading, validation and saving of Platinum configuration. */
public final class ConfigurationEngine {
    public record PreviewResult(boolean parseable, List<ConfigSchema.ValidationIssue> issues, String message) {
        public PreviewResult { issues = List.copyOf(issues); }
    }

    /** File-vs-active configuration comparison; no active settings are changed. */
    public record ChangeImpact(boolean parseable, List<String> changedPaths,
                               List<String> restartRequiredPaths, String message) {
        public ChangeImpact {
            changedPaths = List.copyOf(changedPaths);
            restartRequiredPaths = List.copyOf(restartRequiredPaths);
        }
    }

    private final JavaPlugin plugin;
    private final DiagnosticService diagnostics;
    private final com.platinum.core.setup.TestModeStorageScope storageScope;
    private final Map<String, ConfigReloadParticipant> reloadParticipants = new LinkedHashMap<>();

    public ConfigurationEngine(JavaPlugin plugin) {
        this(plugin, null, defaultStorageScope(plugin));
    }

    public ConfigurationEngine(JavaPlugin plugin, DiagnosticService diagnostics) {
        this(plugin, diagnostics, defaultStorageScope(plugin));
    }

    private static com.platinum.core.setup.TestModeStorageScope defaultStorageScope(JavaPlugin plugin) {
        if (plugin instanceof com.platinum.Platinum platinum) return platinum.storageScope();
        return com.platinum.core.setup.TestModeStorageScope.live();
    }

    public ConfigurationEngine(JavaPlugin plugin, DiagnosticService diagnostics,
                               com.platinum.core.setup.TestModeStorageScope storageScope) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        this.storageScope = Objects.requireNonNull(storageScope, "storageScope");
        if (diagnostics != null && !diagnostics.storageScope().equals(this.storageScope)) {
            throw new IllegalArgumentException("Configuration engine and diagnostics must share one immutable storage scope.");
        }
        // Keep even fallback validation/reload diagnostics inside this engine's
        // captured namespace; never default a TEST engine to LIVE reporting.
        this.diagnostics = diagnostics != null ? diagnostics
                : new DiagnosticService(plugin.getLogger(), plugin.getDataFolder().toPath(), this.storageScope);
    }

    public static void requireLiveMutationScope(com.platinum.core.setup.TestModeStorageScope scope) {
        Objects.requireNonNull(scope, "scope");
        if (scope.isTest()) {
            throw new IllegalStateException(
                    "Server-wide config.yml is read-only in Test Mode; configuration mutation and setup apply are unavailable.");
        }
    }

    private boolean isTestScope() {
        return storageScope.isTest();
    }

    /**
     * Registers one service-owned reload participant. Registration is startup-only
     * and duplicate/invalid identifiers are rejected rather than silently replaced.
     */
    public void registerReloadParticipant(ConfigReloadParticipant participant) {
        Objects.requireNonNull(participant, "participant");
        if (!plugin.getServer().isPrimaryThread()) {
            throw new IllegalStateException("Config reload participants must be registered on the Paper primary thread.");
        }
        String id = participant.participantId();
        if (id == null || !id.matches("[a-z0-9][a-z0-9_-]{0,47}")) {
            throw new IllegalArgumentException("Invalid config reload participant id.");
        }
        if (reloadParticipants.putIfAbsent(id, participant) != null) {
            throw new IllegalArgumentException("Duplicate config reload participant: " + id);
        }
    }

    public void loadConfigurations() {
        if (isTestScope()) {
            File config = new File(plugin.getDataFolder(), "config.yml");
            if (Files.isSymbolicLink(config.toPath())
                    || !Files.isRegularFile(config.toPath(), java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
                throw new IllegalStateException(
                        "Test Mode requires an existing regular LIVE config.yml; it will not create or repair server-wide configuration.");
            }
            validateCurrent();
            return;
        }
        plugin.saveDefaultConfig();
        validateCurrent();
    }

    public List<ConfigSchema.ValidationIssue> validateCurrent() {
        List<ConfigSchema.ValidationIssue> issues = ConfigSchema.validate(plugin.getConfig());
        for (ConfigSchema.ValidationIssue issue : issues) {
            String message = "Invalid value at '" + issue.path() + "'; expected "
                    + issue.expected() + ". Safe in-memory fallback applied: " + issue.fallback() + ".";
            if (diagnostics != null) diagnostics.record(DiagnosticSeverity.WARNING, "configuration",
                    DiagnosticPhase.VALIDATION, message, null);
            else plugin.getLogger().warning("[Configuration] " + message);
        }
        return issues;
    }

    /**
     * Compares the on-disk candidate with the active configuration and reports
     * which paths can reload live and which still require restart or a service-owned lifecycle. This is read-only.
     */
    public ChangeImpact previewChangeImpact() {
        if (isTestScope()) {
            return new ChangeImpact(false, List.of(), List.of(),
                    "Server-wide configuration inspection is unavailable in Test Mode.");
        }
        File file = new File(plugin.getDataFolder(), "config.yml");
        YamlConfiguration candidate = new YamlConfiguration();
        try {
            candidate.load(file);
            ConfigSchema.validate(candidate);
            Set<String> paths = new LinkedHashSet<>(plugin.getConfig().getKeys(true));
            paths.addAll(candidate.getKeys(true));
            List<String> changed = new ArrayList<>();
            for (String path : paths) {
                if (plugin.getConfig().isConfigurationSection(path)
                        || candidate.isConfigurationSection(path)) continue;
                if (!Objects.deepEquals(plugin.getConfig().get(path), candidate.get(path))) {
                    changed.add(path);
                }
            }
            Collections.sort(changed);
            List<String> restart = changed.stream()
                    .filter(path -> ConfigSchema.reloadPolicy(path)
                            != ConfigSchema.ReloadPolicy.LIVE)
                    .toList();
            return new ChangeImpact(true, changed, restart,
                    changed.isEmpty() ? "Candidate matches active configuration."
                            : restart.isEmpty() ? "Candidate contains only explicitly live-reloadable changes."
                            : "Candidate contains changes that still require restart or an owner-service lifecycle.");
        } catch (IOException | org.bukkit.configuration.InvalidConfigurationException failure) {
            if (diagnostics != null) diagnostics.record(DiagnosticSeverity.ERROR, "configuration",
                    DiagnosticPhase.VALIDATION,
                    "Configuration change-impact preview rejected; active settings were not changed.", failure);
            else plugin.getLogger().log(java.util.logging.Level.SEVERE,
                    "Configuration change-impact preview rejected; active settings were not changed.", failure);
            return new ChangeImpact(false, List.of(), List.of(),
                    "Candidate YAML could not be parsed.");
        }
    }

    /**
     * Parses the candidate file before touching the active config. Malformed
     * YAML leaves the active configuration unchanged. Invalid known values
     * receive safe in-memory fallbacks; the file is not silently rewritten.
     */
    public PreviewResult previewReload() {
        if (isTestScope()) {
            return new PreviewResult(false, List.of(),
                    "Server-wide configuration inspection is unavailable in Test Mode.");
        }
        File file = new File(plugin.getDataFolder(), "config.yml");
        YamlConfiguration candidate = new YamlConfiguration();
        try {
            candidate.load(file);
            List<ConfigSchema.ValidationIssue> issues = ConfigSchema.validate(candidate);
            return new PreviewResult(true, issues,
                    issues.isEmpty() ? "Candidate YAML is valid." :
                            "Candidate YAML parsed; known invalid values would use safe in-memory fallbacks.");
        } catch (IOException | org.bukkit.configuration.InvalidConfigurationException failure) {
            if (diagnostics != null) diagnostics.record(DiagnosticSeverity.ERROR, "configuration",
                    DiagnosticPhase.VALIDATION,
                    "Configuration preview rejected; the active configuration was not changed.", failure);
            else plugin.getLogger().log(java.util.logging.Level.SEVERE,
                    "Configuration preview rejected; the active configuration was not changed.", failure);
            return new PreviewResult(false, List.of(), "Candidate YAML could not be parsed.");
        }
    }

    /**
     * Applies only explicitly LIVE settings. SERVICE_RELOAD and RESTART_REQUIRED
     * remain blocked until their owning service has a separately implemented
     * prepare/apply/rollback lifecycle. The exact candidate bytes are parsed and
     * applied on the primary thread; a failed validation restores the prior
     * in-memory configuration.
     */
    public boolean reloadValidated() {
        if (isTestScope()) {
            logReloadRefusal("Server-wide configuration reload is unavailable in Test Mode.");
            return false;
        }
        if (!plugin.getServer().isPrimaryThread()) {
            logReloadRefusal("Runtime config reload refused outside the Paper primary thread.");
            return false;
        }
        File file = new File(plugin.getDataFolder(), "config.yml");
        final byte[] candidateBytes;
        final YamlConfiguration candidate = new YamlConfiguration();
        try {
            candidateBytes = Files.readAllBytes(file.toPath());
            candidate.loadFromString(new String(candidateBytes, StandardCharsets.UTF_8));
        } catch (IOException | InvalidConfigurationException | RuntimeException failure) {
            logReloadFailure("Runtime config reload refused because candidate YAML could not be read or parsed.", failure);
            return false;
        }

        List<ConfigSchema.ValidationIssue> candidateIssues = ConfigSchema.validate(candidate);
        if (!candidateIssues.isEmpty()) {
            logReloadRefusal("Runtime config reload refused because candidate values require safe fallbacks: "
                    + candidateIssues.stream().map(ConfigSchema.ValidationIssue::path).toList());
            return false;
        }

        List<String> changed = changedPaths(plugin.getConfig(), candidate);
        if (changed.isEmpty()) return true;

        List<String> restartRequired = changed.stream()
                .filter(path -> ConfigSchema.reloadPolicy(path) == ConfigSchema.ReloadPolicy.RESTART_REQUIRED)
                .toList();
        if (!restartRequired.isEmpty()) {
            logReloadRefusal("Runtime config reload refused; these paths require a restart: "
                    + String.join(", ", restartRequired));
            return false;
        }

        Map<ConfigReloadParticipant, Set<String>> participantPaths = new LinkedHashMap<>();
        for (String path : changed) {
            if (ConfigSchema.reloadPolicy(path) != ConfigSchema.ReloadPolicy.SERVICE_RELOAD) continue;
            List<ConfigReloadParticipant> owners = new ArrayList<>();
            try {
                for (ConfigReloadParticipant participant : reloadParticipants.values()) {
                    if (participant.owns(path)) owners.add(participant);
                }
            } catch (RuntimeException | LinkageError ownershipFailure) {
                logReloadFailure("Runtime config reload refused because a service ownership check failed for '"
                        + path + "'.", ownershipFailure);
                return false;
            }
            if (owners.size() != 1) {
                logReloadRefusal("Runtime config reload refused; service-owned path '" + path
                        + "' has " + owners.size() + " registered owners (exactly one is required).");
                return false;
            }
            participantPaths.computeIfAbsent(owners.get(0), ignored -> new LinkedHashSet<>()).add(path);
        }

        List<ConfigReloadParticipant.PreparedChange> prepared = new ArrayList<>();
        try {
            for (Map.Entry<ConfigReloadParticipant, Set<String>> entry : participantPaths.entrySet()) {
                ConfigReloadParticipant.PreparedChange change = entry.getKey().prepare(
                        plugin.getConfig(), candidate, Set.copyOf(entry.getValue()));
                if (change == null) {
                    throw new IllegalStateException("Config reload participant '" + entry.getKey().participantId()
                            + "' returned no prepared change.");
                }
                prepared.add(change);
            }
        } catch (Exception | LinkageError prepareFailure) {
            logReloadFailure("Runtime config reload refused because a service could not prepare its change.", prepareFailure);
            return false;
        }

        byte[] previousBytes = plugin.getConfig().saveToString().getBytes(StandardCharsets.UTF_8);
        List<ConfigReloadParticipant.PreparedChange> rollbackRequired = new ArrayList<>();
        try {
            loadExactConfigBytes(candidateBytes);
            List<ConfigSchema.ValidationIssue> appliedIssues = validateCurrent();
            if (!appliedIssues.isEmpty()) {
                throw new IllegalStateException("Applied candidate configuration did not pass validation.");
            }
            for (ConfigReloadParticipant.PreparedChange change : prepared) {
                // Include the current participant before apply so partial application is also rolled back.
                rollbackRequired.add(change);
                change.apply();
            }
            for (ConfigReloadParticipant.PreparedChange change : prepared) {
                if (!change.verify()) {
                    throw new IllegalStateException("A service-owned configuration change failed runtime verification.");
                }
            }
            if (diagnostics != null) diagnostics.record(DiagnosticSeverity.INFO, "configuration",
                    DiagnosticPhase.RUNTIME,
                    "Applied validated configuration paths: " + String.join(", ", changed), null);
            else plugin.getLogger().info("[Configuration] Applied validated configuration paths: " + String.join(", ", changed));
            return true;
        } catch (Exception | LinkageError failure) {
            boolean rollbackFailed = false;
            for (int i = rollbackRequired.size() - 1; i >= 0; i--) {
                try {
                    rollbackRequired.get(i).rollback();
                } catch (Exception | LinkageError rollbackFailure) {
                    rollbackFailed = true;
                    failure.addSuppressed(rollbackFailure);
                }
            }
            try {
                loadExactConfigBytes(previousBytes);
            } catch (InvalidConfigurationException | RuntimeException | LinkageError configRollbackFailure) {
                rollbackFailed = true;
                failure.addSuppressed(configRollbackFailure);
            }
            logReloadFailure(rollbackFailed
                    ? "Runtime config reload failed and at least one rollback could not be confirmed; manual restart/recovery is required."
                    : "Runtime config reload failed; service state and previous in-memory configuration were rolled back.", failure);
            return false;
        }
    }

    private void logReloadRefusal(String message) {
        if (diagnostics != null) diagnostics.record(DiagnosticSeverity.WARNING, "configuration",
                DiagnosticPhase.VALIDATION, message, null);
        else plugin.getLogger().warning("[Configuration] " + message);
    }

    private void logReloadFailure(String message, Throwable failure) {
        if (diagnostics != null) diagnostics.record(DiagnosticSeverity.ERROR, "configuration",
                DiagnosticPhase.RUNTIME, message, failure);
        else plugin.getLogger().log(java.util.logging.Level.SEVERE, "[Configuration] " + message, failure);
    }

    /**
     * Narrow reload lifecycle for the exact setup allowlist. These settings are
     * consumed dynamically by SpawnVillageService through plugin.getConfig();
     * they are not copied into constructor-time service snapshots. Every other
     * changed config path is refused. The caller must run this on the Paper
     * primary thread and must verify/rollback the transaction if false is returned.
     */
    public boolean reloadSetupSettings(ServerSetupSnapshot expectedRuntimeSnapshot) {
        Objects.requireNonNull(expectedRuntimeSnapshot, "expectedRuntimeSnapshot");
        if (isTestScope()) {
            logReloadRefusal("Protected setup configuration reload is unavailable in Test Mode.");
            return false;
        }
        if (!plugin.getServer().isPrimaryThread()) {
            if (diagnostics != null) diagnostics.record(DiagnosticSeverity.ERROR, "configuration",
                    DiagnosticPhase.VALIDATION,
                    "Protected setup reload refused outside the Paper primary thread.", null);
            return false;
        }

        File file = new File(plugin.getDataFolder(), "config.yml");
        final ServerSetupConfigCapture.Capture<ServerSetupSnapshot> persistedCapture;
        try {
            persistedCapture = ServerSetupConfigCapture.capture(file.toPath(),
                    ServerSetupYamlCodec::parseSnapshot,
                    ServerSetupSnapshot::snapshotFingerprint);
        } catch (IOException | RuntimeException failure) {
            if (diagnostics != null) diagnostics.record(DiagnosticSeverity.ERROR, "configuration",
                    DiagnosticPhase.VALIDATION,
                    "Protected setup reload refused because persisted YAML could not be parsed.", failure);
            return false;
        }
        final YamlConfiguration exactCandidate;
        try {
            exactCandidate = ServerSetupYamlCodec.parseConfiguration(persistedCapture.sourceBytes());
        } catch (IOException | RuntimeException failure) {
            if (diagnostics != null) diagnostics.record(DiagnosticSeverity.ERROR, "configuration",
                    DiagnosticPhase.VALIDATION,
                    "Protected setup reload refused because the captured YAML candidate could not be parsed.", failure);
            return false;
        }
        for (String changedPath : changedPaths(plugin.getConfig(), exactCandidate)) {
            if (!ServerSetupSnapshot.supportedPaths().contains(changedPath)) {
                if (diagnostics != null) diagnostics.record(DiagnosticSeverity.WARNING, "configuration",
                        DiagnosticPhase.VALIDATION,
                        "Protected setup reload refused an out-of-scope changed path: " + changedPath, null);
                return false;
            }
        }

        if (!persistedCapture.snapshot().snapshotFingerprint().equals(expectedRuntimeSnapshot.snapshotFingerprint())) {
            if (diagnostics != null) diagnostics.record(DiagnosticSeverity.ERROR, "configuration",
                    DiagnosticPhase.VALIDATION,
                    "Protected setup reload refused because persisted setup values do not match the transaction target.", null);
            return false;
        }

        try {
            loadExactConfigBytes(persistedCapture.sourceBytes());
            List<ConfigSchema.ValidationIssue> issues = validateCurrent();
            if (!issues.isEmpty()) return false;
            ServerSetupSnapshot active = ServerSetupSnapshotReader.capture(plugin.getConfig());
            return active.snapshotFingerprint().equals(expectedRuntimeSnapshot.snapshotFingerprint());
        } catch (InvalidConfigurationException | RuntimeException | LinkageError failure) {
            if (diagnostics != null) diagnostics.record(DiagnosticSeverity.ERROR, "configuration",
                    DiagnosticPhase.VALIDATION,
                    "Protected setup reload failed; transaction recovery is required.", failure);
            else plugin.getLogger().log(java.util.logging.Level.SEVERE,
                    "[Configuration] Protected setup reload failed; transaction recovery is required.", failure);
            return false;
        }
    }

    private List<String> changedPaths(org.bukkit.configuration.ConfigurationSection active,
                                      org.bukkit.configuration.ConfigurationSection candidate) {
        Set<String> paths = new LinkedHashSet<>(active.getKeys(true));
        paths.addAll(candidate.getKeys(true));
        List<String> changed = new ArrayList<>();
        for (String path : paths) {
            if (active.isConfigurationSection(path) || candidate.isConfigurationSection(path)) continue;
            if (!Objects.deepEquals(active.get(path), candidate.get(path))) changed.add(path);
        }
        Collections.sort(changed);
        return changed;
    }

    /**
     * Loads the exact byte sequence that was captured and verified above.
     * Avoids reopening config.yml between verification and runtime activation.
     */
    private void loadExactConfigBytes(byte[] exactBytes) throws InvalidConfigurationException {
        FileConfiguration active = plugin.getConfig();
        for (String key : new ArrayList<>(active.getKeys(false))) {
            active.set(key, null);
        }
        active.loadFromString(new String(exactBytes, StandardCharsets.UTF_8));
    }

    public void saveConfigurations() {
        requireLiveMutationScope(storageScope);
        try {
            AtomicConfigStore.save(new File(plugin.getDataFolder(), "config.yml"), plugin.getConfig());
        } catch (IOException failure) {
            if (diagnostics != null) diagnostics.record(DiagnosticSeverity.ERROR, "configuration",
                    DiagnosticPhase.VALIDATION,
                    "Atomic configuration save failed; the active config file was not replaced.", failure);
            else plugin.getLogger().log(java.util.logging.Level.SEVERE,
                    "Atomic configuration save failed; the active config file was not replaced.", failure);
            throw new IllegalStateException("Could not safely persist Platinum configuration.", failure);
        }
    }
}
