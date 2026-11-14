package com.platinum.core.community;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SocialBlockRulesTest {
    @Test
    void directInteractionRequiresNeitherPartyToHaveBlockedTheOther() {
        assertTrue(SocialBlockRules.mayInteract(false, false));
        assertFalse(SocialBlockRules.mayInteract(true, false));
        assertFalse(SocialBlockRules.mayInteract(false, true));
        assertFalse(SocialBlockRules.mayInteract(true, true));
    }
}
