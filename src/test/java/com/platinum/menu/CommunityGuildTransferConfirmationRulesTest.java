package com.platinum.menu;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class CommunityGuildTransferConfirmationRulesTest {
    @Test
    void requiresTheSameCurrentGuild() {
        UUID guild = UUID.randomUUID();
        assertTrue(CommunityGuildTransferConfirmationRules.matches(guild, guild));
        assertFalse(CommunityGuildTransferConfirmationRules.matches(guild, UUID.randomUUID()));
    }

    @Test
    void rejectsMissingGuildIdentity() {
        UUID guild = UUID.randomUUID();
        assertFalse(CommunityGuildTransferConfirmationRules.matches(null, guild));
        assertFalse(CommunityGuildTransferConfirmationRules.matches(guild, null));
    }
}
