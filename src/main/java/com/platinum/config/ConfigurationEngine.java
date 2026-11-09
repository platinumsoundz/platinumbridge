package com.platinum.config;

import com.platinum.core.diagnostics.DiagnosticPhase;
import com.platinum.core.diagnostics.DiagnosticService;
import com.platinum.core.diagnostics.DiagnosticSeverity;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Objects;

/** Owns safe loading, validation and saving of Platinum configuration. */
public final class ConfigurationEngine {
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
            if (diagnostics != null) {
                diagnostics.record(DiagnosticSeverity.WARNING, "configuration",
                        DiagnosticPhase.VALIDATION, message, null);
            } else {
                plugin.getLogger().warning("[Configuration] " + message);
            }
        }
        return issues;
    }

    /**
     * Parses the candidate file before touching the active config. Malformed
     * YAML leaves the active configuration unchanged. Invalid known values
     * are replaced with safe in-memory defaults and are not written back.
     */
    public boolean reloadValidated() {
        File file = new File(plugin.getDataFolder(), "config.yml");
        YamlConfiguration candidate = new YamlConfiguration();
        try {
            candidate.load(file);
        } catch (IOException | org.bukkit.configuration.InvalidConfigurationException failure) {
            if (diagnostics != null) {
                diagnostics.record(DiagnosticSeverity.ERROR, "configuration",
                        DiagnosticPhase.VALIDATION,
                        "Configuration reload rejected; the active configuration was left unchanged.", failure);
            } else {
                plugin.getLogger().log(java.util.logging.Level.SEVERE,
                        "Configuration reload rejected; active configuration was left unchanged.", failure);
            }
            return false;
        }

        ConfigSchema.validate(candidate);
        plugin.reloadConfig();
        validateCurrent();
        return true;
    }

    public void saveConfigurations() {
        plugin.saveConfig();
    }
}
