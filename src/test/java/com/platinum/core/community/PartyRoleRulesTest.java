package com.platinum.core.community;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PartyRoleRulesTest {
    @Test
    void ownerAndOfficerMayInviteButMembersMayNot() {
        assertTrue(PartyRoleRules.canInvite("owner"));
        assertTrue(PartyRoleRules.canInvite("officer"));
        assertFalse(PartyRoleRules.canInvite("member"));
        assertFalse(PartyRoleRules.canInvite("unknown"));
    }

    @Test
    void onlyOwnerMayManageRanks() {
        assertTrue(PartyRoleRules.canManageRanks("owner"));
        assertFalse(PartyRoleRules.canManageRanks("officer"));
        assertFalse(PartyRoleRules.canManageRanks("member"));
    }

    @Test
    void leadershipTransferPromotesTargetAndRetainsFormerOwnerAsOfficer() {
        assertEquals("owner", PartyRoleRules.roleAfterLeadershipTransfer(
                "new-owner", "old-owner", "new-owner", "member"));
        assertEquals("officer", PartyRoleRules.roleAfterLeadershipTransfer(
                "old-owner", "old-owner", "new-owner", "owner"));
        assertEquals("officer", PartyRoleRules.roleAfterLeadershipTransfer(
                "existing-officer", "old-owner", "new-owner", "officer"));
        assertEquals("member", PartyRoleRules.roleAfterLeadershipTransfer(
                "member", "old-owner", "new-owner", "unknown"));
    }

    @Test
    void roleNormalizationFailsClosedToMember() {
        assertEquals("owner", PartyRoleRules.normalize(" OWNER "));
        assertEquals("officer", PartyRoleRules.normalize("Officer"));
        assertEquals("member", PartyRoleRules.normalize(null));
        assertEquals("member", PartyRoleRules.normalize("administrator"));
    }
}
