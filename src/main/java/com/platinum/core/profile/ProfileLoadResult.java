package com.platinum.core.profile;

import java.util.Objects;

/**
 * Describes how a profile was obtained. A failed load is an exception and can
 * never be mistaken for a new profile or trigger first-join onboarding.
 */
public record ProfileLoadResult(PlayerProfile profile, Origin origin) {
    public enum Origin {
        NEW,
        PRIMARY,
        BACKUP,
        ALREADY_LOADED
    }

    public ProfileLoadResult {
        Objects.requireNonNull(profile, "profile");
        Objects.requireNonNull(origin, "origin");
    }

    public boolean newlyCreated() {
        return origin == Origin.NEW;
    }

    public boolean recoveredFromBackup() {
        return origin == Origin.BACKUP;
    }
}
