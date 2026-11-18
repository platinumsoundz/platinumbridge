package com.platinum.menu;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class CommunityFactionTransferConfirmationRulesTest {
    @Test
    void requiresTheSameCurrentFaction() {
        UUID faction = UUID.randomUUID();
        assertTrue(CommunityFactionTransferConfirmationRules.matches(faction, faction));
        assertFalse(CommunityFactionTransferConfirmationRules.matches(faction, UUID.randomUUID()));
    }

    @Test
    void rejectsMissingFactionIdentity() {
        UUID faction = UUID.randomUUID();
        assertFalse(CommunityFactionTransferConfirmationRules.matches(null, faction));
        assertFalse(CommunityFactionTransferConfirmationRules.matches(faction, null));
    }
}
