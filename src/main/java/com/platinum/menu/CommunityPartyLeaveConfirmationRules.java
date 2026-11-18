package com.platinum.menu;

import java.util.UUID;

/** Prevents a party-leave confirmation from applying to a changed membership. */
final class CommunityPartyLeaveConfirmationRules {
    private CommunityPartyLeaveConfirmationRules() { }

    static boolean matches(UUID expectedPartyLeader, UUID currentPartyLeader) {
        return expectedPartyLeader != null && expectedPartyLeader.equals(currentPartyLeader);
    }
}
