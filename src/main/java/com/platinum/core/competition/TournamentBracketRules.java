package com.platinum.core.competition;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Deterministic, bounded single-elimination bracket rules.
 *
 * This class deliberately owns no Bukkit state, scheduling, persistence or rewards.
 * Those concerns are layered on top by the tournament service.
 */
public final class TournamentBracketRules {
    public static final int MIN_ENTRANTS = 2;
    public static final int MAX_ENTRANTS = 64;

    private TournamentBracketRules() { }

    public record Entrant(UUID playerId, int seed) {
        public Entrant {
            if (playerId == null) throw new IllegalArgumentException("Entrant player ID is required.");
            if (seed < 1 || seed > MAX_ENTRANTS) throw new IllegalArgumentException("Seed is outside the supported range.");
        }
    }

    public record Match(int number, Entrant first, Entrant second, UUID winner) {
        public Match {
            if (number < 1 || first == null) throw new IllegalArgumentException("A match number and first entrant are required.");
            if (second == null && !first.playerId().equals(winner)) {
                throw new IllegalArgumentException("A bye must be awarded to its only entrant.");
            }
            if (second != null && winner != null
                    && !winner.equals(first.playerId()) && !winner.equals(second.playerId())) {
                throw new IllegalArgumentException("Match winner must be one of its entrants.");
            }
        }

        public boolean isBye() { return second == null; }
        public boolean isComplete() { return winner != null; }
    }

    /** Creates round one. Highest seeds receive byes; remaining seeds pair high against low. */
    public static List<Match> openingRound(List<Entrant> supplied) {
        if (supplied == null || supplied.size() < MIN_ENTRANTS || supplied.size() > MAX_ENTRANTS) {
            throw new IllegalArgumentException("A tournament requires between 2 and 64 entrants.");
        }
        List<Entrant> entrants = new ArrayList<>(supplied);
        if (entrants.stream().anyMatch(entrant -> entrant == null)) {
            throw new IllegalArgumentException("Entrants cannot contain null.");
        }
        entrants.sort(Comparator.comparingInt(Entrant::seed));
        Set<UUID> playerIds = new HashSet<>();
        Set<Integer> seeds = new HashSet<>();
        for (Entrant entrant : entrants) {
            if (!playerIds.add(entrant.playerId())) throw new IllegalArgumentException("A player may enter only once.");
            if (!seeds.add(entrant.seed())) throw new IllegalArgumentException("Seeds must be unique.");
        }

        int bracketSize = 1;
        while (bracketSize < entrants.size()) bracketSize <<= 1;
        int byes = bracketSize - entrants.size();
        List<Match> matches = new ArrayList<>(bracketSize / 2);
        int matchNumber = 1;

        for (int i = 0; i < byes; i++) {
            Entrant entrant = entrants.get(i);
            matches.add(new Match(matchNumber++, entrant, null, entrant.playerId()));
        }

        int low = byes;
        int high = entrants.size() - 1;
        while (low < high) {
            matches.add(new Match(matchNumber++, entrants.get(low++), entrants.get(high--), null));
        }
        return List.copyOf(matches);
    }

    /** Returns a new round-one snapshot with one valid undecided match resolved. */
    public static List<Match> recordWinner(List<Match> round, int matchNumber, UUID winner) {
        if (round == null || winner == null) throw new IllegalArgumentException("Round and winner are required.");
        List<Match> updated = new ArrayList<>(round.size());
        boolean found = false;
        for (Match match : round) {
            if (match == null) throw new IllegalArgumentException("Round cannot contain null matches.");
            if (match.number() != matchNumber) {
                updated.add(match);
                continue;
            }
            found = true;
            if (match.isBye()) throw new IllegalStateException("A bye is already resolved.");
            if (match.isComplete()) throw new IllegalStateException("This match already has a winner.");
            if (!winner.equals(match.first().playerId()) && !winner.equals(match.second().playerId())) {
                throw new IllegalArgumentException("Winner is not an entrant in this match.");
            }
            updated.add(new Match(match.number(), match.first(), match.second(), winner));
        }
        if (!found) throw new IllegalArgumentException("Unknown match number.");
        return List.copyOf(updated);
    }

    /**
     * Builds the next round after every match is resolved. Opposing bracket halves
     * are paired from the outside inward, keeping the top opening seeds apart.
     */
    public static List<Match> nextRound(List<Match> completedRound) {
        List<UUID> winners = roundWinners(completedRound);
        if (winners.size() < 2 || (winners.size() & 1) != 0) {
            throw new IllegalStateException("A completed round must have at least two paired winners to advance.");
        }
        java.util.Map<UUID, Entrant> entrants = new java.util.HashMap<>();
        for (Match match : completedRound) {
            entrants.put(match.first().playerId(), match.first());
            if (match.second() != null) entrants.put(match.second().playerId(), match.second());
        }
        List<Match> next = new ArrayList<>(winners.size() / 2);
        int low = 0;
        int high = winners.size() - 1;
        int number = 1;
        while (low < high) {
            Entrant first = entrants.get(winners.get(low++));
            Entrant second = entrants.get(winners.get(high--));
            if (first == null || second == null) {
                throw new IllegalStateException("A round winner is missing its entrant record.");
            }
            next.add(new Match(number++, first, second, null));
        }
        return List.copyOf(next);
    }

    /** Returns winners in match order only after every match in the round is resolved. */
    public static List<UUID> roundWinners(List<Match> round) {
        if (round == null || round.isEmpty()) throw new IllegalArgumentException("A non-empty round is required.");
        List<Match> ordered = new ArrayList<>(round);
        ordered.sort(Comparator.comparingInt(Match::number));
        List<UUID> winners = new ArrayList<>(ordered.size());
        for (Match match : ordered) {
            if (match == null || !match.isComplete()) {
                throw new IllegalStateException("Every match must be resolved before advancing the round.");
            }
            winners.add(match.winner());
        }
        return List.copyOf(winners);
    }
}
