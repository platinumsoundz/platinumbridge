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
import java.util.List;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.Collections;
import java.util.Objects;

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

    public ConfigurationEngine(JavaPlugin plugin) {
        this(plugin, null);
    }

    public ConfigurationEngine(JavaPlugin plugin, DiagnosticService diagnostics) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        this.diagnostics = diagnostics;
    }

    public void loadConfigurations() {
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
     * which paths need a restart. This is read-only and never changes live config.
     */
    public ChangeImpact previewChangeImpact() {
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
                            == ConfigSchema.ReloadPolicy.RESTART_REQUIRED)
                    .toList();
            return new ChangeImpact(true, changed, restart,
                    changed.isEmpty() ? "Candidate matches active configuration."
                            : "Candidate contains changes; runtime reload is not yet safe for these settings.");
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
     * Refreshes only an unchanged candidate. Changed settings are refused until
     * their owning modules implement a prepare/apply/rollback reload lifecycle.
     * This prevents JavaPlugin.reloadConfig() from partially applying settings
     * while services continue using stale constructor-time snapshots.
     */
    public boolean reloadValidated() {
        ChangeImpact impact = previewChangeImpact();
        if (!impact.parseable() || !impact.changedPaths().isEmpty()) {
            if (impact.parseable()) {
                String paths = impact.restartRequiredPaths().isEmpty()
                        ? String.join(", ", impact.changedPaths())
                        : String.join(", ", impact.restartRequiredPaths());
                String message = "Runtime config reload refused; restart required for changed paths: " + paths;
                if (diagnostics != null) diagnostics.record(DiagnosticSeverity.WARNING, "configuration",
                        DiagnosticPhase.VALIDATION, message, null);
                else plugin.getLogger().warning("[Configuration] " + message);
            }
            return false;
        }
        try {
            plugin.reloadConfig();
            validateCurrent();
            return true;
        } catch (RuntimeException | LinkageError failure) {
            if (diagnostics != null) diagnostics.record(DiagnosticSeverity.ERROR, "configuration",
                    DiagnosticPhase.VALIDATION,
                    "Configuration reload failed after candidate parsing.", failure);
            else plugin.getLogger().log(java.util.logging.Level.SEVERE,
                    "Configuration reload failed after candidate parsing.", failure);
            return false;
        }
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
