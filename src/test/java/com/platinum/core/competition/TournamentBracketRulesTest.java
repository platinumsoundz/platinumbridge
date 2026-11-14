package com.platinum.core.competition;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class TournamentBracketRulesTest {
    private TournamentBracketRules.Entrant entrant(int seed) {
        return new TournamentBracketRules.Entrant(new UUID(0L, seed), seed);
    }

    @Test
    void sixEntrantsGiveByesToTopSeedsAndPairRemainingSeedsHighAgainstLow() {
        List<TournamentBracketRules.Match> round = TournamentBracketRules.openingRound(
                List.of(entrant(6), entrant(2), entrant(5), entrant(1), entrant(4), entrant(3)));

        assertEquals(4, round.size());
        assertTrue(round.get(0).isBye());
        assertEquals(1, round.get(0).first().seed());
        assertEquals(round.get(0).first().playerId(), round.get(0).winner());
        assertTrue(round.get(1).isBye());
        assertEquals(2, round.get(1).first().seed());
        assertEquals(3, round.get(2).first().seed());
        assertEquals(6, round.get(2).second().seed());
        assertEquals(4, round.get(3).first().seed());
        assertEquals(5, round.get(3).second().seed());
    }

    @Test
    void powerOfTwoFieldPairsHighestSeedAgainstLowestSeed() {
        List<TournamentBracketRules.Match> round = TournamentBracketRules.openingRound(
                List.of(entrant(4), entrant(2), entrant(1), entrant(3)));

        assertEquals(2, round.size());
        assertEquals(1, round.get(0).first().seed());
        assertEquals(4, round.get(0).second().seed());
        assertEquals(2, round.get(1).first().seed());
        assertEquals(3, round.get(1).second().seed());
    }

    @Test
    void winnerMustBelongToAnUndecidedMatchAndRoundAdvancesOnlyWhenComplete() {
        List<TournamentBracketRules.Match> round = TournamentBracketRules.openingRound(
                List.of(entrant(1), entrant(2), entrant(3), entrant(4)));
        List<TournamentBracketRules.Match> unresolved = round;
        assertThrows(IllegalStateException.class, () -> TournamentBracketRules.roundWinners(unresolved));
        assertThrows(IllegalArgumentException.class,
                () -> TournamentBracketRules.recordWinner(unresolved, 1, new UUID(0L, 99L)));

        round = TournamentBracketRules.recordWinner(round, 1, entrant(1).playerId());
        round = TournamentBracketRules.recordWinner(round, 2, entrant(2).playerId());
        assertEquals(List.of(entrant(1).playerId(), entrant(2).playerId()),
                TournamentBracketRules.roundWinners(round));
        List<TournamentBracketRules.Match> resolved = round;
        assertThrows(IllegalStateException.class,
                () -> TournamentBracketRules.recordWinner(resolved, 1, entrant(4).playerId()));
    }

    @Test
    void nextRoundPairsOpposingBracketHalvesAndKeepsTopSeedsApart() {
        List<TournamentBracketRules.Match> round = TournamentBracketRules.openingRound(
                List.of(entrant(1), entrant(2), entrant(3), entrant(4), entrant(5), entrant(6)));
        round = TournamentBracketRules.recordWinner(round, 3, entrant(3).playerId());
        round = TournamentBracketRules.recordWinner(round, 4, entrant(5).playerId());

        List<TournamentBracketRules.Match> next = TournamentBracketRules.nextRound(round);
        assertEquals(2, next.size());
        assertEquals(entrant(1).playerId(), next.get(0).first().playerId());
        assertEquals(entrant(5).playerId(), next.get(0).second().playerId());
        assertEquals(entrant(2).playerId(), next.get(1).first().playerId());
        assertEquals(entrant(3).playerId(), next.get(1).second().playerId());

        next = TournamentBracketRules.recordWinner(next, 1, entrant(1).playerId());
        next = TournamentBracketRules.recordWinner(next, 2, entrant(2).playerId());
        List<TournamentBracketRules.Match> finalRound = TournamentBracketRules.nextRound(next);
        assertEquals(1, finalRound.size());
        finalRound = TournamentBracketRules.recordWinner(finalRound, 1, entrant(1).playerId());
        assertEquals(List.of(entrant(1).playerId()), TournamentBracketRules.roundWinners(finalRound));
        List<TournamentBracketRules.Match> completedFinal = finalRound;
        assertThrows(IllegalStateException.class,
                () -> TournamentBracketRules.nextRound(completedFinal));
    }

    @Test
    void rejectsInvalidFieldAndDuplicateEntrantsOrSeeds() {
        assertThrows(IllegalArgumentException.class,
                () -> TournamentBracketRules.openingRound(List.of(entrant(1))));
        assertThrows(IllegalArgumentException.class,
                () -> TournamentBracketRules.openingRound(List.of(entrant(1), entrant(1))));
        assertThrows(IllegalArgumentException.class,
                () -> TournamentBracketRules.openingRound(List.of(entrant(1),
                        new TournamentBracketRules.Entrant(new UUID(0L, 99L), 1))));
        assertThrows(IllegalArgumentException.class,
                () -> TournamentBracketRules.openingRound(java.util.Collections.nCopies(65, entrant(1))));
        assertThrows(IllegalArgumentException.class,
                () -> TournamentBracketRules.openingRound(java.util.Arrays.asList(entrant(1), null)));
    }
}
