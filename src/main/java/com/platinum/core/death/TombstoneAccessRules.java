package com.platinum.core.death;

import java.util.Objects;
import java.util.UUID;

/**
 * Owner/public access policy for permanent death-recovery tombstones.
 *
 * Tombstones never expire. The owner-only window ends exactly ten minutes
 * after creation; after that point every player may access the grave.
 */
public final class TombstoneAccessRules {

    public static final long OWNER_PROTECTION_MILLIS = 10L * 60L * 1_000L;

    private TombstoneAccessRules() { }

    public static boolean ownerProtectionActive(long createdAtMillis, long nowMillis) {
        if (createdAtMillis <= 0L || nowMillis < createdAtMillis) {
            return true;
        }
        long protectionEndsAt = createdAtMillis > Long.MAX_VALUE - OWNER_PROTECTION_MILLIS
                ? Long.MAX_VALUE : createdAtMillis + OWNER_PROTECTION_MILLIS;
        return nowMillis < protectionEndsAt;
    }

    public static boolean mayAccess(UUID ownerId, UUID actorId,
                                    long createdAtMillis, long nowMillis) {
        if (ownerId == null || actorId == null) {
            return false;
        }
        if (ownerId.equals(actorId)) {
            return true;
        }
        return !ownerProtectionActive(createdAtMillis, nowMillis);
    }

    /** Tombstone contents are retained until retrieved; there is no age-based expiry. */
    public static boolean isExpired(long createdAtMillis, long nowMillis) {
        return false;
    }

    public static long remainingOwnerProtectionMillis(long createdAtMillis, long nowMillis) {
        if (createdAtMillis <= 0L || nowMillis < createdAtMillis) {
            return OWNER_PROTECTION_MILLIS;
        }
        long protectionEndsAt = createdAtMillis > Long.MAX_VALUE - OWNER_PROTECTION_MILLIS
                ? Long.MAX_VALUE : createdAtMillis + OWNER_PROTECTION_MILLIS;
        return Math.max(0L, protectionEndsAt - nowMillis);
    }
}
