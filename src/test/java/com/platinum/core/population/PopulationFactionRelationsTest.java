package com.platinum.core.population;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class PopulationFactionRelationsTest {
    @Test
    void sameFactionIsFriendlyAndUnknownFactionIsNeutral() {
        var relations = PopulationFactionRelations.neutralByDefault();
        assertEquals(PopulationFactionRelations.Relation.FRIENDLY,
                relations.relation("settlement/one", "settlement/one"));
        assertEquals(PopulationFactionRelations.Relation.NEUTRAL,
                relations.relation("settlement/one", "raiders"));
        assertFalse(relations.mayAttack("settlement/one", "raiders"));
    }

    @Test
    void configuredRelationshipsAreSymmetric() {
        var relations = new PopulationFactionRelations(
                Set.of(PopulationFactionRelations.Pair.of("town", "traders")),
                Set.of(PopulationFactionRelations.Pair.of("town", "raiders")));
        assertTrue(relations.shouldAssist("town", "traders"));
        assertTrue(relations.shouldAssist("traders", "town"));
        assertTrue(relations.mayAttack("town", "raiders"));
        assertTrue(relations.mayAttack("raiders", "town"));
    }

    @Test
    void rejectsConflictingAndUnsafeFactionPairs() {
        var pair = PopulationFactionRelations.Pair.of("town", "raiders");
        assertThrows(IllegalArgumentException.class,
                () -> new PopulationFactionRelations(Set.of(pair), Set.of(pair)));
        assertThrows(IllegalArgumentException.class,
                () -> PopulationFactionRelations.Pair.of("town", "town"));
        assertThrows(IllegalArgumentException.class,
                () -> PopulationFactionRelations.Pair.of("town", "../admin"));
    }
}
