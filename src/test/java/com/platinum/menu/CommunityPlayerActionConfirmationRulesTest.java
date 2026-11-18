package com.platinum.menu;

import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class CommunityPlayerActionConfirmationRulesTest {
    private final UUID actor = UUID.randomUUID();
    private final UUID target = UUID.randomUUID();

    @Test
    void blockConfirmationRequiresTargetNotAlreadyBlocked() {
        assertTrue(CommunityPlayerActionConfirmationRules.isEligible(
                "block", actor, target, Set.of(), Set.of()));
        assertFalse(CommunityPlayerActionConfirmationRules.isEligible(
                "block", actor, target, Set.of(target), Set.of()));
    }

    @Test
    void friendRemovalConfirmationRequiresCurrentFriendship() {
        assertTrue(CommunityPlayerActionConfirmationRules.isEligible(
                "friends", actor, target, Set.of(), Set.of(target)));
        assertFalse(CommunityPlayerActionConfirmationRules.isEligible(
                "friends", actor, target, Set.of(), Set.of()));
    }

    @Test
    void rejectsSelfNullAndUnsupportedActions() {
        assertFalse(CommunityPlayerActionConfirmationRules.isEligible(
                "block", actor, actor, Set.of(), Set.of()));
        assertFalse(CommunityPlayerActionConfirmationRules.isEligible(
                "friends", null, target, Set.of(), Set.of(target)));
        assertFalse(CommunityPlayerActionConfirmationRules.isEligible(
                "friends", actor, null, Set.of(), Set.of(target)));
        assertFalse(CommunityPlayerActionConfirmationRules.isEligible(
                "unblock", actor, target, Set.of(), Set.of()));
        assertFalse(CommunityPlayerActionConfirmationRules.isEligible(
                "delete", actor, target, Set.of(), Set.of(target)));
    }
}
