package com.platinum.core.item;

import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class ItemRarityRulesTest {
    @Test
    void resolvesHighestRecognisedRarityTag() {
        assertEquals(1.0D, ItemRarityRules.rarityMultiplier(Set.of("item", "common")));
        assertEquals(1.04D, ItemRarityRules.rarityMultiplier(Set.of("rare", "weapon")));
        assertEquals(1.08D, ItemRarityRules.rarityMultiplier(Set.of("rarity.epic", "legendary")));
    }

    @Test
    void clampsOptionalContentAttributes() {
        assertEquals(1.0D, ItemRarityRules.attributeMultiplier(Map.of(), "mastery.damage_multiplier"));
        assertEquals(1.25D, ItemRarityRules.attributeMultiplier(
                Map.of("mastery.damage_multiplier", 2.0D), "mastery.damage_multiplier"));
        assertEquals(0.75D, ItemRarityRules.attributeMultiplier(
                Map.of("mastery.damage_multiplier", 0.1D), "mastery.damage_multiplier"));
    }

    @Test
    void combinesRarityAttributesAndMobRankWithinHardBounds() {
        double combined = ItemRarityRules.combinedMultiplier(
                Set.of("mythic"), Map.of("mastery.damage_multiplier", 1.25D),
                "mastery.damage_multiplier", "boss");
        assertEquals(1.25D, combined);
        assertEquals(1.0D, ItemRarityRules.combinedMultiplier(
                Set.of(), Map.of(), "mastery.damage_multiplier", "common"));
    }
}
