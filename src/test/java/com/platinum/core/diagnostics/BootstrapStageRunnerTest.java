package com.platinum.core.diagnostics;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class BootstrapStageRunnerTest {
    @TempDir Path temporaryDirectory;

    @Test
    void laterIndependentStagesRunAfterEarlierStageFailure() {
        DiagnosticService diagnostics = new DiagnosticService(
                Logger.getLogger("bootstrap-stage-test"), temporaryDirectory);
        AtomicBoolean laterStageRan = new AtomicBoolean();

        var results = BootstrapStageRunner.runAll(diagnostics,
                new BootstrapStageRunner.Stage("broken-stage", () -> {
                    throw new IllegalStateException("injected failure");
                }),
                new BootstrapStageRunner.Stage("independent-stage", () -> laterStageRan.set(true)));

        assertEquals(java.util.List.of(false, true), results);
        assertTrue(laterStageRan.get());
        assertEquals(1, diagnostics.count(DiagnosticSeverity.ERROR));
        assertEquals(1, diagnostics.count(DiagnosticSeverity.INFO));
    }
}
