package com.platinum.core.setup;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ServerSetupProfileTest {
    @Test
    void recognizesSupportedProfilesAndFriendlyAliases() {
        assertEquals(ServerSetupProfile.SURVIVAL, ServerSetupProfile.fromInput("survival"));
        assertEquals(ServerSetupProfile.SURVIVAL, ServerSetupProfile.fromInput("SMP"));
        assertTrue(ServerSetupProfile.isRecognizedInput("SMP"));
        assertEquals(ServerSetupProfile.RPG, ServerSetupProfile.fromInput("RPG"));
        assertEquals(ServerSetupProfile.TOWN_COMMUNITY, ServerSetupProfile.fromInput("town"));
        assertEquals(ServerSetupProfile.TOWN_COMMUNITY, ServerSetupProfile.fromInput("Town & Community"));
        assertEquals(ServerSetupProfile.TOWN_COMMUNITY, ServerSetupProfile.fromInput("town-community"));
        assertEquals(ServerSetupProfile.MINIGAMES, ServerSetupProfile.fromInput("mini-games"));
        assertEquals(ServerSetupProfile.MINIGAMES, ServerSetupProfile.fromInput("mini games"));
        assertEquals(ServerSetupProfile.HARDCORE, ServerSetupProfile.fromInput("hardcore"));
        assertEquals(ServerSetupProfile.PRISON, ServerSetupProfile.fromInput("prison"));
        assertEquals(ServerSetupProfile.SKYBLOCK, ServerSetupProfile.fromInput("skyblock"));
        assertEquals(ServerSetupProfile.SKYBLOCK, ServerSetupProfile.fromInput("OneBlock"));
        assertEquals(ServerSetupProfile.CREATIVE, ServerSetupProfile.fromInput("creative"));
        assertEquals(ServerSetupProfile.CUSTOM, ServerSetupProfile.fromInput("custom"));
    }

    @Test
    void recognizesOnlySupportedProfileAliases() {
        assertTrue(ServerSetupProfile.isRecognizedInput("mini-games"));
        assertTrue(ServerSetupProfile.isRecognizedInput("Town & Community"));
        assertTrue(ServerSetupProfile.isRecognizedInput("custom"));
        assertTrue(ServerSetupProfile.isRecognizedInput("hardcore"));
        assertTrue(ServerSetupProfile.isRecognizedInput("prison"));
        assertTrue(ServerSetupProfile.isRecognizedInput("skyblock"));
        assertTrue(ServerSetupProfile.isRecognizedInput("one-block"));
        assertTrue(ServerSetupProfile.isRecognizedInput("creative"));
        assertFalse(ServerSetupProfile.isRecognizedInput("survial"));
        assertFalse(ServerSetupProfile.isRecognizedInput(null));
        assertFalse(ServerSetupProfile.isRecognizedInput(" "));
    }

    @Test
    void unknownOrMissingInputFailsBackToNonMutatingCustomProfile() {
        assertEquals(ServerSetupProfile.CUSTOM, ServerSetupProfile.fromInput(null));
        assertEquals(ServerSetupProfile.CUSTOM, ServerSetupProfile.fromInput(""));
        assertEquals(ServerSetupProfile.CUSTOM, ServerSetupProfile.fromInput("unrecognized"));
        for (ServerSetupProfile profile : ServerSetupProfile.values()) {
            assertTrue(profile.isPreviewOnly());
        }
    }

    @Test
    void displayNamesAreStableAndHumanReadable() {
        assertEquals("Survival", ServerSetupProfile.SURVIVAL.displayName());
        assertEquals("RPG", ServerSetupProfile.RPG.displayName());
        assertEquals("Town & Community", ServerSetupProfile.TOWN_COMMUNITY.displayName());
        assertEquals("Minigames", ServerSetupProfile.MINIGAMES.displayName());
        assertEquals("Hardcore", ServerSetupProfile.HARDCORE.displayName());
        assertEquals("Prison", ServerSetupProfile.PRISON.displayName());
        assertEquals("Skyblock / OneBlock", ServerSetupProfile.SKYBLOCK.displayName());
        assertEquals("Creative", ServerSetupProfile.CREATIVE.displayName());
        assertEquals("Custom", ServerSetupProfile.CUSTOM.displayName());
    }
}
