package com.platinum.core.adventure;

import java.util.Objects;
import java.util.UUID;

/**
 * Pure validation rules for the owner-bound companion roster.
 * Persistence and Bukkit entity operations belong to AdventureModule.
 */
public final class CompanionRosterRules {
    private CompanionRosterRules() { }

    public static final int DEFAULT_LIMIT = 3;
    public static final int MAX_LIMIT = 10;

    public static int clampLimit(int configuredLimit) {
        return Math.max(1, Math.min(MAX_LIMIT, configuredLimit));
    }

    public static boolean mayRegister(UUID owner, UUID companion, UUID recordedOwner,
                                       int activeCount, int configuredLimit) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(companion, "companion");
        if (companion.equals(owner) || activeCount < 0) return false;
        // A recorded identity is already registered, whether it belongs to this owner or another.
        if (recordedOwner != null) return false;
        return activeCount < clampLimit(configuredLimit);
    }

    public static int countAfterRegistration(int activeCount, int configuredLimit) {
        if (activeCount < 0 || activeCount >= clampLimit(configuredLimit)) {
            throw new IllegalStateException("Companion roster is full or invalid.");
        }
        return activeCount + 1;
    }

    public static boolean shouldRemoveLoadedEntity(String storedState, UUID storedEntityId,
                                                    UUID loadedEntityId) {
        if (loadedEntityId == null) return false;
        if (!"active".equalsIgnoreCase(storedState)) return true;
        return storedEntityId != null && !storedEntityId.equals(loadedEntityId);
    }

    public static int countAfterRelease(int activeCount) {
        if (activeCount < 0) throw new IllegalArgumentException("Active count cannot be negative.");
        return Math.max(0, activeCount - 1);
    }
}
