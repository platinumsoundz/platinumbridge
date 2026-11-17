package com.platinum.core.profile;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class SkillRewardSourceLabelsTest {
    @Test
    void everySupportedRewardSourceHasAPlayerReadableDescription() {
        Set<String> supported = SkillProgressionService.DEFAULT_SKILLS.stream()
                .map(skill -> SkillDefinition.defaults(skill, 50L, 25L, 10_000))
                .flatMap(definition -> definition.rewardSourceIds().stream())
                .collect(java.util.stream.Collectors.toSet());

        assertFalse(supported.isEmpty());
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
