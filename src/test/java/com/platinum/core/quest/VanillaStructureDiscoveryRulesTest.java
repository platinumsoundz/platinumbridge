package com.platinum.core.quest;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class VanillaStructureDiscoveryRulesTest {

    @Test
    void mapsOnlyKnownVanillaLandmarkAdvancements() {
        assertEquals("nether_fortress",
                VanillaStructureDiscoveryRules.landmarkId("minecraft:nether/find_fortress"));
        assertEquals("bastion_remnant",
                VanillaStructureDiscoveryRules.landmarkId("minecraft:nether/loot_bastion"));
        assertEquals("end_city",
                VanillaStructureDiscoveryRules.landmarkId("minecraft:end/elytra"));
        assertEquals("end_gateway",
                VanillaStructureDiscoveryRules.landmarkId("minecraft:end/enter_end_gateway"));
        assertEquals("stronghold",
                VanillaStructureDiscoveryRules.landmarkId("minecraft:story/follow_ender_eye"));
    }

    @Test
    void rejectsUnknownCustomAndMalformedAdvancements() {
        assertNull(VanillaStructureDiscoveryRules.landmarkId(null));
        assertNull(VanillaStructureDiscoveryRules.landmarkId("minecraft:adventure/kill_a_mob"));
        assertNull(VanillaStructureDiscoveryRules.landmarkId("example:nether/find_fortress"));
        assertNull(VanillaStructureDiscoveryRules.landmarkId("not-a-key"));
    }

    @Test
    void normalizesWhitespaceAndCaseWithoutChangingStableIds() {
        assertEquals("end_city",
                VanillaStructureDiscoveryRules.landmarkId(" MINECRAFT:END/ELYTRA "));
    }
}
