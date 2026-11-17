package com.platinum.core.setup;

import com.platinum.core.module.FeatureRegistry;
import com.platinum.core.module.ModuleState;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ServerPresetPreviewBuilderTest {
    private static final List<String> MODULES = List.of(
            "profiles", "abilities", "combat", "content", "items", "equipment-mastery", "platform", "ui",
            "mob-profiles", "mob-behaviours", "audit", "economy", "shop", "skills", "character-build",
            "professions", "hud", "admin", "sleeves", "placeholders", "progression-gameplay", "survival",
            "movement-abilities", "aerial-traversal", "forge", "trade", "spawn-village", "community",
            "properties", "quests", "marketplace", "adventure", "population", "vehicles", "explorer"
    );

    @Test
    void previewReportsRecommendationsAndOnlyProposesEnablingDisabledRecommendedModules() {
        Map<String, Boolean> configured = new LinkedHashMap<>();
        Map<String, ModuleState> states = new LinkedHashMap<>();
        MODULES.forEach(id -> {
            configured.put(id, true);
            states.put(id, ModuleState.ENABLED);
        });
        configured.put("forge", false);

        ServerPresetPreview preview = ServerPresetPreviewBuilder.build(
                ServerSetupProfile.RPG, configured, states,
                Map.of("forge", List.of("profiles", "economy")),
                Map.of(), "legacy", 2);

        assertTrue(preview.isPreviewOnly());
        assertTrue(preview.hasProposedModuleChanges());
        assertEquals(1, preview.proposedModuleChanges().size());
        assertEquals("forge", preview.proposedModuleChanges().getFirst().moduleId());
        assertEquals("legacy", preview.currentWorldFallback());
        assertEquals(2, preview.currentWorldAssignmentCount());
        assertTrue(preview.previewFingerprint().matches("[a-f0-9]{64}"));
    }

    @Test
    void dependencyAndCurrentFeatureStatesAreVisibleWithoutApplyingAnything() {
        Map<String, ModuleState> states = new LinkedHashMap<>();
        MODULES.forEach(id -> states.put(id, ModuleState.ENABLED));
        states.put("profiles", ModuleState.DISABLED);
        Map<String, Boolean> configured = new LinkedHashMap<>();
        MODULES.forEach(id -> configured.put(id, true));

        FeatureRegistry.Snapshot feature = new FeatureRegistry.Snapshot(
                "hud.thirst", "hud", FeatureRegistry.State.DISABLED,
                "Feature disabled by configuration.", List.of());

        ServerPresetPreview preview = ServerPresetPreviewBuilder.build(
                ServerSetupProfile.SURVIVAL, configured, states,
                Map.of("combat", List.of("profiles", "ui")),
                Map.of("hud.thirst", feature), "legacy", 0);

        var combat = preview.moduleRecommendations().stream()
                .filter(item -> item.moduleId().equals("combat")).findFirst().orElseThrow();
        assertEquals(List.of("profiles"), combat.unavailableDependencies());
        assertEquals(FeatureRegistry.State.DISABLED, preview.currentFeatureStates().getFirst().state());
        assertFalse(preview.hasProposedModuleChanges());
        assertTrue(preview.featureNotes().stream().anyMatch(note -> note.contains("feature")));
        assertTrue(preview.worldOwnershipAssumptions().stream().anyMatch(note -> note.contains("unchanged")));
    }

    @Test
    void unknownRecommendedModuleAndNegativeWorldAssignmentCountAreRejected() {
        Map<String, ModuleState> states = Map.of("profiles", ModuleState.ENABLED);
        assertThrows(IllegalArgumentException.class, () -> ServerPresetPreviewBuilder.build(
                ServerSetupProfile.SURVIVAL, Map.of(), states, Map.of(), Map.of(), "legacy", 0));
        assertThrows(IllegalArgumentException.class, () -> ServerPresetPreviewBuilder.build(
                ServerSetupProfile.CUSTOM, Map.of(), Map.of(), Map.of(), Map.of(), "legacy", -1));
    }
}
