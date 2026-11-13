package com.platinum.core.population;

import java.util.HashSet;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

/**
 * Immutable faction relationship policy shared by population NPCs, guards,
 * companions and future faction/settlement systems.
 *
 * <p>Unknown cross-faction relationships are neutral by default. Hostility
 * must be explicitly configured; a missing relationship never grants attack
 * permission.</p>
 */
public final class PopulationFactionRelations {
    public enum Relation { FRIENDLY, NEUTRAL, HOSTILE }

    private final Set<Pair> friendly;
    private final Set<Pair> hostile;

    public PopulationFactionRelations(Set<Pair> friendly, Set<Pair> hostile) {
        Objects.requireNonNull(friendly, "friendly");
        Objects.requireNonNull(hostile, "hostile");
        Set<Pair> friendlyCopy = Set.copyOf(friendly);
        Set<Pair> hostileCopy = Set.copyOf(hostile);
        for (Pair pair : friendlyCopy) {
            if (hostileCopy.contains(pair)) {
                throw new IllegalArgumentException("A faction pair cannot be both friendly and hostile.");
            }
        }
        this.friendly = friendlyCopy;
        this.hostile = hostileCopy;
    }

    public static PopulationFactionRelations neutralByDefault() {
        return new PopulationFactionRelations(Set.of(), Set.of());
    }

    public Relation relation(String sourceFaction, String targetFaction) {
        String source = validateFaction(sourceFaction);
        String target = validateFaction(targetFaction);
        if (source.equals(target)) return Relation.FRIENDLY;
        Pair pair = Pair.of(source, target);
        if (hostile.contains(pair)) return Relation.HOSTILE;
        if (friendly.contains(pair)) return Relation.FRIENDLY;
        return Relation.NEUTRAL;
    }

    public boolean mayAttack(String sourceFaction, String targetFaction) {
        return relation(sourceFaction, targetFaction) == Relation.HOSTILE;
    }

    public boolean shouldAssist(String sourceFaction, String targetFaction) {
        return relation(sourceFaction, targetFaction) == Relation.FRIENDLY;
    }

    public Set<Pair> friendlyPairs() { return friendly; }
    public Set<Pair> hostilePairs() { return hostile; }

    private static String validateFaction(String value) {
        if (value == null || !value.matches("[a-z0-9][a-z0-9._/-]{0,63}")
                || value.contains("..") || value.endsWith("/")) {
            throw new IllegalArgumentException("Faction ID must be a stable lowercase identifier.");
        }
        return value;
    }

    /** Pair order is canonical, so relationships are symmetric. */
    public record Pair(String first, String second) {
        public Pair {
            first = validateFaction(first);
            second = validateFaction(second);
            if (first.equals(second)) {
                throw new IllegalArgumentException("A faction does not need a relationship with itself.");
            }
            if (first.compareTo(second) > 0) {
                String swap = first;
                first = second;
                second = swap;
            }
        }

        public static Pair of(String first, String second) {
            return new Pair(first.toLowerCase(Locale.ROOT), second.toLowerCase(Locale.ROOT));
        }
    }
}
