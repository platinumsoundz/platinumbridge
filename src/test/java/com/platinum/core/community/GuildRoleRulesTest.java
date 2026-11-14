package com.platinum.core.community;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class GuildRoleRulesTest {
    @Test void officersCanInviteAndWithdrawButCannotManageRanksOrDisband() {
        assertTrue(GuildRoleRules.canInvite("officer"));
        assertTrue(GuildRoleRules.canWithdraw("officer"));
        assertFalse(GuildRoleRules.canManageRanks("officer"));
        assertFalse(GuildRoleRules.canDisband("officer"));
    }

    @Test void ownerHasGuildManagementRights() {
        assertTrue(GuildRoleRules.canInvite("owner"));
        assertTrue(GuildRoleRules.canWithdraw("owner"));
        assertTrue(GuildRoleRules.canManageRanks("owner"));
        assertTrue(GuildRoleRules.canDisband("owner"));
    }

    @Test void leadershipTransferPromotesTargetAndRetainsFormerOwnerAsOfficer() {
        assertEquals("owner", GuildRoleRules.roleAfterLeadershipTransfer(
                "new-owner", "old-owner", "new-owner", "member"));
        assertEquals("officer", GuildRoleRules.roleAfterLeadershipTransfer(
                "old-owner", "old-owner", "new-owner", "owner"));
        assertEquals("officer", GuildRoleRules.roleAfterLeadershipTransfer(
                "existing-officer", "old-owner", "new-owner", "officer"));
        assertEquals("member", GuildRoleRules.roleAfterLeadershipTransfer(
                "member", "old-owner", "new-owner", "unknown"));
    }

    @Test void leadershipTransferPolicyFailsClosedForMissingIdentities() {
        assertEquals("member", GuildRoleRules.roleAfterLeadershipTransfer(
                null, "old-owner", "new-owner", "owner"));
        assertEquals("member", GuildRoleRules.roleAfterLeadershipTransfer(
                "member", null, "new-owner", "officer"));
        assertEquals("member", GuildRoleRules.roleAfterLeadershipTransfer(
                "member", "old-owner", null, "officer"));
    }

    @Test void allGuildRanksMayAccessSharedStorage() {
        assertTrue(GuildRoleRules.canAccessStorage("owner"));
        assertTrue(GuildRoleRules.canAccessStorage("officer"));
        assertTrue(GuildRoleRules.canAccessStorage("member"));
    }

    @Test void membersAndUnknownRolesReceiveNoPrivilegedRights() {
        for (String role : new String[] {"member", "admin", "moderator", "", null}) {
            assertFalse(GuildRoleRules.canInvite(role));
            assertFalse(GuildRoleRules.canWithdraw(role));
            assertFalse(GuildRoleRules.canManageRanks(role));
            assertFalse(GuildRoleRules.canDisband(role));
        }
        assertEquals("member", GuildRoleRules.normalize("unexpected-role"));
    }
}
