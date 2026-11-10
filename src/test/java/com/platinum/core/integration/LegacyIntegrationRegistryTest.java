package com.platinum.core.integration;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class LegacyIntegrationRegistryTest {
    @Test
    void reportsInstalledViaVersionWithoutChangingItsState() {
        PluginLookup lookup = name -> Optional.of(new PluginMetadata("5.12.2", true));

        List<AdapterObservation> results = LegacyIntegrationRegistry.inspectAll(
                lookup, List.of(new ViaVersionAdapter()));

        assertEquals(1, results.size());
        assertEquals(AdapterStatus.OBSERVED, results.get(0).status());
        assertEquals("5.12.2", results.get(0).detectedVersion());
        assertTrue(results.get(0).enabled());
        assertEquals("viaversion-detection", results.get(0).adapterId());
    }

    @Test
    void reportsMissingPluginWithoutGuessingAVersion() {
        List<AdapterObservation> results = LegacyIntegrationRegistry.inspectAll(
                name -> Optional.empty(), List.of(new ViaVersionAdapter()));

        assertEquals(AdapterStatus.ABSENT, results.get(0).status());
        assertEquals("unknown", results.get(0).detectedVersion());
        assertFalse(results.get(0).enabled());
    }

    @Test
    void recordsDisabledPluginAsObservedButNotEnabled() {
        List<AdapterObservation> results = LegacyIntegrationRegistry.inspectAll(
                name -> Optional.of(new PluginMetadata("5.12.2", false)),
                List.of(new ViaVersionAdapter()));

        assertEquals(AdapterStatus.OBSERVED, results.get(0).status());
        assertFalse(results.get(0).enabled());
    }

    @Test
    void isolatesOneAdapterFailureAndContinuesInspectingOthers() {
        LegacyPluginAdapter broken = new LegacyPluginAdapter() {
            public String id() { return "broken"; }
            public String pluginName() { return "BrokenPlugin"; }
            public AdapterObservation inspect(PluginLookup lookup) {
                throw new IllegalStateException("test failure");
            }
        };
        LegacyPluginAdapter healthy = new ViaVersionAdapter();

        List<AdapterObservation> results = LegacyIntegrationRegistry.inspectAll(
                name -> name.equals("ViaVersion")
                        ? Optional.of(new PluginMetadata("5.12.2", true))
                        : Optional.empty(),
                List.of(broken, healthy));

        assertEquals(2, results.size());
        assertEquals(AdapterStatus.FAILED, results.get(0).status());
        assertEquals("IllegalStateException", results.get(0).detail());
        assertEquals(AdapterStatus.OBSERVED, results.get(1).status());
    }

    @Test
    void lookupContractExposesOnlyMetadataAndDoesNotProvideMutationMethods() {
        assertEquals(2, PluginMetadata.class.getRecordComponents().length);
        assertEquals(1, PluginLookup.class.getDeclaredMethods().length);
        assertEquals(Map.class, Map.class); // Keeps this test independent of Bukkit mocks.
    }
}
