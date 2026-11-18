package com.platinum.menu;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class CommunityGuildLeaveConfirmationRulesTest {
    @Test
    void requiresTheSameCurrentGuild() {
        UUID guild = UUID.randomUUID();
        assertTrue(CommunityGuildLeaveConfirmationRules.matches(guild, guild));
        assertFalse(CommunityGuildLeaveConfirmationRules.matches(guild, UUID.randomUUID()));
    }

    @Test
    void rejectsMissingGuildIdentity() {
        UUID guild = UUID.randomUUID();
        assertFalse(CommunityGuildLeaveConfirmationRules.matches(null, guild));
        assertFalse(CommunityGuildLeaveConfirmationRules.matches(guild, null));
    }
}
