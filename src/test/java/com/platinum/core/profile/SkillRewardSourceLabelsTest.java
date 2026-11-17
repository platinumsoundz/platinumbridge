package com.platinum.core.profile;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class SkillRewardSourceLabelsTest {
    @Test
    void everySupportedRewardSourceHasAPlayerReadableDescription() {
        Set<String> supported = Set.of(
                "projectile.hit", "mob-kill.hostile", "boss.contribution", "damage.defended",
                "block-break.farming", "block-break.foraging", "block-break.mining",
                "fishing.catch", "block-break.excavation", "movement.milestone",
                "potion.brew", "potion.throw", "potion.consume", "item.enchant");

        for (String source : supported) {
            assertTrue(SkillRewardSourceLabels.isKnown(source), source);
            String description = SkillRewardSourceLabels.describe(source);
            assertFalse(description.isBlank(), source);
            assertFalse(description.contains("."), source);
        }
    }

    @Test
    void unknownAndMissingSourcesRemainExplicit() {
        assertEquals("Unspecified reward source", SkillRewardSourceLabels.describe(" "));
        assertEquals("Unspecified reward source", SkillRewardSourceLabels.describe(null));
        assertEquals("Unrecognised reward source (future.source)",
                SkillRewardSourceLabels.describe(" Future.Source "));
        assertFalse(SkillRewardSourceLabels.isKnown("future.source"));
    }
}
