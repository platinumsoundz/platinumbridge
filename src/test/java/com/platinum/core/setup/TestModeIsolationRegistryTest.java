package com.platinum.core.setup;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TestModeIsolationRegistryTest {

    @Test
    void startsBlockedUntilEverySubsystemIsIsolatedOrDisabled() {
        TestModeIsolationRegistry registry = new TestModeIsolationRegistry();

        assertFalse(registry.activationReady());
        IllegalStateException blocked = assertThrows(IllegalStateException.class,
                registry::requireActivationReady);
        assertTrue(blocked.getMessage().contains("WALLETS_AND_CURRENCIES"));
        assertEquals(TestModeIsolationRegistry.Subsystem.values().length, registry.blockers().size());
        assertTrue(registry.blockers().contains(
                TestModeIsolationRegistry.Subsystem.OWNER_TESTER_PROFILE_AND_BALANCE_MUTATIONS));
        assertTrue(registry.blockers().contains(
                TestModeIsolationRegistry.Subsystem.COMPANION_ROSTERS_AND_PURCHASES));
        assertTrue(registry.blockers().contains(
                TestModeIsolationRegistry.Subsystem.POPULATION_NPC_STATE_AND_INVENTORIES));
        assertTrue(registry.blockers().contains(
                TestModeIsolationRegistry.Subsystem.EXTERNAL_PLUGIN_AND_GENERATED_WORLD_STATE));
        assertTrue(registry.blockers().contains(
                TestModeIsolationRegistry.Subsystem.VANILLA_PLAYERDATA_AND_ENDERCHESTS));
        assertTrue(registry.blockers().contains(
                TestModeIsolationRegistry.Subsystem.WORLD_CHUNKS_AND_GENERATED_WORLD_FILES));
        assertTrue(registry.blockers().contains(
                TestModeIsolationRegistry.Subsystem.SERVER_CONFIGURATION_AND_SETUP_APPROVALS));
        assertTrue(registry.blockers().contains(
                TestModeIsolationRegistry.Subsystem.RESOURCE_PACKS_AND_CLIENT_DELIVERY));
        assertTrue(registry.blockers().contains(
                TestModeIsolationRegistry.Subsystem.SCHEDULED_TASKS_CACHES_AND_IN_MEMORY_STATE));
        assertTrue(registry.blockers().contains(
                TestModeIsolationRegistry.Subsystem.EXTERNAL_ECONOMY_AND_NETWORK_PROVIDER_STATE));
        assertTrue(registry.blockers().contains(
                TestModeIsolationRegistry.Subsystem.DIAGNOSTIC_REPORTS_AND_RUNTIME_HEALTH));
        assertTrue(registry.blockers().contains(
                TestModeIsolationRegistry.Subsystem.SETUP_WIZARD_DRAFTS));
        assertTrue(registry.blockers().contains(
                TestModeIsolationRegistry.Subsystem.COMMAND_AND_TAB_COMPLETION_SURFACE));
        assertTrue(registry.blockers().contains(
                TestModeIsolationRegistry.Subsystem.EXTERNAL_API_AND_DIRECT_PLUGIN_CALLERS));
        assertTrue(registry.blockers().contains(
                TestModeIsolationRegistry.Subsystem.SERVER_LOGS_AND_EXTERNAL_DIAGNOSTICS));
        assertTrue(registry.blockers().contains(
                TestModeIsolationRegistry.Subsystem.CONTENT_DEFINITIONS_AND_CUSTOM_PACKS));
        assertTrue(registry.blockers().contains(
                TestModeIsolationRegistry.Subsystem.MODULE_REGISTRY_AND_FEATURE_READINESS));
        assertTrue(registry.blockers().contains(
                TestModeIsolationRegistry.Subsystem.PLAYER_INTERFACE_SCOREBOARDS_AND_PREFERENCES));
        assertTrue(registry.blockers().contains(
                TestModeIsolationRegistry.Subsystem.ITEM_FACTORIES_IDENTITIES_AND_PERSISTENT_METADATA));
        assertTrue(registry.blockers().contains(
                TestModeIsolationRegistry.Subsystem.COMBAT_ENCOUNTERS_AND_DAMAGE_STATE));
        assertTrue(registry.blockers().contains(
                TestModeIsolationRegistry.Subsystem.PLAYER_ABILITIES_MOVEMENT_AND_COOLDOWNS));
        assertTrue(registry.blockers().contains(
                TestModeIsolationRegistry.Subsystem.MOB_AI_PROFILES_AND_ENTITY_METADATA));
        assertTrue(registry.blockers().contains(
                TestModeIsolationRegistry.Subsystem.PLAYER_HEALTH_FOOD_AND_ATTRIBUTES));
        assertTrue(registry.blockers().contains(
                TestModeIsolationRegistry.Subsystem.WORLD_TIME_WEATHER_AND_SLEEP));
        assertTrue(registry.blockers().contains(
                TestModeIsolationRegistry.Subsystem.VEHICLES_AND_ENTITY_OWNERSHIP));
        assertTrue(registry.blockers().contains(
                TestModeIsolationRegistry.Subsystem.STARTER_KIT_JOIN_DELIVERY_AND_RECEIPTS));
        assertTrue(registry.blockers().contains(
                TestModeIsolationRegistry.Subsystem.PLACEHOLDER_PLAYER_DATA_EXPOSURE));
        assertTrue(registry.blockers().contains(
                TestModeIsolationRegistry.Subsystem.PLUGIN_DATA_MIGRATION_AND_SHUTDOWN_WRITERS));
        assertTrue(registry.blockers().contains(
                TestModeIsolationRegistry.Subsystem.SCOPED_PLUGIN_STORAGE_PATHS_AND_SYMLINKS));
    }

    @Test
    void isolatedAndDisabledSubsystemsCanSatisfyTheGate() {
        TestModeIsolationRegistry registry = new TestModeIsolationRegistry();
        for (TestModeIsolationRegistry.Subsystem subsystem : TestModeIsolationRegistry.Subsystem.values()) {
            if (subsystem.ordinal() % 2 == 0) {
                registry.markIsolated(subsystem, "reviewed isolated test namespace");
            } else {
                registry.disableInTest(subsystem, "No isolated adapter exists; unavailable in Test Mode.");
            }
        }

        assertTrue(registry.activationReady());
        assertDoesNotThrow(registry::requireActivationReady);
        assertTrue(registry.snapshot().blockers().isEmpty());
        assertEquals(TestModeIsolationRegistry.Status.DISABLED_IN_TEST,
                registry.assessment(TestModeIsolationRegistry.Subsystem.PROPERTY_CLAIMS_AND_RENT).status());
    }

    @Test
    void anUnverifiedSubsystemBlocksActivationAgainAfterReset() {
        TestModeIsolationRegistry registry = new TestModeIsolationRegistry();
        for (TestModeIsolationRegistry.Subsystem subsystem : TestModeIsolationRegistry.Subsystem.values()) {
            registry.disableInTest(subsystem, "Disabled pending isolation.");
        }

        registry.resetToUnverified(TestModeIsolationRegistry.Subsystem.WALLETS_AND_CURRENCIES);

        assertFalse(registry.activationReady());
        assertEquals(java.util.List.of(TestModeIsolationRegistry.Subsystem.WALLETS_AND_CURRENCIES),
                registry.blockers());
    }

    @Test
    void completedAssessmentRequiresEvidenceAndSnapshotIsImmutable() {
        TestModeIsolationRegistry registry = new TestModeIsolationRegistry();

        assertThrows(IllegalArgumentException.class,
                () -> registry.markIsolated(TestModeIsolationRegistry.Subsystem.PLAYER_PROFILES, " "));
        assertThrows(IllegalArgumentException.class,
                () -> registry.disableInTest(TestModeIsolationRegistry.Subsystem.PLAYER_PROFILES, "x".repeat(513)));
        assertThrows(UnsupportedOperationException.class,
                () -> registry.snapshot().assessments().clear());
    }
}
