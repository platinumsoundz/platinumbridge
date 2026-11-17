package com.platinum.core.setup;

import com.platinum.core.spawn.SpawnMode;
import com.platinum.core.spawn.SpawnRespawnMode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ServerSetupWizardSessionStoreTest {
    @TempDir
    Path temporaryDirectory;

    private ServerSetupWizardSession readySession() {
        long now = 1_800_000_000_000L;
        ServerSetupWizardSession session = ServerSetupWizardSession.start(UUID.randomUUID(), now)
                .chooseProfile(ServerSetupProfile.SURVIVAL, now + 1)
                .chooseSpawnMode(SpawnMode.WORLD_SPAWN, now + 2)
                .chooseRespawnMode(SpawnRespawnMode.WORLD_DEFAULT, now + 3);
        long updated = now + 4;
        for (ServerSetupQuestionnaire.Question question : ServerSetupQuestionnaire.questions()) {
            String option = question.options().keySet().iterator().next();
            session = session.answer(question.id(), option, updated++);
        }
        return session;
    }

    @Test
    void missingStoreLoadsAsEmpty() throws IOException {
        ServerSetupWizardSessionStore store = new ServerSetupWizardSessionStore(
                temporaryDirectory.resolve("setup-wizard.session"));
        assertTrue(store.load().isEmpty());
    }

    @Test
    void savesAndReloadsCompleteQuestionnaire() throws IOException {
        ServerSetupWizardSessionStore store = new ServerSetupWizardSessionStore(
                temporaryDirectory.resolve("setup-wizard.session"));
        ServerSetupWizardSession expected = readySession();

        store.save(expected);

        assertEquals(expected, store.load().orElseThrow());
        assertTrue(store.load().orElseThrow().isReadyForPreview());
    }

    @Test
    void savesAndReloadsPartialDraftForResume() throws IOException {
        ServerSetupWizardSessionStore store = new ServerSetupWizardSessionStore(
                temporaryDirectory.resolve("setup-wizard.session"));
        long now = 1_800_000_000_000L;
        ServerSetupWizardSession expected = ServerSetupWizardSession.start(UUID.randomUUID(), now)
                .chooseProfile(ServerSetupProfile.RPG, now + 1)
                .chooseSpawnMode(SpawnMode.VILLAGE_HUB, now + 2);

        store.save(expected);

        assertEquals(expected, store.load().orElseThrow());
        assertEquals(ServerSetupWizardSession.Step.RESPAWN_MODE,
                store.load().orElseThrow().step());
    }

    @Test
    void clearRemovesSavedDraft() throws IOException {
        ServerSetupWizardSessionStore store = new ServerSetupWizardSessionStore(
                temporaryDirectory.resolve("setup-wizard.session"));
        store.save(readySession());

        store.clear();

        assertTrue(store.load().isEmpty());
    }

    @Test
    void testModeWizardDraftIsSeparatedFromLiveAndOtherSessions() throws IOException {
        UUID firstSession = UUID.fromString("a3e0c22d-0f75-4f13-9a10-4a2d5c8f9e10");
        UUID secondSession = UUID.fromString("b4f1d33e-1a86-4f24-8b21-5b3e6d9fa011");
        var firstScope = TestModeStorageScope.test(firstSession);
        var secondScope = TestModeStorageScope.test(secondSession);
        ServerSetupWizardSessionStore live = new ServerSetupWizardSessionStore(
                temporaryDirectory.resolve("setup-wizard.session"));
        ServerSetupWizardSessionStore first = new ServerSetupWizardSessionStore(
                temporaryDirectory, firstScope);
        ServerSetupWizardSessionStore second = new ServerSetupWizardSessionStore(
                temporaryDirectory, secondScope);
        ServerSetupWizardSession draft = ServerSetupWizardSession.start(
                UUID.fromString("c5a2e44f-2b97-4035-9c32-6c4f7e0ab122"), 1_800_000_000_000L);

        first.save(draft);

        assertEquals(temporaryDirectory.resolve("setup-wizard.session"), live.file());
        assertEquals(temporaryDirectory.resolve("test-" + firstSession).resolve("setup-wizard.session"),
                first.file());
        assertEquals(firstScope, first.storageScope());
        assertTrue(live.load().isEmpty());
        assertTrue(second.load().isEmpty());
        assertEquals(draft, first.load().orElseThrow());
    }

    @Test
    void malformedStoreFailsClosed() throws IOException {
        Path file = temporaryDirectory.resolve("broken.session");
        Files.write(file, new byte[] {1, 2, 3, 4});
        assertThrows(IOException.class, () -> new ServerSetupWizardSessionStore(file).load());
    }

    @Test
    void symbolicLinkStoreIsRejectedWhenSupported() throws IOException {
        Path target = temporaryDirectory.resolve("target.session");
        Path link = temporaryDirectory.resolve("linked.session");
        Files.write(target, new byte[] {1});
        try {
            Files.createSymbolicLink(link, target.getFileName());
        } catch (UnsupportedOperationException | SecurityException | IOException unavailable) {
            return;
        }

        ServerSetupWizardSessionStore store = new ServerSetupWizardSessionStore(link);
        assertThrows(IOException.class, store::load);
        assertThrows(IOException.class, () -> store.save(readySession()));
        assertThrows(IOException.class, store::clear);
    }

    @Test
    void rejectsUnexpectedTrailingBytes() throws IOException {
        Path file = temporaryDirectory.resolve("trailing.session");
        ServerSetupWizardSessionStore store = new ServerSetupWizardSessionStore(file);
        store.save(readySession());
        Files.write(file, new byte[] {99}, java.nio.file.StandardOpenOption.APPEND);

        assertThrows(IOException.class, store::load);
    }
}
