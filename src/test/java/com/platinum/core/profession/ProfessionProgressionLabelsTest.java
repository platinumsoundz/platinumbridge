package com.platinum.core.profession;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ProfessionProgressionLabelsTest {
    @Test
    void everyDefaultProfessionHasAnHonestPlayerFacingActivity() {
        for (String id : ProfessionProgressionService.DEFAULT_PROFESSIONS) {
            assertTrue(ProfessionProgressionLabels.isKnown(id), id);
            assertFalse(ProfessionProgressionLabels.displayName(id).isBlank(), id);
            assertFalse(ProfessionProgressionLabels.activity(id).isBlank(), id);
        }
    }

    @Test
    void unknownProfessionDoesNotPretendToHaveARegisteredRewardLoop() {
        assertFalse(ProfessionProgressionLabels.isKnown("future_job"));
        assertEquals("Future job", ProfessionProgressionLabels.displayName("future_job"));
        assertEquals("No player-facing activity description is registered yet.",
                ProfessionProgressionLabels.activity("future_job"));
    }
}
