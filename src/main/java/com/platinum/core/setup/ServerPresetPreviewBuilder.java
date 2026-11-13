package com.platinum.core.setup;

import com.platinum.core.module.FeatureRegistry;
import com.platinum.core.module.ModuleState;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Builds a read-only preset preview from captured runtime/configuration state. */
public final class ServerPresetPreviewBuilder {
    private ServerPresetPreviewBuilder() {
    }

    public static ServerPresetPreview build(
            ServerSetupProfile profile,
            Map<String, Boolean> currentModuleSettings,
            Map<String, ModuleState> moduleStates,
            Map<String, List<String>> moduleDependencies,
            Map<String, FeatureRegistry.Snapshot> featureSnapshots,
            String currentWorldFallback,
            int currentWorldAssignmentCount) {
        Objects.requireNonNull(profile, "profile");
        Objects.requireNonNull(currentModuleSettings, "currentModuleSettings");
        Objects.requireNonNull(moduleStates, "moduleStates");
        Objects.requireNonNull(moduleDependencies, "moduleDependencies");
        Objects.requireNonNull(featureSnapshots, "featureSnapshots");
        if (currentWorldAssignmentCount < 0) {
            throw new IllegalArgumentException("currentWorldAssignmentCount cannot be negative");
        }

        ServerPresetCatalog.Definition definition = ServerPresetCatalog.forProfile(profile);
        List<String> recommendedIds = new ArrayList<>(definition.recommendedModules());
        recommendedIds.sort(Comparator.naturalOrder());

        List<ServerPresetPreview.ModuleRecommendation> recommendations = new ArrayList<>();
        List<ServerPresetPreview.ModuleChange> changes = new ArrayList<>();
        for (String moduleId : recommendedIds) {
            ModuleState runtimeState = moduleStates.get(moduleId);
            if (runtimeState == null) {
                throw new IllegalArgumentException("Preset recommends an unregistered module: " + moduleId);
            }
            boolean currentEnabled = currentModuleSettings.getOrDefault(moduleId, true);
            List<String> required = List.copyOf(moduleDependencies.getOrDefault(moduleId, List.of()));
            List<String> unavailable = required.stream()
                    .filter(dependency -> moduleStates.get(dependency) != ModuleState.ENABLED)
                    .sorted().toList();
            List<String> dependants = moduleDependencies.entrySet().stream()
                    .filter(entry -> entry.getValue().contains(moduleId))
                    .map(Map.Entry::getKey).sorted().toList();

            recommendations.add(new ServerPresetPreview.ModuleRecommendation(
                    moduleId, currentEnabled, true, runtimeState, required, unavailable, dependants));
            if (!currentEnabled) {
                changes.add(new ServerPresetPreview.ModuleChange(
                        moduleId, false, true,
                        "Recommended for " + profile.displayName()
                                + "; this is a preview only and requires separate owner review before any future apply."));
            }
        }

        List<ServerPresetPreview.FeatureStatus> featureStates = featureSnapshots.values().stream()
                .sorted(Comparator.comparing(FeatureRegistry.Snapshot::id))
                .map(feature -> new ServerPresetPreview.FeatureStatus(
                        feature.id(), feature.ownerModuleId(), feature.state(), feature.reason(), feature.dependencies()))
                .toList();

        String fallback = currentWorldFallback == null || currentWorldFallback.isBlank()
                ? "legacy" : currentWorldFallback.trim();
        String fingerprint = ServerPresetPreview.fingerprint(
                profile, recommendations, featureStates, fallback, currentWorldAssignmentCount);

        return new ServerPresetPreview(
                profile,
                definition.summary(),
                recommendations,
                changes,
                featureStates,
                definition.featureNotes(),
                fallback,
                currentWorldAssignmentCount,
                definition.worldOwnershipAssumptions(),
                definition.menuEffects(),
                definition.unsupportedCapabilities(),
                definition.safeDefaults(),
                fingerprint);
    }
}
