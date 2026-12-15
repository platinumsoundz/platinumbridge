package com.platinum.core.diagnostics;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class DiagnosticServiceTest {

    @TempDir
    Path temporaryDirectory;

    private static Logger quietLogger(String name) {
        Logger logger = Logger.getLogger(name);
        logger.setLevel(java.util.logging.Level.OFF);
        return logger;
    }

    @Test
    void groupsRepeatedFailuresIntoOneDiagnostic() {
        DiagnosticService diagnostics = new DiagnosticService(
                quietLogger("diagnostic-test-repeat"), temporaryDirectory,
                Clock.fixed(Instant.parse("2026-11-09T12:00:00Z"), ZoneOffset.UTC));

        DiagnosticEntry first = diagnostics.record(DiagnosticSeverity.ERROR, "Shop",
                DiagnosticPhase.MODULE_STARTUP, "Catalogue failed to load", null);
        DiagnosticEntry repeated = diagnostics.record(DiagnosticSeverity.ERROR, "shop",
                DiagnosticPhase.MODULE_STARTUP, "Catalogue failed to load", null);

        assertEquals(first.id(), repeated.id());
        assertEquals(2, repeated.occurrences());
        assertEquals(1, diagnostics.entries().size());
        assertEquals(1, diagnostics.count(DiagnosticSeverity.ERROR));
    }

    @Test
    void writesSanitisedReportAndTracksRecovery() throws Exception {
        DiagnosticService diagnostics = new DiagnosticService(
                quietLogger("diagnostic-test-report"), temporaryDirectory);
        DiagnosticEntry entry = diagnostics.record(DiagnosticSeverity.WARNING, "database",
                DiagnosticPhase.RUNTIME, "Connection password=hunter2 unavailable", null);

        assertTrue(diagnostics.markRecovered(entry.id(), "Connection restored"));
        Path report = diagnostics.writeReport();
        String contents = Files.readString(report);

        assertTrue(contents.contains(entry.id()));
        assertTrue(contents.contains("Connection restored"));
        assertTrue(contents.contains("password=[REDACTED]"));
        assertFalse(contents.contains("hunter2"));
    }

    @Test
    void omitsRoutineInfoEntriesFromReportDetails() throws Exception {
        DiagnosticService diagnostics = new DiagnosticService(
                quietLogger("diagnostic-test-omit-info"), temporaryDirectory);
        diagnostics.record(DiagnosticSeverity.INFO, "profiles",
                DiagnosticPhase.MODULE_STARTUP, "Module enabled successfully.", null);
        diagnostics.record(DiagnosticSeverity.WARNING, "vehicles",
                DiagnosticPhase.VALIDATION, "Owning module is not available.", null);

        String contents = Files.readString(diagnostics.writeReport());
        assertTrue(contents.contains("Actionable conditions: 1"));
        assertTrue(contents.contains("WARNING: 1 | ERROR: 0 | CRITICAL: 0"));
        assertTrue(contents.contains("Routine informational entries omitted: 1"));
        assertTrue(contents.contains("Owning module is not available."));
        assertFalse(contents.contains("Module enabled successfully."));
    }

    @Test
    void reportsCleanlyWhenOnlyRoutineInfoWasRecorded() throws Exception {
        DiagnosticService diagnostics = new DiagnosticService(
                quietLogger("diagnostic-test-info-only"), temporaryDirectory);
        diagnostics.record(DiagnosticSeverity.INFO, "profiles",
                DiagnosticPhase.MODULE_STARTUP, "Module enabled successfully.", null);

        String contents = Files.readString(diagnostics.writeReport());
        assertTrue(contents.contains("Actionable conditions: 0"));
        assertTrue(contents.contains("No warnings, errors, or critical diagnostics were recorded."));
        assertFalse(contents.contains("Module enabled successfully."));
    }

    @Test
    void searchesDiagnosticsCaseInsensitivelyAndPagesNewestFirst() {
        DiagnosticService diagnostics = new DiagnosticService(
                quietLogger("diagnostic-test-search"), temporaryDirectory);
        diagnostics.record(DiagnosticSeverity.ERROR, "shop",
                DiagnosticPhase.RUNTIME, "Catalogue could not load", null);
        diagnostics.record(DiagnosticSeverity.WARNING, "economy",
                DiagnosticPhase.VALIDATION, "Balance display is unavailable", null);
        diagnostics.record(DiagnosticSeverity.CRITICAL, "shop",
                DiagnosticPhase.RUNTIME, "Shop transaction integrity check failed", null);

        assertEquals(2, diagnostics.searchCount("SHOP", null));
        assertEquals(1, diagnostics.searchCount("catalogue", DiagnosticSeverity.ERROR));
        assertEquals(1, diagnostics.searchCount("critical", null));
        assertEquals(1, diagnostics.search("integrity", null, 0, 1).size());
        assertEquals(1, diagnostics.search("shop", null, 1, 1).size());
        assertTrue(diagnostics.find(diagnostics.search("integrity", null, 0, 1).get(0).id()) != null);
        assertTrue(diagnostics.search("missing", null, 0, 10).isEmpty());
    }

    @Test
    void boundsTheNumberOfUniqueEntries() {
        DiagnosticService diagnostics = new DiagnosticService(
                quietLogger("diagnostic-test-bound"), temporaryDirectory);
        for (int index = 0; index < DiagnosticService.MAX_ENTRIES + 2; index++) {
            diagnostics.record(DiagnosticSeverity.INFO, "test-" + index,
                    DiagnosticPhase.VALIDATION, "Check " + index, null);
        }

        assertEquals(DiagnosticService.MAX_ENTRIES, diagnostics.entries().size());
        assertEquals(2, diagnostics.droppedEntries());
    }
}
