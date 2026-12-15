package com.platinum.core.sleeve;

import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class SleeveRegistryTest {

    @Test
    void reservesExactlyFiveCanonNeutralIdsWithoutInventingDefinitions() {
        SleeveRegistry registry = new SleeveRegistry();

        assertEquals(5, registry.reservedIds().size());
        assertTrue(registry.definitions().isEmpty());
    }

    @Test
    void registersOnlyOneOfTheFiveCanonicalSleeveIds() {
        SleeveRegistry registry = new SleeveRegistry();
        SleeveDefinition definition = new SleeveDefinition(
                SleeveIds.SLEEVE_1, "Canon-approved name", "Approved description",
                Map.of("movement.speed", 0.1D), Set.of("sleeve.approved_power"), true);

        registry.register(definition);

        assertEquals(definition, registry.find(SleeveIds.SLEEVE_1).orElseThrow());
        assertThrows(IllegalArgumentException.class, () -> registry.register(definition));
        assertThrows(IllegalArgumentException.class, () -> new SleeveDefinition(
                new com.platinum.core.content.ContentId("the5sleeves", "extra_sleeve"),
                "Not one of five", "", Map.of(), Set.of(), true));
    }

    @Test
    void rejectsNonFinitePassiveModifiers() {
        assertThrows(IllegalArgumentException.class, () -> new SleeveDefinition(
                SleeveIds.SLEEVE_1, "Test Sleeve", "", Map.of("movement.speed", Double.NaN), Set.of(), true));
    }
}
