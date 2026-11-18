package com.platinum.menu;

import java.util.UUID;

/** Prevents a guild leadership confirmation from applying to a different guild. */
final class CommunityGuildTransferConfirmationRules {
    private CommunityGuildTransferConfirmationRules() { }

    static boolean matches(UUID expectedGuildId, UUID currentGuildId) {
        return expectedGuildId != null && expectedGuildId.equals(currentGuildId);
    }
}
