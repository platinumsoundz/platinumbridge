package com.platinum.menu;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class CommunitySettlementConfirmationRulesTest {
    @Test
    void townAndNationConfirmationsMustMatchCurrentMembership() {
        UUID town = UUID.randomUUID();
        UUID nation = UUID.randomUUID();
        assertTrue(CommunitySettlementConfirmationRules.matches("town", town, town, nation));
        assertTrue(CommunitySettlementConfirmationRules.matches("nation", nation, town, nation));
        assertFalse(CommunitySettlementConfirmationRules.matches("town", UUID.randomUUID(), town, nation));
        assertFalse(CommunitySettlementConfirmationRules.matches("nation", UUID.randomUUID(), town, nation));
    }

    @Test
    void missingOrUnsupportedConfirmationIdentityIsRejected() {
        UUID id = UUID.randomUUID();
        assertFalse(CommunitySettlementConfirmationRules.matches("town", null, id, id));
        assertFalse(CommunitySettlementConfirmationRules.matches("nation", null, id, id));
        assertFalse(CommunitySettlementConfirmationRules.matches("guild", id, id, id));
        assertFalse(CommunitySettlementConfirmationRules.matches(null, id, id, id));
    }
}
