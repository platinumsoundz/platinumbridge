package com.platinum.core.setup;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ServerSetupProfileTest {
    @Test
    void recognizesSupportedProfilesAndFriendlyAliases() {
        assertEquals(ServerSetupProfile.SURVIVAL, ServerSetupProfile.fromInput("survival"));
        assertEquals(ServerSetupProfile.RPG, ServerSetupProfile.fromInput("RPG"));
        assertEquals(ServerSetupProfile.TOWN_COMMUNITY, ServerSetupProfile.fromInput("town"));
        assertEquals(ServerSetupProfile.TOWN_COMMUNITY, ServerSetupProfile.fromInput("Town & Community"));
        assertEquals(ServerSetupProfile.TOWN_COMMUNITY, ServerSetupProfile.fromInput("town-community"));
        assertEquals(ServerSetupProfile.MINIGAMES, ServerSetupProfile.fromInput("mini-games"));
        assertEquals(ServerSetupProfile.MINIGAMES, ServerSetupProfile.fromInput("mini games"));
        assertEquals(ServerSetupProfile.CUSTOM, ServerSetupProfile.fromInput("custom"));
    }

    @Test
    void recognizesOnlySupportedProfileAliases() {
        assertTrue(ServerSetupProfile.isRecognizedInput("mini-games"));
        assertTrue(ServerSetupProfile.isRecognizedInput("Town & Community"));
        assertTrue(ServerSetupProfile.isRecognizedInput("custom"));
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
        assertEquals("Custom", ServerSetupProfile.CUSTOM.displayName());
    }
}
