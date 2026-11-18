package com.platinum.core.community;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PartyTravelRulesTest {
    @Test void offersRequireEnabledFeatureLeaderMembershipAndOnlineRecipient() {
        assertTrue(PartyTravelRules.mayOffer(true, true, true, true, false));
        assertFalse(PartyTravelRules.mayOffer(false, true, true, true, false));
        assertFalse(PartyTravelRules.mayOffer(true, false, true, true, false));
        assertFalse(PartyTravelRules.mayOffer(true, true, false, true, false));
        assertFalse(PartyTravelRules.mayOffer(true, true, true, false, false));
        assertFalse(PartyTravelRules.mayOffer(true, true, true, true, true));
    }

    @Test void acceptanceRequiresConsentCurrentMembershipAndSafeNonCombatState() {
        assertTrue(PartyTravelRules.mayAccept(true, true, true, true, false, true));
        assertFalse(PartyTravelRules.mayAccept(false, true, true, true, false, true));
        assertFalse(PartyTravelRules.mayAccept(true, false, true, true, false, true));
        assertFalse(PartyTravelRules.mayAccept(true, true, false, true, false, true));
        assertFalse(PartyTravelRules.mayAccept(true, true, true, false, false, true));
        assertFalse(PartyTravelRules.mayAccept(true, true, true, true, true, true));
        assertFalse(PartyTravelRules.mayAccept(true, true, true, true, false, false));
    }

    @Test void completionRechecksEverySafetyCondition() {
        assertTrue(PartyTravelRules.mayComplete(true, true, true, true, false, true));
        assertFalse(PartyTravelRules.mayComplete(true, false, true, true, false, true));
        assertFalse(PartyTravelRules.mayComplete(true, true, true, true, true, true));
        assertFalse(PartyTravelRules.mayComplete(true, true, true, true, false, false));
    }
    @Test void partyTravelRejectsBlockedRelationshipsAndStaleLeaders() {
        assertFalse(PartyTravelRules.mayOffer(true, true, true, true, false, false));
        assertFalse(PartyTravelRules.mayAccept(true, true, true, true, false, true, false, true));
        assertFalse(PartyTravelRules.mayAccept(true, true, true, true, false, true, true, false));
        assertFalse(PartyTravelRules.mayComplete(true, true, true, true, false, true, false, true));
        assertFalse(PartyTravelRules.mayComplete(true, true, true, true, false, true, true, false));
    }
}
