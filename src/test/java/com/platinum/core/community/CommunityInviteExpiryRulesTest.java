package com.platinum.core.community;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CommunityInviteExpiryRulesTest {
    @Test
    void disabledAndLegacyInvitationsNeverExpire() {
        assertFalse(CommunityInviteExpiryRules.expired(1_000L, 999_999L, 0L));
        assertFalse(CommunityInviteExpiryRules.expired(0L, 999_999L, 60L));
        assertFalse(CommunityInviteExpiryRules.expired(1_000L, 999_999L, -1L));
    }

    @Test
    void expiresAtConfiguredBoundary() {
        assertFalse(CommunityInviteExpiryRules.expired(1_000L, 60_999L, 60L));
        assertTrue(CommunityInviteExpiryRules.expired(1_000L, 61_000L, 60L));
    }

    @Test
    void clockRollbackAndOverflowFailSafeWithoutPrematureExpiry() {
        assertFalse(CommunityInviteExpiryRules.expired(5_000L, 4_000L, 1L));
        assertFalse(CommunityInviteExpiryRules.expired(1L, Long.MAX_VALUE, Long.MAX_VALUE));
    }
}
