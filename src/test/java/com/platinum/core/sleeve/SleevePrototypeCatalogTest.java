package com.platinum.core.sleeve;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SleevePrototypeCatalogTest {

    @Test
    void registersFiveInertNonCanonPlaceholders() {
        SleeveRegistry registry = new SleeveRegistry();

        SleevePrototypeCatalog.register(registry);

        assertEquals(5, registry.definitions().size());
        assertTrue(registry.definitions().stream().noneMatch(SleeveDefinition::canonApproved));
        assertTrue(registry.definitions().stream().allMatch(definition ->
                definition.passiveModifiers().isEmpty() && definition.activeAbilityIds().isEmpty()));
    }
}
