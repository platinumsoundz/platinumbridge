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
