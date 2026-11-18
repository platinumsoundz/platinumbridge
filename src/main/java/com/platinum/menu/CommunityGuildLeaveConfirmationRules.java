package com.platinum.menu;

import java.util.UUID;

/** Prevents a guild-leave confirmation from applying to a changed membership. */
final class CommunityGuildLeaveConfirmationRules {
    private CommunityGuildLeaveConfirmationRules() { }

    static boolean matches(UUID expectedGuildId, UUID currentGuildId) {
        return expectedGuildId != null && expectedGuildId.equals(currentGuildId);
    }
}
