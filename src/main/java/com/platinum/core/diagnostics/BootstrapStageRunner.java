package com.platinum.core.diagnostics;

import java.util.List;
import java.util.Objects;

/** Runs independent startup stages and records failures without skipping later stages. */
public final class BootstrapStageRunner {
    public record Stage(String id, Runnable action) {
        public Stage {
            id = Objects.requireNonNull(id, "id").trim();
            if (id.isBlank()) throw new IllegalArgumentException("Stage ID cannot be blank.");
            Objects.requireNonNull(action, "action");
        }
    }

    private BootstrapStageRunner() { }

    public static List<Boolean> runAll(DiagnosticService diagnostics, Stage... stages) {
        Objects.requireNonNull(diagnostics, "diagnostics");
        Objects.requireNonNull(stages, "stages");
        java.util.ArrayList<Boolean> results = new java.util.ArrayList<>(stages.length);
        for (Stage stage : stages) {
            try {
                stage.action().run();
                results.add(true);
                diagnostics.record(DiagnosticSeverity.INFO, stage.id(), DiagnosticPhase.BOOTSTRAP,
                        "Startup stage completed.", null);
            } catch (RuntimeException | LinkageError failure) {
                results.add(false);
                diagnostics.record(DiagnosticSeverity.ERROR, stage.id(), DiagnosticPhase.BOOTSTRAP,
                        "Startup stage failed; subsequent independent stages will continue.", failure);
            }
        }
        return List.copyOf(results);
    }
}
