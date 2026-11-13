package com.platinum.core.setup;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class ServerPresetCatalogTest {
    private static final Set<String> REGISTERED_MODULES = Set.of(
            "profiles", "abilities", "combat", "content", "items", "equipment-mastery", "platform", "ui",
            "mob-profiles", "mob-behaviours", "audit", "economy", "shop", "skills", "character-build",
            "professions", "hud", "admin", "sleeves", "placeholders", "progression-gameplay", "survival",
            "movement-abilities", "aerial-traversal", "forge", "trade", "spawn-village", "community",
            "properties", "quests", "marketplace", "adventure", "population", "vehicles", "explorer"
    );

    @Test
    void everyProfileHasOneImmutableDefinition() {
        assertEquals(ServerSetupProfile.values().length, ServerPresetCatalog.all().size());
        for (ServerSetupProfile profile : ServerSetupProfile.values()) {
            assertSame(profile, ServerPresetCatalog.forProfile(profile).profile());
        }
        assertThrows(UnsupportedOperationException.class,
                () -> ServerPresetCatalog.all().clear());
    }

    @Test
    void recommendationsOnlyReferenceRegisteredModulesAndDoNotEnableHeldOrGatedFamilies() {
        for (ServerPresetCatalog.Definition definition : ServerPresetCatalog.all().values()) {
            assertTrue(REGISTERED_MODULES.containsAll(definition.recommendedModules()));
            assertFalse(definition.recommendedModules().contains("sleeves"));
            assertFalse(definition.recommendedModules().contains("trade"));
            assertFalse(definition.recommendedModules().contains("vehicles"));
        }
    }

    @Test
    void customProfileMakesNoAutomaticModuleRecommendations() {
        assertTrue(ServerPresetCatalog.forProfile(ServerSetupProfile.CUSTOM).recommendedModules().isEmpty());
        assertTrue(ServerPresetCatalog.forProfile(ServerSetupProfile.CUSTOM).isPreviewOnly());
    }
}
