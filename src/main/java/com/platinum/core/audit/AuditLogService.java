package com.platinum.core.audit;

import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;
import com.platinum.core.diagnostics.DiagnosticPhase;
import com.platinum.core.diagnostics.DiagnosticService;
import com.platinum.core.diagnostics.DiagnosticSeverity;
import com.platinum.core.diagnostics.DiagnosticPhase;
import com.platinum.core.diagnostics.DiagnosticService;
import com.platinum.core.diagnostics.DiagnosticSeverity;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.ZoneOffset;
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
    private final Path directory;
    private final DiagnosticService diagnostics;
    private final DiagnosticService diagnostics;
    private final Queue<AuditRecord> pending = new ArrayDeque<>();
    private final BukkitTask flushTask;
    private boolean closed;

    public AuditLogService(JavaPlugin plugin) {
        this(plugin, null);
    }

    public AuditLogService(JavaPlugin plugin, DiagnosticService diagnostics) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        this.diagnostics = diagnostics;
        this.directory = plugin.getDataFolder().toPath().resolve("audit");
        this.flushTask = Bukkit.getScheduler().runTaskTimer(plugin, this::flushSafely, 20L, 20L);
    }

    public synchronized boolean record(AuditRecord record) {
        Objects.requireNonNull(record, "record");
        if (closed || pending.size() >= MAX_QUEUE_SIZE) {
            String message = "Audit queue unavailable/full; action record rejected: " + record.action();
            plugin.getLogger().severe(message);
            if (diagnostics != null) diagnostics.record(DiagnosticSeverity.CRITICAL, "audit",
                    DiagnosticPhase.RUNTIME, message, null);
            return false;
        }
        pending.add(record);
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
        } catch (IOException exception) {
            plugin.getLogger().log(java.util.logging.Level.SEVERE,
                    "Could not flush Platinum audit log; queued records are retained.", exception);
            if (diagnostics != null) diagnostics.record(DiagnosticSeverity.ERROR, "audit",
                    DiagnosticPhase.RUNTIME, "Audit flush failed; queued records are retained for retry.", exception);
        }
    }

    public synchronized void flush() throws IOException {
        if (pending.isEmpty()) {
            return;
        }
        Files.createDirectories(directory);

        while (!pending.isEmpty()) {
            AuditRecord record = pending.peek();
            Path file = directory.resolve("audit-" + record.timestamp()
                    .atZone(ZoneOffset.UTC).toLocalDate() + ".jsonl");
            Files.writeString(file, toJson(record) + System.lineSeparator(),
                    StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            pending.remove();
        }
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
        flushTask.cancel();
        try {
            flush();
        } catch (IOException exception) {
            plugin.getLogger().log(java.util.logging.Level.SEVERE,
                    "Final audit flush failed; " + pending.size() + " record(s) remain queued.", exception);
            if (diagnostics != null) diagnostics.record(DiagnosticSeverity.CRITICAL, "audit",
                    DiagnosticPhase.MODULE_SHUTDOWN,
                    "Final audit flush failed; queued records could not be persisted.", exception);
        }
    }
}
