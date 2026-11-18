package com.platinum.core.community;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TeleportRequestRulesTest {
    @Test void requestsRequireConsentEligibleOnlinePlayersOutsideCombat() {
        assertTrue(TeleportRequestRules.mayRequest(true,false,true,false,false,0,false));
        assertFalse(TeleportRequestRules.mayRequest(false,false,true,false,false,0,false));
        assertFalse(TeleportRequestRules.mayRequest(true,true,true,false,false,0,false));
        assertFalse(TeleportRequestRules.mayRequest(true,false,false,false,false,0,false));
        assertFalse(TeleportRequestRules.mayRequest(true,false,true,true,false,0,false));
    }

    @Test void cooldownDuplicatesAndPerTargetCapacityAreEnforced() {
        assertFalse(TeleportRequestRules.mayRequest(true,false,true,false,true,0,false));
        assertFalse(TeleportRequestRules.mayRequest(true,false,true,false,false,0,true));
        assertFalse(TeleportRequestRules.mayRequest(true,false,true,false,false,5,false));
        assertTrue(TeleportRequestRules.mayRequest(true,false,true,false,false,4,false));
    }

    @Test void expiryUsesAnInclusiveBoundary() {
        assertFalse(TeleportRequestRules.expired(100,101));
        assertTrue(TeleportRequestRules.expired(100,100));
        assertTrue(TeleportRequestRules.expired(101,100));
    }
    @Test void countdownCompletionRechecksConsentAvailabilityAndSafety() {
        assertTrue(TeleportRequestRules.mayComplete(true,true,true,true,true,false,true));
        assertFalse(TeleportRequestRules.mayComplete(false,true,true,true,true,false,true));
        assertFalse(TeleportRequestRules.mayComplete(true,false,true,true,true,false,true));
        assertFalse(TeleportRequestRules.mayComplete(true,true,false,true,true,false,true));
        assertFalse(TeleportRequestRules.mayComplete(true,true,true,false,true,false,true));
        assertFalse(TeleportRequestRules.mayComplete(true,true,true,true,false,false,true));
        assertFalse(TeleportRequestRules.mayComplete(true,true,true,true,true,true,true));
        assertFalse(TeleportRequestRules.mayComplete(true,true,true,true,true,false,false));
    }
}
