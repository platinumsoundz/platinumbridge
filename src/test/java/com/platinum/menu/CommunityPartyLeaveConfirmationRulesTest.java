package com.platinum.menu;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class CommunityPartyLeaveConfirmationRulesTest {
    @Test
    void requiresTheSameCurrentParty() {
        UUID leader = UUID.randomUUID();
        assertTrue(CommunityPartyLeaveConfirmationRules.matches(leader, leader));
        assertFalse(CommunityPartyLeaveConfirmationRules.matches(leader, UUID.randomUUID()));
    }

    @Test
    void rejectsMissingPartyIdentity() {
        UUID leader = UUID.randomUUID();
        assertFalse(CommunityPartyLeaveConfirmationRules.matches(null, leader));
        assertFalse(CommunityPartyLeaveConfirmationRules.matches(leader, null));
    }
}
