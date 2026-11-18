package com.platinum.menu;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class CommunityPartyTransferConfirmationRulesTest {
    @Test
    void requiresTheSameCurrentParty() {
        UUID leader = UUID.randomUUID();
        assertTrue(CommunityPartyTransferConfirmationRules.matches(leader, leader));
        assertFalse(CommunityPartyTransferConfirmationRules.matches(leader, UUID.randomUUID()));
    }

    @Test
    void rejectsMissingPartyIdentity() {
        UUID leader = UUID.randomUUID();
        assertFalse(CommunityPartyTransferConfirmationRules.matches(null, leader));
        assertFalse(CommunityPartyTransferConfirmationRules.matches(leader, null));
    }
}
