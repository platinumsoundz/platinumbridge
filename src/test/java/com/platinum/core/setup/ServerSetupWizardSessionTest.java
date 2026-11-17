package com.platinum.core.setup;

import com.platinum.core.spawn.SpawnMode;
import com.platinum.core.spawn.SpawnRespawnMode;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ServerSetupWizardSessionTest {
    private static final long NOW = 1_800_000_000_000L;

    @Test
    void wizardRequiresEachStepInOrderAndProducesOnlyACompleteDraft() {
        UUID owner = UUID.randomUUID();
        var started = ServerSetupWizardSession.start(owner, NOW);
        assertEquals(ServerSetupWizardSession.Step.PROFILE, started.step());
        assertFalse(started.isReadyForPreview());
        assertThrows(IllegalStateException.class,
                () -> started.chooseSpawnMode(SpawnMode.CUSTOM, NOW + 1));

        var session = started.chooseProfile(ServerSetupProfile.SURVIVAL, NOW + 1);
        assertEquals(ServerSetupWizardSession.Step.SPAWN_MODE, session.step());
        session = session.chooseSpawnMode(SpawnMode.CUSTOM, NOW + 2);
        assertEquals(ServerSetupWizardSession.Step.RESPAWN_MODE, session.step());
        session = session.chooseRespawnMode(SpawnRespawnMode.WORLD_DEFAULT, NOW + 3);
        assertEquals(ServerSetupWizardSession.Step.QUESTIONNAIRE, session.step());
        for (ServerSetupQuestionnaire.Question question : ServerSetupQuestionnaire.questions()) {
            session = session.answer(question.id(), question.options().keySet().iterator().next(), NOW + 4);
        }
        assertEquals(ServerSetupWizardSession.Step.READY_FOR_PREVIEW, session.step());
        assertTrue(session.isReadyForPreview());
        assertEquals(ServerSetupProfile.SURVIVAL, session.profile());
        assertEquals(SpawnMode.CUSTOM, session.spawnMode());
        assertEquals(SpawnRespawnMode.WORLD_DEFAULT, session.respawnMode());
    }

    @Test
    void wizardIsBoundToItsOwnerAndCannotBeUsedAfterExpiry() {
        UUID owner = UUID.randomUUID();
        var session = ServerSetupWizardSession.start(owner, NOW);
        assertThrows(SecurityException.class, () -> session.requireOwner(UUID.randomUUID()));
        assertThrows(IllegalStateException.class,
                () -> session.chooseProfile(ServerSetupProfile.RPG, NOW + ServerSetupWizardSession.MAX_AGE_MILLIS + 1));
        assertTrue(session.isExpired(NOW + ServerSetupWizardSession.MAX_AGE_MILLIS + 1));
    }

    @Test
    void sessionRejectsInvalidOrderingTimestampsAndIncompleteReadyState() {
        UUID owner = UUID.randomUUID();
        assertThrows(IllegalArgumentException.class, () -> new ServerSetupWizardSession(
                owner, null, null, null, ServerSetupWizardSession.Step.READY_FOR_PREVIEW, NOW, NOW));
        assertThrows(IllegalArgumentException.class, () -> new ServerSetupWizardSession(
                owner, null, null, null, ServerSetupWizardSession.Step.PROFILE, NOW + 1, NOW));
        assertThrows(IllegalArgumentException.class, () -> new ServerSetupWizardSession(
                owner, null, null, null, ServerSetupWizardSession.Step.PROFILE,
                NOW, NOW + ServerSetupWizardSession.MAX_AGE_MILLIS + 1));
    }
}
