package com.platinum.menu;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class CommunityFactionLeaveConfirmationRulesTest {
    @Test
    void requiresTheSameCurrentFaction() {
        UUID faction = UUID.randomUUID();
        assertTrue(CommunityFactionLeaveConfirmationRules.matches(faction, faction));
        assertFalse(CommunityFactionLeaveConfirmationRules.matches(faction, UUID.randomUUID()));
    }

    @Test
    void rejectsMissingFactionIdentity() {
        UUID faction = UUID.randomUUID();
        assertFalse(CommunityFactionLeaveConfirmationRules.matches(null, faction));
        assertFalse(CommunityFactionLeaveConfirmationRules.matches(faction, null));
    }
}
