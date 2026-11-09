package com.platinum.core.diagnostics;

/** Lifecycle stage in which a diagnostic was observed. */
public enum DiagnosticPhase {
    BOOTSTRAP,
    CONFIGURATION,
    VALIDATION,
    MODULE_STARTUP,
    MODULE_SHUTDOWN,
    RUNTIME,
    RECOVERY
}
