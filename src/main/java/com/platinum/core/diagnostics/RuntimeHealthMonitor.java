package com.platinum.core.diagnostics;

import com.platinum.core.module.ModuleRegistry;
import com.platinum.config.ConfigurationEngine;
import com.platinum.core.module.ModuleState;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/** Periodic, low-frequency checks for module degradation and data-folder access. */
public final class RuntimeHealthMonitor implements AutoCloseable {
    private static final long CHECK_INTERVAL_TICKS = 1_200L;

    private final JavaPlugin plugin;
    private final DiagnosticService diagnostics;
    private final ModuleRegistry modules;
    private final ConfigurationEngine configuration;
    private final Map<String, ModuleState> previousStates = new HashMap<>();
    private BukkitTask task;
    private boolean closed;
    private boolean storageWarningActive;
    private int reportChecks;

    public RuntimeHealthMonitor(JavaPlugin plugin, DiagnosticService diagnostics, ModuleRegistry modules) {
        this(plugin, diagnostics, modules, null);
    }

    public RuntimeHealthMonitor(JavaPlugin plugin, DiagnosticService diagnostics, ModuleRegistry modules,
                                ConfigurationEngine configuration) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        this.diagnostics = Objects.requireNonNull(diagnostics, "diagnostics");
        this.modules = Objects.requireNonNull(modules, "modules");
        this.configuration = configuration;
        if (diagnostics.storageScope().isTest()) {
            throw new IllegalStateException("Runtime health monitoring reads LIVE configuration and root storage; it is disabled until those observations are scoped.");
        }
        modules.states().forEach(previousStates::put);
    }

    public synchronized void start() {
        if (closed) throw new IllegalStateException("Health monitor is closed.");
        if (task != null) return;
        checkSafely();
        task = plugin.getServer().getScheduler().runTaskTimer(plugin, this::checkSafely,
                CHECK_INTERVAL_TICKS, CHECK_INTERVAL_TICKS);
    }

    private void checkSafely() {
        checkConfigurationSafely();
        checkModulesSafely();
        checkStorageSafely();
        // Refresh the on-disk report every five minutes so runtime failures are
        // visible before shutdown without writing to disk on every health tick.
        if (++reportChecks >= 5) {
            reportChecks = 0;
            try {
                diagnostics.writeReport();
            } catch (java.io.IOException | RuntimeException failure) {
                diagnostics.record(DiagnosticSeverity.ERROR, "diagnostics-report", DiagnosticPhase.RUNTIME,
                        "Could not refresh the periodic diagnostic report.", failure);
            }
        }
    }

    private void checkConfigurationSafely() {
        if (configuration == null) return;
        try {
            configuration.validateCurrent();
        } catch (RuntimeException | LinkageError failure) {
            diagnostics.record(DiagnosticSeverity.ERROR, "configuration-health", DiagnosticPhase.RUNTIME,
                    "Configuration health validation failed; module and storage checks will continue.", failure);
        }
    }

    private void checkModulesSafely() {
        try {
            for (var snapshot : modules.snapshots()) {
                ModuleState previous = previousStates.put(snapshot.id(), snapshot.state());
                if (previous == ModuleState.ENABLED && snapshot.state() != ModuleState.ENABLED) {
                    diagnostics.record(DiagnosticSeverity.ERROR, snapshot.id(), DiagnosticPhase.RUNTIME,
                            "Module health changed from ENABLED to " + snapshot.state() + ".", null);
                }
            }
        } catch (RuntimeException | LinkageError failure) {
            diagnostics.record(DiagnosticSeverity.ERROR, "module-health", DiagnosticPhase.RUNTIME,
                    "Module health inspection failed; storage checks will continue.", failure);
        }
    }

    private void checkStorageSafely() {
        try {
            Path dataFolder = plugin.getDataFolder().toPath();
            boolean writable = Files.isDirectory(dataFolder) && Files.isWritable(dataFolder);
            if (!writable && !storageWarningActive) {
                diagnostics.record(DiagnosticSeverity.CRITICAL, "storage", DiagnosticPhase.RUNTIME,
                        "Plugin data folder is missing or not writable; persistence may be unavailable.", null);
                storageWarningActive = true;
            } else if (writable && storageWarningActive) {
                diagnostics.record(DiagnosticSeverity.INFO, "storage", DiagnosticPhase.RECOVERY,
                        "Plugin data folder access has recovered.", null);
                storageWarningActive = false;
            }
        } catch (RuntimeException | LinkageError failure) {
            diagnostics.record(DiagnosticSeverity.ERROR, "storage", DiagnosticPhase.RUNTIME,
                    "Storage health inspection failed.", failure);
        }
    }

    @Override
    public synchronized void close() {
        if (closed) return;
        closed = true;
        if (task != null) {
            task.cancel();
            task = null;
        }
    }
}
