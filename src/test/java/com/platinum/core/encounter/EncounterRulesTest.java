package com.platinum.core.encounter;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class EncounterRulesTest {
    @Test void onlyInterruptedHordesMayResumeAfterRestart() {
        assertTrue(EncounterRules.mayResume(EncounterDirector.Type.HORDE, EncounterDirector.State.INTERRUPTED));
        assertFalse(EncounterRules.mayResume(EncounterDirector.Type.BOSS, EncounterDirector.State.INTERRUPTED));
        assertFalse(EncounterRules.mayResume(EncounterDirector.Type.HORDE, EncounterDirector.State.COMPLETED));
    }

    @Test void rejectsInvalidAndCapsDamage() {
        assertEquals(0.0D, EncounterRules.acceptedDamage(Double.NaN));
        assertEquals(0.0D, EncounterRules.acceptedDamage(-1.0D));
        assertEquals(EncounterRules.MAXIMUM_DAMAGE_PER_HIT,
                EncounterRules.acceptedDamage(2_000_000.0D));
        assertEquals(50.0D, EncounterRules.acceptedDamage(50.0D));
    }

    @Test void capsParticipantsWithoutBlockingExistingContributors() {
        assertTrue(EncounterRules.mayAddParticipant(100, true));
        assertFalse(EncounterRules.mayAddParticipant(100, false));
        assertTrue(EncounterRules.mayAddParticipant(99, false));
    }

    @Test void enforcesTelegraphCooldown() {
        assertTrue(EncounterRules.telegraphReady(20_000, 0, 8_000));
        assertFalse(EncounterRules.telegraphReady(25_000, 20_000, 8_000));
        assertTrue(EncounterRules.telegraphReady(28_000, 20_000, 8_000));
    }
}
