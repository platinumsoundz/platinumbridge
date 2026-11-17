package com.platinum.core.audit;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Structured record for privileged or economically significant actions.
 */
public record AuditRecord(
        Instant timestamp,
        String actor,
        UUID actorId,
        String action,
        String target,
        String outcome,
        String details
) {
    private static final Pattern SECRET_ASSIGNMENT = Pattern.compile(
            "(?i)(password|passwd|token|secret|api[_-]?key|authorization)"
                    + "(\\s*[:=]\\s*)([^\\s,;]+)");

    public AuditRecord {
        timestamp = Objects.requireNonNullElseGet(timestamp, Instant::now);
        actor = clean(actor, "SYSTEM", 128);
        action = requireId(action, "action");
        target = clean(target, "-", 512);
        outcome = clean(outcome, "UNKNOWN", 64);
        details = redactSecrets(clean(details, "", 8_192));
    }

    private static String clean(String value, String fallback, int maximumLength) {
        if (value == null || value.isBlank()) return fallback;
        String normalized = value.replace('\n', ' ').replace('\r', ' ').trim();
        if (normalized.length() <= maximumLength) return normalized;
        String suffix = "…[truncated]";
        return normalized.substring(0, maximumLength - suffix.length()) + suffix;
    }

    private static String redactSecrets(String value) {
        return SECRET_ASSIGNMENT.matcher(value).replaceAll("$1$2[REDACTED]");
    }

    private static String requireId(String value, String field) {
        String normalized = clean(value, "", 96).toLowerCase(java.util.Locale.ROOT);
        if (normalized.length() > 96 || !normalized.matches("[a-z0-9][a-z0-9._-]*")) {
            throw new IllegalArgumentException("Invalid audit " + field + ": " + value);
        }
        return normalized;
    }
}
