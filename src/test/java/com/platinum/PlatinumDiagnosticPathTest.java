package com.platinum;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.net.URI;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PlatinumDiagnosticPathTest {

    @TempDir
    Path temporaryDirectory;

    @Test
    void diagnosticReportNameSupportsPathsFromAnotherProvider() throws Exception {
        Path archive = temporaryDirectory.resolve("diagnostics.zip");
        Files.createFile(archive);

        try (var zipFileSystem = FileSystems.newFileSystem(
                URI.create("jar:" + archive.toUri()), Map.of("create", "true"))) {
            Path report = zipFileSystem.getPath("/diagnostics/latest-report.txt");

            assertEquals("latest-report.txt", Platinum.diagnosticReportName(report));
        }
    }

    @Test
    void diagnosticReportNameFallsBackWhenPathHasNoFileName() {
        Path root = Path.of("/");

        assertEquals(root.toString(), Platinum.diagnosticReportName(root));
    }
}
