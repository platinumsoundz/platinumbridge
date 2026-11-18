package com.platinum.menu;

import java.util.UUID;

/** Prevents a faction leadership confirmation from applying to a different faction. */
final class CommunityFactionTransferConfirmationRules {
    private CommunityFactionTransferConfirmationRules() { }

    static boolean matches(UUID expectedFactionId, UUID currentFactionId) {
        return expectedFactionId != null && expectedFactionId.equals(currentFactionId);
    }
}
