package com.platinum.menu;

import java.util.UUID;

/** Prevents a faction-leave confirmation from applying to a changed membership. */
final class CommunityFactionLeaveConfirmationRules {
    private CommunityFactionLeaveConfirmationRules() { }

    static boolean matches(UUID expectedFactionId, UUID currentFactionId) {
        return expectedFactionId != null && expectedFactionId.equals(currentFactionId);
    }
}
