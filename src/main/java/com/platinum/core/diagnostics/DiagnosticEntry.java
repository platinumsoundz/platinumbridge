package com.platinum.core.diagnostics;

import java.time.Instant;

/** Immutable view of one de-duplicated diagnostic condition. */
public record DiagnosticEntry(
        String id,
        Instant firstSeen,
        Instant lastSeen,
        DiagnosticSeverity severity,
        String system,
        DiagnosticPhase phase,
        String message,
        String exceptionType,
        int occurrences,
        boolean recovered,
        String recoveryMessage
) { }
