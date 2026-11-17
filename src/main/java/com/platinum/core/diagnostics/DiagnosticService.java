package com.platinum.core.diagnostics;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Pattern;

/**
 * Bounded, thread-safe diagnostic collector for startup and runtime failures.
 *
 * Repeated identical failures are grouped into one entry so they do not flood
 * the console or the report. Full exception traces are sent to the normal
 * server logger once per distinct condition; report text contains sanitised
 * summaries only.
 */
public final class DiagnosticService {

    public static final int MAX_ENTRIES = 500;

    private static final Pattern SECRET_ASSIGNMENT = Pattern.compile(
            "(?i)(password|passwd|token|secret|api[_-]?key|authorization)"
                    + "(\\s*[:=]\\s*)([^\\s,;]+)");
    private static final Pattern CONTROL_CHARACTERS = Pattern.compile("[\\p{Cntrl}&&[^\\t]]");

    private final Logger logger;
    private final Path reportFile;
    private final Path storageRoot;
    private final com.platinum.core.setup.TestModeStorageScope storageScope;
    private final Clock clock;
    private final Map<String, MutableEntry> entries = new LinkedHashMap<>();
    private long sequence;
    private long droppedEntries;

    public DiagnosticService(Logger logger, Path pluginDataFolder) {
        this(logger, pluginDataFolder, com.platinum.core.setup.TestModeStorageScope.live());
    }

    public DiagnosticService(Logger logger, Path pluginDataFolder,
                             com.platinum.core.setup.TestModeStorageScope storageScope) {
        this(logger, pluginDataFolder, Clock.systemUTC(), storageScope);
    }

    DiagnosticService(Logger logger, Path pluginDataFolder, Clock clock) {
        this(logger, pluginDataFolder, clock,
                com.platinum.core.setup.TestModeStorageScope.live());
    }

    DiagnosticService(Logger logger, Path pluginDataFolder, Clock clock,
                      com.platinum.core.setup.TestModeStorageScope storageScope) {
        this.logger = Objects.requireNonNull(logger, "logger");
        Path dataRoot = Objects.requireNonNull(pluginDataFolder, "pluginDataFolder")
                .toAbsolutePath().normalize();
        this.storageScope = Objects.requireNonNull(storageScope, "storageScope");
        this.storageRoot = storageScope.isTest()
                ? dataRoot.resolve(storageScope.namespaceSegment()).normalize() : dataRoot;
        this.reportFile = com.platinum.core.setup.TestModeStoragePaths.resolve(
                dataRoot, storageScope, "diagnostics/latest-report.txt");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    /** Immutable storage scope used for this collector's persisted report. */
    public com.platinum.core.setup.TestModeStorageScope storageScope() {
        return storageScope;
    }

    public synchronized DiagnosticEntry record(DiagnosticSeverity severity,
                                                String system,
                                                DiagnosticPhase phase,
                                                String message,
                                                Throwable failure) {
        Objects.requireNonNull(severity, "severity");
        Objects.requireNonNull(phase, "phase");
        String safeSystem = normaliseSystem(system);
        String safeMessage = sanitise(message == null || message.isBlank()
                ? "No additional details supplied." : message);
        String exceptionType = failure == null ? "" : failure.getClass().getName();
        String fingerprint = severity + "|" + safeSystem + "|" + phase + "|"
                + exceptionType + "|" + safeMessage;
        Instant now = clock.instant();

        MutableEntry existing = entries.get(fingerprint);
        if (existing != null) {
            existing.lastSeen = now;
            existing.occurrences++;
            if (!storageScope.isTest()
                    && (existing.occurrences == 2 || existing.occurrences % 25 == 0)) {
                logger.log(levelFor(severity), "[" + existing.id + "] Repeated "
                        + existing.occurrences + " times: " + safeSystem + ": " + safeMessage);
            }
            return existing.snapshot();
        }

        String id = "PB-" + safeSystem.toUpperCase(Locale.ROOT) + "-"
                + String.format(Locale.ROOT, "%04d", ++sequence);
        MutableEntry created = new MutableEntry(id, now, severity, safeSystem, phase,
                safeMessage, exceptionType);
        entries.put(fingerprint, created);
        while (entries.size() > MAX_ENTRIES) {
            String oldest = entries.keySet().iterator().next();
            entries.remove(oldest);
            droppedEntries++;
        }

        String logMessage = "[" + id + "] " + phase + " / " + safeSystem + ": " + safeMessage;
        // Test-session diagnostic details belong only in the session-scoped
        // report; do not copy player/session context into shared server logs.
        if (!storageScope.isTest()) {
            if (failure == null) {
                logger.log(levelFor(severity), logMessage);
            } else {
                logger.log(levelFor(severity), logMessage, failure);
            }
        }
        return created.snapshot();
    }

    public synchronized boolean markRecovered(String diagnosticId, String resolution) {
        if (diagnosticId == null || diagnosticId.isBlank()) {
            return false;
        }
        for (MutableEntry entry : entries.values()) {
            if (entry.id.equals(diagnosticId)) {
                entry.recovered = true;
                entry.recoveryMessage = sanitise(resolution == null ? "Recovered." : resolution);
                entry.lastSeen = clock.instant();
                if (!storageScope.isTest()) {
                    logger.info("[" + entry.id + "] Recovery recorded: " + entry.recoveryMessage);
                }
                return true;
            }
        }
        return false;
    }

    public synchronized List<DiagnosticEntry> entries() {
        return entries.values().stream().map(MutableEntry::snapshot).toList();
    }

    public synchronized long droppedEntries() {
        return droppedEntries;
    }

    public synchronized long count(DiagnosticSeverity severity) {
        return entries.values().stream()
                .filter(entry -> entry.severity == severity)
                .count();
    }

    /** Finds one diagnostic by its stable ID. */
    public synchronized DiagnosticEntry find(String diagnosticId) {
        if (diagnosticId == null || diagnosticId.isBlank()) return null;
        return entries.values().stream()
                .filter(entry -> entry.id.equalsIgnoreCase(diagnosticId.trim()))
                .map(MutableEntry::snapshot)
                .findFirst().orElse(null);
    }

    /**
     * Searches newest-first. Offset is zero-based and limit is capped to keep
     * menu/command callers from allocating an unbounded result page.
     */
    public synchronized List<DiagnosticEntry> search(String query, DiagnosticSeverity severity,
                                                       int offset, int limit) {
        if (offset < 0 || limit < 1) throw new IllegalArgumentException("Invalid diagnostic page bounds.");
        String needle = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        List<DiagnosticEntry> matches = entries.values().stream()
                .filter(entry -> severity == null || entry.severity == severity)
                .filter(entry -> needle.isEmpty()
                        || entry.id.toLowerCase(Locale.ROOT).contains(needle)
                        || entry.system.toLowerCase(Locale.ROOT).contains(needle)
                        || entry.phase.name().toLowerCase(Locale.ROOT).contains(needle)
                        || entry.severity.name().toLowerCase(Locale.ROOT).contains(needle)
                        || entry.message.toLowerCase(Locale.ROOT).contains(needle)
                        || entry.exceptionType.toLowerCase(Locale.ROOT).contains(needle)
                        || entry.recoveryMessage.toLowerCase(Locale.ROOT).contains(needle))
                .map(MutableEntry::snapshot)
                .sorted(java.util.Comparator.comparing(DiagnosticEntry::lastSeen).reversed())
                .toList();
        if (offset >= matches.size()) return List.of();
        return matches.subList(offset, Math.min(matches.size(), offset + Math.min(limit, 100)));
    }

    public synchronized int searchCount(String query, DiagnosticSeverity severity) {
        String needle = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        return (int) entries.values().stream()
                .filter(entry -> severity == null || entry.severity == severity)
                .filter(entry -> needle.isEmpty()
                        || entry.id.toLowerCase(Locale.ROOT).contains(needle)
                        || entry.system.toLowerCase(Locale.ROOT).contains(needle)
                        || entry.phase.name().toLowerCase(Locale.ROOT).contains(needle)
                        || entry.severity.name().toLowerCase(Locale.ROOT).contains(needle)
                        || entry.message.toLowerCase(Locale.ROOT).contains(needle)
                        || entry.exceptionType.toLowerCase(Locale.ROOT).contains(needle)
                        || entry.recoveryMessage.toLowerCase(Locale.ROOT).contains(needle))
                .count();
    }

    /**
     * Writes a compact, sanitised snapshot using an atomic replace where supported.
     * This is intended for startup completion and orderly shutdown, not per-tick use.
     */
    public synchronized Path writeReport() throws IOException {
        Path parent = reportFile.getParent();
        if (Files.isSymbolicLink(storageRoot)) {
            throw new IOException("Diagnostic storage scope root is a symbolic link.");
        }
        Files.createDirectories(parent);
        Path temporary = parent.resolve("latest-report.txt.tmp");
        if (Files.isSymbolicLink(storageRoot) || Files.isSymbolicLink(parent)
                || Files.isSymbolicLink(reportFile) || Files.isSymbolicLink(temporary)) {
            throw new IOException("Diagnostic report storage contains a symbolic link.");
        }
        List<DiagnosticEntry> snapshot = entries.values().stream()
                .map(MutableEntry::snapshot).toList();
        String report = renderReport(snapshot, droppedEntries, clock.instant());
        Files.writeString(temporary, report, StandardCharsets.UTF_8);
        try (var channel = java.nio.channels.FileChannel.open(
                temporary, java.nio.file.StandardOpenOption.WRITE)) {
            channel.force(true);
        }
        try {
            Files.move(temporary, reportFile, StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE);
        } catch (java.nio.file.AtomicMoveNotSupportedException unsupported) {
            Files.deleteIfExists(temporary);
            throw new IOException("Atomic diagnostic report replacement is unavailable; refusing a non-atomic save.",
                    unsupported);
        }
        return reportFile;
    }

    static String renderReport(List<DiagnosticEntry> snapshot, long dropped, Instant generatedAt) {
        List<DiagnosticEntry> actionable = snapshot.stream()
                .filter(entry -> entry.severity() != DiagnosticSeverity.INFO)
                .toList();
        long info = snapshot.size() - actionable.size();
        long warnings = actionable.stream().filter(e -> e.severity() == DiagnosticSeverity.WARNING).count();
        long errors = actionable.stream().filter(e -> e.severity() == DiagnosticSeverity.ERROR).count();
        long critical = actionable.stream().filter(e -> e.severity() == DiagnosticSeverity.CRITICAL).count();
        StringBuilder report = new StringBuilder(512);
        report.append("PlatinumBridge Diagnostic Report\n")
                .append("Generated: ").append(generatedAt).append('\n')
                .append("Actionable conditions: ").append(actionable.size()).append('\n')
                .append("WARNING: ").append(warnings).append(" | ERROR: ").append(errors)
                .append(" | CRITICAL: ").append(critical).append('\n')
                .append("Routine informational entries omitted: ").append(info).append('\n')
                .append("Entries omitted because the bounded collector was full: ").append(dropped)
                .append("\n\n");
        for (DiagnosticEntry entry : actionable) {
            report.append(entry.id()).append(" [").append(entry.severity()).append("] ")
                    .append(entry.phase()).append(" / ").append(entry.system()).append('\n')
                    .append("  First seen: ").append(entry.firstSeen()).append('\n')
                    .append("  Last seen: ").append(entry.lastSeen()).append('\n')
                    .append("  Occurrences: ").append(entry.occurrences()).append('\n')
                    .append("  Message: ").append(entry.message()).append('\n');
            if (!entry.exceptionType().isBlank()) {
                report.append("  Exception: ").append(entry.exceptionType()).append('\n');
            }
            if (entry.recovered()) {
                report.append("  Recovery: ").append(entry.recoveryMessage()).append('\n');
            }
            report.append('\n');
        }
        if (actionable.isEmpty()) {
            report.append("No warnings, errors, or critical diagnostics were recorded.\n");
        }
        return report.toString();
    }

    static String sanitise(String value) {
        String safe = CONTROL_CHARACTERS.matcher(value).replaceAll(" ");
        safe = SECRET_ASSIGNMENT.matcher(safe).replaceAll("$1$2[REDACTED]");
        return safe.length() > 1_000 ? safe.substring(0, 1_000) : safe;
    }

    private static String normaliseSystem(String system) {
        String value = system == null ? "core" : system.toLowerCase(Locale.ROOT).trim();
        value = value.replaceAll("[^a-z0-9]+", "-").replaceAll("(^-+|-+$)", "");
        return value.isBlank() ? "core" : value.substring(0, Math.min(value.length(), 32));
    }

    private static Level levelFor(DiagnosticSeverity severity) {
        return switch (severity) {
            case INFO -> Level.INFO;
            case WARNING -> Level.WARNING;
            case ERROR, CRITICAL -> Level.SEVERE;
        };
    }

    private static final class MutableEntry {
        private final String id;
        private final Instant firstSeen;
        private Instant lastSeen;
        private final DiagnosticSeverity severity;
        private final String system;
        private final DiagnosticPhase phase;
        private final String message;
        private final String exceptionType;
        private int occurrences = 1;
        private boolean recovered;
        private String recoveryMessage = "";

        private MutableEntry(String id, Instant now, DiagnosticSeverity severity, String system,
                             DiagnosticPhase phase, String message, String exceptionType) {
            this.id = id;
            this.firstSeen = now;
            this.lastSeen = now;
            this.severity = severity;
            this.system = system;
            this.phase = phase;
            this.message = message;
            this.exceptionType = exceptionType;
        }

        private DiagnosticEntry snapshot() {
            return new DiagnosticEntry(id, firstSeen, lastSeen, severity, system, phase,
                    message, exceptionType, occurrences, recovered, recoveryMessage);
        }
    }
}
