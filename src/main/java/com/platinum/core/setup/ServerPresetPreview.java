package com.platinum.core.setup;

import com.platinum.core.module.FeatureRegistry;
import com.platinum.core.module.ModuleState;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;

/** Immutable, read-only view of one server preset recommendation. */
public record ServerPresetPreview(
        ServerSetupProfile profile,
        String summary,
        List<ModuleRecommendation> moduleRecommendations,
        List<ModuleChange> proposedModuleChanges,
        List<FeatureStatus> currentFeatureStates,
        List<String> featureNotes,
        String currentWorldFallback,
        int currentWorldAssignmentCount,
        List<String> worldOwnershipAssumptions,
        List<String> menuEffects,
        List<String> unsupportedCapabilities,
        List<String> safeDefaults,
        String previewFingerprint) {

    public ServerPresetPreview {
        profile = Objects.requireNonNull(profile, "profile");
        summary = requireText(summary, "summary");
        moduleRecommendations = List.copyOf(Objects.requireNonNull(moduleRecommendations, "moduleRecommendations"));
        proposedModuleChanges = List.copyOf(Objects.requireNonNull(proposedModuleChanges, "proposedModuleChanges"));
        currentFeatureStates = List.copyOf(Objects.requireNonNull(currentFeatureStates, "currentFeatureStates"));
        featureNotes = copyText(featureNotes, "featureNotes");
        currentWorldFallback = requireText(currentWorldFallback, "currentWorldFallback");
        if (currentWorldAssignmentCount < 0) throw new IllegalArgumentException("world assignment count cannot be negative");
        worldOwnershipAssumptions = copyText(worldOwnershipAssumptions, "worldOwnershipAssumptions");
        menuEffects = copyText(menuEffects, "menuEffects");
        unsupportedCapabilities = copyText(unsupportedCapabilities, "unsupportedCapabilities");
        safeDefaults = copyText(safeDefaults, "safeDefaults");
        previewFingerprint = requireText(previewFingerprint, "previewFingerprint");
    }

    public boolean isPreviewOnly() {
        return true;
    }

    public boolean hasProposedModuleChanges() {
        return !proposedModuleChanges.isEmpty();
    }

    public record ModuleRecommendation(
            String moduleId,
            boolean currentlyConfiguredEnabled,
            boolean recommendedEnabled,
            ModuleState runtimeState,
            List<String> requiredModules,
            List<String> unavailableDependencies,
            List<String> dependentModules) {
        public ModuleRecommendation {
            moduleId = requireText(moduleId, "moduleId");
            runtimeState = Objects.requireNonNull(runtimeState, "runtimeState");
            requiredModules = copyText(requiredModules, "requiredModules");
            unavailableDependencies = copyText(unavailableDependencies, "unavailableDependencies");
            dependentModules = copyText(dependentModules, "dependentModules");
        }

        public boolean runtimeReady() {
            return runtimeState == ModuleState.ENABLED;
        }
    }

    public record ModuleChange(String moduleId, boolean currentEnabled, boolean proposedEnabled, String reason) {
        public ModuleChange {
            moduleId = requireText(moduleId, "moduleId");
            reason = requireText(reason, "reason");
        }
    }

    public record FeatureStatus(String featureId, String ownerModuleId,
                                FeatureRegistry.State state, String reason, List<String> dependencies) {
        public FeatureStatus {
            featureId = requireText(featureId, "featureId");
            ownerModuleId = requireText(ownerModuleId, "ownerModuleId");
            state = Objects.requireNonNull(state, "state");
            reason = reason == null ? "" : reason;
            dependencies = copyText(dependencies, "feature dependencies");
        }
    }

    static String fingerprint(ServerSetupProfile profile,
                              List<ModuleRecommendation> modules,
                              List<FeatureStatus> features,
                              String worldFallback,
                              int worldAssignmentCount) {
        StringBuilder canonical = new StringBuilder();
        append(canonical, profile.name());
        append(canonical, worldFallback);
        append(canonical, Integer.toString(worldAssignmentCount));
        modules.stream().sorted(java.util.Comparator.comparing(ModuleRecommendation::moduleId)).forEach(module -> {
            append(canonical, module.moduleId());
            append(canonical, Boolean.toString(module.currentlyConfiguredEnabled()));
            append(canonical, Boolean.toString(module.recommendedEnabled()));
            append(canonical, module.runtimeState().name());
            module.requiredModules().stream().sorted().forEach(value -> append(canonical, value));
            module.unavailableDependencies().stream().sorted().forEach(value -> append(canonical, value));
            module.dependentModules().stream().sorted().forEach(value -> append(canonical, value));
        });
        features.stream().sorted(java.util.Comparator.comparing(FeatureStatus::featureId)).forEach(feature -> {
            append(canonical, feature.featureId());
            append(canonical, feature.ownerModuleId());
            append(canonical, feature.state().name());
            append(canonical, feature.reason());
            feature.dependencies().stream().sorted().forEach(value -> append(canonical, value));
        });
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(canonical.toString().getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException("SHA-256 is unavailable", impossible);
        }
    }

    private static void append(StringBuilder target, String value) {
        target.append(value.length()).append(':').append(value);
    }

    private static List<String> copyText(List<String> values, String name) {
        Objects.requireNonNull(values, name);
        return values.stream().map(value -> requireText(value, name + " entry")).toList();
    }

    private static String requireText(String value, String name) {
        Objects.requireNonNull(value, name);
        if (value.isBlank()) throw new IllegalArgumentException(name + " must not be blank");
        return value.trim();
    }
}
