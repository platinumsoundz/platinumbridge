package com.platinum;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PlatinumDiagnosticPathTest {

    @Test
    void diagnosticReportNameDoesNotRequireMatchingPathProviders() {
        Path report = Path.of("diagnostics", "latest-report.txt");

        assertEquals("latest-report.txt", Platinum.diagnosticReportName(report));
    }

    @Test
    void diagnosticReportNameFallsBackWhenPathHasNoFileName() {
        Path root = Path.of("/");

        assertEquals(root.toString(), Platinum.diagnosticReportName(root));
    }
}
