package com.platinum.core.audit;

import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;
import com.platinum.core.diagnostics.DiagnosticPhase;
import com.platinum.core.diagnostics.DiagnosticService;
import com.platinum.core.diagnostics.DiagnosticSeverity;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import java.util.ArrayDeque;
import java.util.Objects;
import java.util.Queue;
import java.util.UUID;

/**
 * Queued JSON Lines audit writer.
 *
 * Calls are safe from any thread. File writes are batched on the server
 * thread and flushed during orderly shutdown.
 */
public final class AuditLogService implements AutoCloseable {

    private static final int MAX_QUEUE_SIZE = 10_000;

    private final JavaPlugin plugin;
    private final AuditLogStorage storage;
    private final DiagnosticService diagnostics;
    private final boolean testScope;
    private final Queue<AuditRecord> pending = new ArrayDeque<>();
    private final BukkitTask flushTask;
    private boolean closed;
    private boolean queueFailureActive;
    private boolean flushFailureActive;
    private String queueFailureDiagnosticId;
    private String flushFailureDiagnosticId;

    public AuditLogService(JavaPlugin plugin) {
        this(plugin, null, defaultStorageScope(plugin));
    }

    public AuditLogService(JavaPlugin plugin, DiagnosticService diagnostics) {
        this(plugin, diagnostics, defaultStorageScope(plugin));
    }

    private static com.platinum.core.setup.TestModeStorageScope defaultStorageScope(JavaPlugin plugin) {
        if (plugin instanceof com.platinum.Platinum platinum) return platinum.storageScope();
        return com.platinum.core.setup.TestModeStorageScope.live();
    }

    public AuditLogService(JavaPlugin plugin, DiagnosticService diagnostics,
                           com.platinum.core.setup.TestModeStorageScope storageScope) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        com.platinum.core.setup.TestModeStorageScope selectedScope =
                Objects.requireNonNull(storageScope, "storageScope");
        if (diagnostics != null && !diagnostics.storageScope().equals(selectedScope)) {
            throw new IllegalArgumentException(
                    "Audit service and diagnostic collector must share the same immutable storage scope.");
        }
        this.diagnostics = diagnostics;
        this.testScope = selectedScope.isTest();
        java.nio.file.Path auditDirectory = com.platinum.core.setup.TestModeStoragePaths.resolve(
                plugin.getDataFolder().toPath(), storageScope, "audit");
        this.storage = new AuditLogStorage(auditDirectory);
        try {
            storage.recover();
        } catch (IOException recoveryFailure) {
            throw new IllegalStateException("Audit storage could not be safely recovered; audit module remains disabled.",
                    recoveryFailure);
        }
        this.flushTask = Bukkit.getScheduler().runTaskTimer(plugin, this::flushSafely, 20L, 20L);
    }

    public synchronized boolean record(AuditRecord record) {
        Objects.requireNonNull(record, "record");
        if (closed || pending.size() >= MAX_QUEUE_SIZE
                || toJson(record).getBytes(StandardCharsets.UTF_8).length > AuditLogStorage.MAX_RECORD_BYTES) {
            String message = "Audit queue unavailable/full or record exceeds its safety limit; a privileged action record was rejected.";
            if (diagnostics != null) {
                queueFailureDiagnosticId = diagnostics.record(DiagnosticSeverity.CRITICAL, "audit",
                        DiagnosticPhase.RUNTIME, message, null).id();
            } else if (!testScope && !queueFailureActive) {
                plugin.getLogger().severe(message);
            }
            queueFailureActive = true;
            return false;
        }
        pending.add(record);
        markQueueRecoveredIfReady();
        return true;
    }

    public boolean record(String actor, UUID actorId, String action,
                          String target, String outcome, String details) {
        return record(new AuditRecord(null, actor, actorId, action, target, outcome, details));
    }

    public synchronized int queuedRecords() {
        return pending.size();
    }

    private void flushSafely() {
        try {
            flush();
        } catch (IOException | RuntimeException | LinkageError exception) {
            if (diagnostics != null) {
                flushFailureDiagnosticId = diagnostics.record(DiagnosticSeverity.ERROR, "audit",
                        DiagnosticPhase.RUNTIME,
                        "Audit flush failed; records not yet persisted remain queued for retry.", exception).id();
            } else if (!testScope && !flushFailureActive) {
                plugin.getLogger().log(java.util.logging.Level.SEVERE,
                        "Could not flush Platinum audit log; queued records are retained where not already persisted.", exception);
            }
            flushFailureActive = true;
        }
    }

    public synchronized void flush() throws IOException {
        if (pending.isEmpty()) {
            return;
        }
        while (!pending.isEmpty()) {
            AuditRecord record = pending.peek();
            storage.append(record.timestamp(), toJson(record));
            // Remove only after the complete line has been forced to durable storage.
            pending.remove();
        }
        markQueueRecoveredIfReady();
        if (flushFailureActive) {
            if (diagnostics != null && flushFailureDiagnosticId != null) {
                diagnostics.markRecovered(flushFailureDiagnosticId, "Audit log writes resumed and the pending queue flushed.");
            } else if (!testScope) {
                plugin.getLogger().info("Platinum audit log persistence has recovered.");
            }
            flushFailureDiagnosticId = null;
            flushFailureActive = false;
        }
    }

    private void markQueueRecoveredIfReady() {
        if (!queueFailureActive || pending.size() >= MAX_QUEUE_SIZE / 2) return;
        if (diagnostics != null && queueFailureDiagnosticId != null) {
            diagnostics.markRecovered(queueFailureDiagnosticId, "Audit queue returned below its recovery threshold.");
        }
        queueFailureDiagnosticId = null;
        queueFailureActive = false;
    }

    private static String toJson(AuditRecord record) {
        return "{"
                + "\"timestamp\":\"" + escape(record.timestamp().toString()) + "\","
                + "\"actor\":\"" + escape(record.actor()) + "\","
                + "\"actorId\":" + (record.actorId() == null ? "null"
                    : "\"" + record.actorId() + "\"") + ","
                + "\"action\":\"" + escape(record.action()) + "\","
                + "\"target\":\"" + escape(record.target()) + "\","
                + "\"outcome\":\"" + escape(record.outcome()) + "\","
                + "\"details\":\"" + escape(record.details()) + "\""
                + "}";
    }

    private static String escape(String value) {
        StringBuilder escaped = new StringBuilder(value.length() + 16);
        for (int index = 0; index < value.length(); index++) {
            char character = value.charAt(index);
            switch (character) {
                case '\\' -> escaped.append("\\\\");
                case '\"' -> escaped.append("\\\"");
                case '\b' -> escaped.append("\\b");
                case '\f' -> escaped.append("\\f");
                case '\n' -> escaped.append("\\n");
                case '\r' -> escaped.append("\\r");
                case '\t' -> escaped.append("\\t");
                default -> {
                    if (character < 0x20) {
                        escaped.append(String.format("\\u%04x", (int) character));
                    } else {
                        escaped.append(character);
                    }
                }
            }
        }
        return escaped.toString();
    }

    @Override
    public synchronized void close() {
        if (!Bukkit.isPrimaryThread()) {
            throw new IllegalStateException("Audit log must close on the server thread.");
        }
        if (closed) {
            return;
        }
        closed = true;
        try {
            flushTask.cancel();
        } catch (RuntimeException | LinkageError cancellationFailure) {
            if (diagnostics != null) diagnostics.record(DiagnosticSeverity.WARNING, "audit",
                    DiagnosticPhase.MODULE_SHUTDOWN, "Audit flush task cancellation failed.", cancellationFailure);
            else if (!testScope) plugin.getLogger().log(java.util.logging.Level.WARNING,
                    "Audit flush task cancellation failed.", cancellationFailure);
        }
        try {
            flush();
        } catch (IOException | RuntimeException | LinkageError exception) {
            if (diagnostics != null) diagnostics.record(DiagnosticSeverity.CRITICAL, "audit",
                    DiagnosticPhase.MODULE_SHUTDOWN,
                    "Final audit flush failed; " + pending.size() + " record(s) remain queued.", exception);
            else if (!testScope && !flushFailureActive) plugin.getLogger().log(java.util.logging.Level.SEVERE,
                    "Final audit flush failed; " + pending.size() + " record(s) remain queued.", exception);
            flushFailureActive = true;
        }
    }
}
