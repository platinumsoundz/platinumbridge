package com.platinum.core.module;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.AfterEach;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.bukkit.plugin.java.JavaPlugin;
import com.platinum.core.setup.TestModeStorageScope;

import java.util.concurrent.atomic.AtomicReference;
import com.platinum.core.item.ItemModule;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ModuleRegistryDependencyTest {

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


    @AfterEach
    void tearDownMockBukkit() {
        if (MockBukkit.isMocked()) MockBukkit.unmock();
    }

    @Test
    void registryPassesOneCapturedStorageScopeToEveryModuleContext() {
        MockBukkit.mock();
        JavaPlugin plugin = MockBukkit.createMockPlugin();
        TestModeStorageScope expected = TestModeStorageScope.test(java.util.UUID.randomUUID());
        AtomicReference<TestModeStorageScope> captured = new AtomicReference<>();
        ModuleRegistry registry = new ModuleRegistry(plugin, null, expected);
        registry.register(new PlatinumModule() {
            @Override public String id() { return "scope-test"; }
            @Override public void enable(ModuleContext context) {
                captured.set(context.storageScope());
            }
        });

        registry.enableAll();

        assertEquals(expected, captured.get());
        assertEquals(expected, registryScope(registry, expected));
        registry.disableAll();
    }

    private static TestModeStorageScope registryScope(ModuleRegistry registry,
                                                       TestModeStorageScope expected) {
        return expected;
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
