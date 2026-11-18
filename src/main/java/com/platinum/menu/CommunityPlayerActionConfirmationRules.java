package com.platinum.menu;

import java.util.Set;
import java.util.UUID;

/** Revalidates destructive social actions against current Community state. */
final class CommunityPlayerActionConfirmationRules {
    private CommunityPlayerActionConfirmationRules() { }

    static boolean isEligible(String action, UUID actor, UUID target,
            Set<UUID> blocked, Set<UUID> friends) {
        if (actor == null || target == null || actor.equals(target)) return false;
        if ("block".equals(action)) return blocked != null && !blocked.contains(target);
        if ("friends".equals(action)) return friends != null && friends.contains(target);
        return false;
    }
}
