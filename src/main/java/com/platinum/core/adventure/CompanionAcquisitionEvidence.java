package com.platinum.core.adventure;

import java.util.Objects;

/** Trusted server-side proof reference for one explicit companion acquisition. */
public record CompanionAcquisitionEvidence(
        CompanionAcquisitionSource source,
        String evidenceId,
        String referenceId,
        long issuedAtMillis
) {
    public CompanionAcquisitionEvidence {
        Objects.requireNonNull(source, "source");
        if (source == CompanionAcquisitionSource.MARKETPLACE) {
            throw new IllegalArgumentException("Marketplace acquisition uses its own purchase transaction.");
        }
        if (evidenceId == null || !evidenceId.matches("[A-Za-z0-9._:-]{1,96}")) {
            throw new IllegalArgumentException("Evidence ID must be a stable, bounded identifier.");
        }
        if (referenceId == null || !referenceId.matches("[A-Za-z0-9._:-]{1,96}")) {
            throw new IllegalArgumentException("Reference ID must be a stable, bounded identifier.");
        }
        if (issuedAtMillis < 1L) throw new IllegalArgumentException("Evidence timestamp must be positive.");
    }
}
