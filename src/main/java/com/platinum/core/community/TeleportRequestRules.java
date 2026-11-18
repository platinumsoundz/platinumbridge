package com.platinum.core.community;

/** Pure admission and expiry rules for consent-based teleport requests. */
public final class TeleportRequestRules {
    public static final int MAXIMUM_PENDING_PER_TARGET=5;
    private TeleportRequestRules() { }

    public static boolean mayRequest(boolean enabled,boolean samePlayer,boolean bothOnline,
                                     boolean eitherCombatTagged,boolean cooldownActive,
                                     int pendingCount,boolean duplicate) {
        return enabled&&!samePlayer&&bothOnline&&!eitherCombatTagged&&!cooldownActive
                &&pendingCount>=0&&pendingCount<MAXIMUM_PENDING_PER_TARGET&&!duplicate;
    }

    public static boolean mayComplete(boolean enabled,boolean requesterOnline,boolean targetOnline,
                                      boolean consented,boolean interactionAllowed,
                                      boolean eitherCombatTagged,boolean destinationSafe) {
        return enabled&&requesterOnline&&targetOnline&&consented&&interactionAllowed
                &&!eitherCombatTagged&&destinationSafe;
    }

    public static boolean expired(long nowMillis,long expiresAtMillis) {
        return expiresAtMillis<=nowMillis;
    }
}
