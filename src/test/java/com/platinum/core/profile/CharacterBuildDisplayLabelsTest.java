package com.platinum.core.profile;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CharacterBuildDisplayLabelsTest {
    @Test
    void everyDefaultBuildNodeAndSpecialisationHasAReadableName() {
        CharacterBuildCatalog catalog = CharacterBuildCatalog.defaults();
        for (String id : catalog.nodes().keySet()) {
            assertFalse(CharacterBuildDisplayLabels.nodeName(id).contains("_"), id);
            assertFalse(CharacterBuildDisplayLabels.nodeName(id).isBlank(), id);
        }
        for (String id : catalog.specialisations().keySet()) {
            assertFalse(CharacterBuildDisplayLabels.specialisationName(id).contains("_"), id);
            assertFalse(CharacterBuildDisplayLabels.specialisationName(id).isBlank(), id);
        }
    }

    @Test
    void knownAttributesAndCustomIdsUseReadableLabels() {
        assertEquals("Mining Speed", CharacterBuildDisplayLabels.attributeName("mining_speed"));
        assertEquals("Gathering Yield", CharacterBuildDisplayLabels.attributeName("gathering_yield"));
        assertEquals("Custom Path", CharacterBuildDisplayLabels.nodeName("custom_path"));
        assertEquals("Unknown", CharacterBuildDisplayLabels.specialisationName(" "));
    }
}
