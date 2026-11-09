package com.platinum.core.module;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ModuleRegistryDependencyTest {

    @Test
    void allEnabledDependenciesAllowModuleToStart() {
        PlatinumModule module = moduleWithDependencies("profiles", "items");

        assertEquals(List.of(), ModuleRegistry.unavailableDependencies(module, Map.of(
                "profiles", ModuleState.ENABLED,
                "items", ModuleState.ENABLED
        )));
    }

    @Test
    void missingAndDisabledDependenciesAreReported() {
        PlatinumModule module = moduleWithDependencies("profiles", "items", "audit");

        assertEquals(List.of("items", "audit"), ModuleRegistry.unavailableDependencies(module, Map.of(
                "profiles", ModuleState.ENABLED,
                "items", ModuleState.DISABLED,
                "audit", ModuleState.FAILED
        )));
    }

    @Test
    void registeredButNotYetEnabledDependenciesAreUnavailable() {
        PlatinumModule module = moduleWithDependencies("profiles");

        assertEquals(List.of("profiles"), ModuleRegistry.unavailableDependencies(module, Map.of(
                "profiles", ModuleState.REGISTERED
        )));
    }

    @Test
    void dependencyNamesAreMatchedWithoutLocaleSensitiveCase() {
        PlatinumModule module = moduleWithDependencies("PROFILES");

        assertEquals(List.of(), ModuleRegistry.unavailableDependencies(module, Map.of(
                "profiles", ModuleState.ENABLED
        )));
    }

    @Test
    void dependencyNamesAreTrimmed() {
        PlatinumModule module = moduleWithDependencies(" profiles ");

        assertEquals(List.of(), ModuleRegistry.unavailableDependencies(module, Map.of(
                "profiles", ModuleState.ENABLED
        )));
    }

    private static PlatinumModule moduleWithDependencies(String... dependencies) {
        List<String> required = List.of(dependencies);
        return new PlatinumModule() {
            @Override
            public String id() {
                return "test-module";
            }

            @Override
            public List<String> dependencies() {
                return required;
            }

            @Override
            public void enable(ModuleContext context) {
                // Dependency validation is exercised before module startup.
            }
        };
    }
}
