package com.platinum.core.module;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.platinum.core.item.ItemModule;

import java.util.List;
import java.util.Map;
import java.nio.file.Path;
import java.util.logging.Logger;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ModuleRegistryDependencyTest {

    @TempDir
    Path temporaryDirectory;

    @Test
    void itemIdentityModuleRequiresCanonicalContentRegistry() {
        assertEquals(List.of("content"), new ItemModule().dependencies());
    }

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

    @Test
    void dependencyDeclarationsAreCanonicalisedAndDeduplicatedOnlyByExplicitPolicy() {
        assertEquals(List.of("profiles", "items.api"),
                ModuleRegistry.normalizeDependencies(List.of(" PROFILES ", "Items.API")));
    }

    @Test
    void nullDependencyDeclarationFailsWithClearValidationError() {
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                () -> ModuleRegistry.normalizeDependencies(java.util.Arrays.asList("profiles", null)));
    }

    @Test
    void invalidDependencyIdentifierFailsWithClearValidationError() {
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                () -> ModuleRegistry.normalizeDependencies(List.of("../profiles")));
    }

    @Test
    void duplicateDependencyDeclarationFailsValidation() {
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                () -> ModuleRegistry.normalizeDependencies(List.of("profiles", " PROFILES ")));
    }

    @Test
    void dependencyOrderStartsPrerequisitesBeforeEarlierRegisteredDependants() {
        Map<String, List<String>> graph = new java.util.LinkedHashMap<>();
        graph.put("items", List.of("content"));
        graph.put("content", List.of());
        graph.put("profiles", List.of());
        graph.put("shop", List.of("items", "profiles"));
        assertEquals(List.of("content", "profiles", "items", "shop"),
                ModuleRegistry.dependencyOrder(graph));
    }

    @Test
    void dependencyOrderKeepsIndependentRegistrationOrderAndDefersCycles() {
        Map<String, List<String>> graph = new java.util.LinkedHashMap<>();
        graph.put("alpha", List.of("beta"));
        graph.put("beta", List.of("alpha"));
        graph.put("independent", List.of());
        graph.put("downstream", List.of("alpha"));
        assertEquals(List.of("independent", "alpha", "beta", "downstream"),
                ModuleRegistry.dependencyOrder(graph));
    }

    @Test
    void dependencyImpactListsRequiredModulesAndTheirDependants() {
        Map<String, List<String>> graph = new java.util.LinkedHashMap<>();
        graph.put("profiles", List.of());
        graph.put("hud", List.of("profiles"));
        graph.put("shop", List.of("profiles", "economy"));
        graph.put("economy", List.of());
        assertEquals(List.of("profiles", "economy"), ModuleRegistry.dependenciesOf(graph, " SHOP "));
        assertEquals(List.of("hud", "shop"), ModuleRegistry.dependantsOf(graph, "PROFILES"));
        assertEquals(List.of(), ModuleRegistry.dependantsOf(graph, "unknown"));
    }

    @Test
    void detectsEveryMemberOfDependencyCycle() {
        assertEquals(java.util.Set.of("alpha", "beta", "gamma"),
                ModuleRegistry.dependencyCycles(Map.of(
                        "alpha", List.of("beta"),
                        "beta", List.of("gamma"),
                        "gamma", List.of("alpha"),
                        "independent", List.of()
                )));
    }

    @Test
    void detectsSelfDependencyCycle() {
        assertEquals(java.util.Set.of("self"),
                ModuleRegistry.dependencyCycles(Map.of("self", List.of("self"))));
    }

    @Test
    void ignoresAcyclicAndMissingDependencyEdgesWhenDetectingCycles() {
        assertEquals(java.util.Set.of(), ModuleRegistry.dependencyCycles(Map.of(
                "profiles", List.of(),
                "items", List.of("profiles"),
                "shop", List.of("missing")
        )));
    }


    @Test
    void intentionallyBlockedModuleIsReportedBlockedAndItsResourcesAreRolledBack() {
        org.mockbukkit.mockbukkit.MockBukkit.mock();
        org.bukkit.plugin.java.JavaPlugin plugin =
                org.mockbukkit.mockbukkit.MockBukkit.createMockPlugin();
        try {
            ModuleRegistry registry = new ModuleRegistry(plugin, null);
            AtomicInteger closedResources = new AtomicInteger();
            registry.register(new PlatinumModule() {
                @Override public String id() { return "test-guarded"; }
                @Override public String displayName() { return "Test Guarded Module"; }
                @Override public void enable(ModuleContext context) {
                    context.track(closedResources::incrementAndGet);
                    context.markBlocked("Player and world state are not isolated.");
                }
            });

            registry.enableAll();

            assertEquals(ModuleState.BLOCKED, registry.stateOf("test-guarded"));
            assertEquals("Player and world state are not isolated.",
                    registry.snapshots().get(0).lastError());
            assertEquals(1, closedResources.get());
            registry.disableAll();
            assertEquals(1, closedResources.get());
        } finally {
            org.mockbukkit.mockbukkit.MockBukkit.unmock();
        }
    }

    @Test
    void testScopeCannotStartModulesBeforeTheIsolationGateIsIntegrated() {
        org.mockbukkit.mockbukkit.MockBukkit.mock();
        org.bukkit.plugin.java.JavaPlugin plugin =
                org.mockbukkit.mockbukkit.MockBukkit.createMockPlugin();
        try {
            assertThrows(IllegalStateException.class, () ->
                    new ModuleRegistry(plugin, null,
                            com.platinum.core.setup.TestModeStorageScope.test(java.util.UUID.randomUUID())));
        } finally {
            org.mockbukkit.mockbukkit.MockBukkit.unmock();
        }
    }

    @Test
    void rejectsDiagnosticAndModuleRegistryStorageScopeMismatch() {
        org.mockbukkit.mockbukkit.MockBukkit.mock();
        org.bukkit.plugin.java.JavaPlugin plugin =
                org.mockbukkit.mockbukkit.MockBukkit.createMockPlugin();
        try {
            var testScope = com.platinum.core.setup.TestModeStorageScope.test(
                    java.util.UUID.fromString("a3e0c22d-0f75-4f13-9a10-4a2d5c8f9e10"));
            var diagnostics = new com.platinum.core.diagnostics.DiagnosticService(
                    Logger.getLogger("module-registry-scope-test"), temporaryDirectory, testScope);
            assertThrows(IllegalArgumentException.class, () ->
                    new ModuleRegistry(plugin, diagnostics,
                            com.platinum.core.setup.TestModeStorageScope.live()));
        } finally {
            org.mockbukkit.mockbukkit.MockBukkit.unmock();
        }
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
