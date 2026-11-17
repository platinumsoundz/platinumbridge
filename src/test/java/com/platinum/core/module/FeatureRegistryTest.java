package com.platinum.core.module;

import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class FeatureRegistryTest {
    @Test void enablesFeatureWhenOwnerAndConfigurationAreEnabled() {
        FeatureRegistry registry = new FeatureRegistry();
        registry.registerAll("profiles", List.of(new FeatureRegistry.Definition(
                "profiles.journal", "core.profiles.journal.enabled", List.of(), true)));
        var result = registry.resolve(Map.of("profiles", ModuleState.ENABLED),
                Map.of("core.profiles.journal.enabled", true));
        assertEquals(FeatureRegistry.State.ENABLED, result.get("profiles.journal").state());
    }

    @Test void usesDeclaredDefaultWhenConfigurationValueIsAbsent() {
        FeatureRegistry registry = new FeatureRegistry();
        registry.registerAll("hud", List.of(new FeatureRegistry.Definition(
                "hud.native-xp", "core.hud.native-xp.enabled", List.of(), false)));
        var result = registry.resolve(Map.of("hud", ModuleState.ENABLED), Map.of());
        assertEquals(FeatureRegistry.State.DISABLED, result.get("hud.native-xp").state());
    }

    @Test void blocksFeatureWhenOwningModuleIsUnavailable() {
        FeatureRegistry registry = new FeatureRegistry();
        registry.registerAll("profiles", List.of(new FeatureRegistry.Definition(
                "profiles.journal", "core.profiles.journal.enabled", List.of(), true)));
        var result = registry.resolve(Map.of("profiles", ModuleState.DISABLED), Map.of());
        assertEquals(FeatureRegistry.State.BLOCKED, result.get("profiles.journal").state());
        assertTrue(result.get("profiles.journal").reason().contains("DISABLED"));
    }

    @Test void treatsIntentionallyDisabledOwningModuleAsDisabledNotBlocked() {
        FeatureRegistry registry = new FeatureRegistry();
        registry.registerAll("vehicles", List.of(new FeatureRegistry.Definition(
                "vehicles.garage", "core.vehicles.garage.enabled", List.of(), true)));
        var snapshot = registry.resolve(Map.of("vehicles", ModuleState.DISABLED), Map.of())
                .get("vehicles.garage");
        assertEquals(FeatureRegistry.State.DISABLED, snapshot.state());
        assertEquals("Owning module is disabled.", snapshot.reason());
    }

    @Test void permitsFeaturesOwnedByDegradedModules() {
        FeatureRegistry registry = new FeatureRegistry();
        registry.registerAll("hud", List.of(new FeatureRegistry.Definition(
                "hud.sidebar", "core.hud.sidebar.enabled", List.of(), true)));
        assertEquals(FeatureRegistry.State.ENABLED,
                registry.resolve(Map.of("hud", ModuleState.DEGRADED), Map.of())
                        .get("hud.sidebar").state());
    }

    @Test void permitsFeatureResolutionDuringOwningModuleStartup() {
        FeatureRegistry registry = new FeatureRegistry();
        registry.registerAll("profiles", List.of(new FeatureRegistry.Definition(
                "profiles.session", "core.profiles.session.enabled", List.of(), true)));
        assertEquals(FeatureRegistry.State.ENABLED,
                registry.resolve(Map.of("profiles", ModuleState.ENABLING), Map.of())
                        .get("profiles.session").state());
    }

    @Test void resolvesDependenciesRegardlessOfRegistrationOrder() {
        FeatureRegistry registry = new FeatureRegistry();
        registry.registerAll("hud", List.of(new FeatureRegistry.Definition(
                "hud.progress", "core.hud.progress.enabled", List.of("profiles.session"), true)));
        registry.registerAll("profiles", List.of(new FeatureRegistry.Definition(
                "profiles.session", "core.profiles.session.enabled", List.of(), true)));
        var result = registry.resolve(Map.of("hud", ModuleState.ENABLED, "profiles", ModuleState.ENABLED), Map.of());
        assertEquals(FeatureRegistry.State.ENABLED, result.get("hud.progress").state());
    }

    @Test void blocksDependentFeatureWhenDependencyIsDisabled() {
        FeatureRegistry registry = new FeatureRegistry();
        registry.registerAll("profiles", List.of(new FeatureRegistry.Definition(
                "profiles.session", "core.profiles.session.enabled", List.of(), false)));
        registry.registerAll("hud", List.of(new FeatureRegistry.Definition(
                "hud.progress", "core.hud.progress.enabled", List.of("profiles.session"), true)));
        var result = registry.resolve(Map.of("hud", ModuleState.ENABLED, "profiles", ModuleState.ENABLED), Map.of());
        assertEquals(FeatureRegistry.State.DISABLED, result.get("profiles.session").state());
        assertEquals(FeatureRegistry.State.BLOCKED, result.get("hud.progress").state());
    }

    @Test void blocksMissingDependenciesAndDependencyCycles() {
        FeatureRegistry missing = new FeatureRegistry();
        missing.registerAll("hud", List.of(new FeatureRegistry.Definition(
                "hud.progress", "core.hud.progress.enabled", List.of("profiles.session"), true)));
        assertEquals(FeatureRegistry.State.BLOCKED,
                missing.resolve(Map.of("hud", ModuleState.ENABLED), Map.of()).get("hud.progress").state());

        FeatureRegistry cycle = new FeatureRegistry();
        cycle.registerAll("hud", List.of(new FeatureRegistry.Definition(
                "hud.progress", "core.hud.progress.enabled", List.of("profiles.session"), true)));
        cycle.registerAll("profiles", List.of(new FeatureRegistry.Definition(
                "profiles.session", "core.profiles.session.enabled", List.of("hud.progress"), true)));
        var result = cycle.resolve(Map.of("hud", ModuleState.ENABLED, "profiles", ModuleState.ENABLED), Map.of());
        assertEquals(FeatureRegistry.State.BLOCKED, result.get("hud.progress").state());
        assertEquals(FeatureRegistry.State.BLOCKED, result.get("profiles.session").state());
    }

    @Test void rejectsInvalidAndDuplicateDefinitionsWithoutPartialRegistration() {
        FeatureRegistry registry = new FeatureRegistry();
        assertThrows(IllegalArgumentException.class, () -> registry.registerAll("hud", List.of(
                new FeatureRegistry.Definition("hud.progress", "core.hud.progress.enabled", List.of(), true),
                new FeatureRegistry.Definition("hud.progress", "core.hud.other.enabled", List.of(), true))));
        assertTrue(registry.definitions().isEmpty());
        assertThrows(IllegalArgumentException.class, () -> new FeatureRegistry.Definition(
                "../bad", "core.hud.bad.enabled", List.of(), true));
        assertThrows(IllegalArgumentException.class, () -> new FeatureRegistry.Definition(
                "hud.bad", "core..hud.enabled", List.of(), true));
    }

    @Test void snapshotsAreImmutableAndResolveAgainAfterConfigurationChanges() {
        FeatureRegistry registry = new FeatureRegistry();
        registry.registerAll("hud", List.of(new FeatureRegistry.Definition(
                "hud.progress", "core.hud.progress.enabled", List.of(), true)));
        var enabled = registry.resolve(Map.of("hud", ModuleState.ENABLED), Map.of());
        assertThrows(UnsupportedOperationException.class, enabled::clear);
        var disabled = registry.resolve(Map.of("hud", ModuleState.ENABLED),
                Map.of("core.hud.progress.enabled", false));
        assertEquals(FeatureRegistry.State.ENABLED, enabled.get("hud.progress").state());
        assertEquals(FeatureRegistry.State.DISABLED, disabled.get("hud.progress").state());
    }
}
