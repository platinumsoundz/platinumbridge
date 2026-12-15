package com.platinum.core.setup;

import java.util.Objects;

/**
 * Evidence that an owner approved one specific setting change in one exact
 * plan and configuration snapshot. This record does not itself apply anything.
 */
public record ServerSetupApproval(
        String settingPath,
        String planFingerprint,
        String snapshotFingerprint,
        String ownerId,
        long approvedAtEpochMillis) {

    public ServerSetupApproval {
        settingPath = requireText(settingPath, "settingPath");
        planFingerprint = requireFingerprint(planFingerprint, "planFingerprint");
        snapshotFingerprint = requireFingerprint(snapshotFingerprint, "snapshotFingerprint");
        ownerId = requireText(ownerId, "ownerId");
        if (approvedAtEpochMillis <= 0) {
            throw new IllegalArgumentException("approvedAtEpochMillis must be positive");
        }
    }

    private static String requireText(String value, String name) {
        Objects.requireNonNull(value, name);
        if (value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
        return value.trim();
    }

    private static String requireFingerprint(String value, String name) {
        String fingerprint = requireText(value, name);
        if (!fingerprint.matches("[a-fA-F0-9]{64}")) {
            throw new IllegalArgumentException(name + " must be a 64-character SHA-256 hex digest");
        }
        return fingerprint.toLowerCase(java.util.Locale.ROOT);
    }
}
