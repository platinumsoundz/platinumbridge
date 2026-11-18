package com.platinum.menu;

import java.util.UUID;

/** Prevents a party leadership confirmation from applying to a different party. */
final class CommunityPartyTransferConfirmationRules {
    private CommunityPartyTransferConfirmationRules() { }

    static boolean matches(UUID expectedPartyLeader, UUID currentPartyLeader) {
        return expectedPartyLeader != null && expectedPartyLeader.equals(currentPartyLeader);
    }
}
