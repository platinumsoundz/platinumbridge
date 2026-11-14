package com.platinum.core.community;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CommunityElectionRulesTest {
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
