package com.platinum.core.community;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CommunityElectionRulesTest {
    @Test void onlyCurrentTownMayorMayFinalizeElection() {
        java.util.UUID mayor = java.util.UUID.randomUUID();
        java.util.UUID member = java.util.UUID.randomUUID();
        assertEquals(true, CommunityElectionRules.mayFinalizeTownElection(mayor, mayor));
        assertEquals(false, CommunityElectionRules.mayFinalizeTownElection(member, mayor));
        assertEquals(false, CommunityElectionRules.mayFinalizeTownElection(null, mayor));
        assertEquals(false, CommunityElectionRules.mayFinalizeTownElection(mayor, null));
    }

    @Test void uniqueHighestVoteWins() {
        assertEquals("candidate-b", CommunityElectionRules.winner(
                Map.of("candidate-a", 2, "candidate-b", 4, "candidate-c", 1), "current"));
    }

    @Test void tiedOrEmptyElectionPreservesCurrentLeader() {
        assertEquals("current", CommunityElectionRules.winner(
                Map.of("candidate-a", 3, "candidate-b", 3), "current"));
        assertEquals("current", CommunityElectionRules.winner(Map.of(), "current"));
    }

    @Test void invalidVoteCountsCannotWin() {
        assertEquals("current", CommunityElectionRules.winner(
                Map.of("candidate-a", 0, "candidate-b", -1), "current"));
    }
}
