package com.platinum.core.mob;

import org.bukkit.entity.EntityType;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MobArchetypeRulesTest {
    @Test void classifiesRepresentativeHostiles() {
        assertEquals(MobArchetypeRules.Archetype.BRUISER, MobArchetypeRules.archetype(EntityType.ZOMBIE));
        assertEquals(MobArchetypeRules.Archetype.RANGED, MobArchetypeRules.archetype(EntityType.SKELETON));
        assertEquals(MobArchetypeRules.Archetype.BOSS, MobArchetypeRules.archetype(EntityType.WARDEN));
    }

    @Test void classifiesArmouredHumanoidHostilesForEquipmentTemplates() {
        assertEquals(MobArchetypeRules.Archetype.BRUISER,
                MobArchetypeRules.archetype(EntityType.WITHER_SKELETON));
        assertEquals(MobArchetypeRules.Archetype.BRUISER,
                MobArchetypeRules.archetype(EntityType.ZOMBIE_VILLAGER));
    }

    @Test void eliteTemplateSelectionIsStableAndBounded() {
        String first = MobArchetypeRules.eliteTemplate(EntityType.ZOMBIE, "elite", 1L, 2L);
        assertEquals(first, MobArchetypeRules.eliteTemplate(EntityType.ZOMBIE, "elite", 1L, 2L));
        assertNotEquals("none", first);
        assertEquals("none", MobArchetypeRules.eliteTemplate(EntityType.ZOMBIE, "common", 1L, 2L));
    }
}
