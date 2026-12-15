package com.platinum.api;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PlatinumApiContractTest {

    @Test
    void exposesAnIndependentSemanticVersion() {
        assertEquals(new PlatinumApi.ApiVersion(1, 0), PlatinumApi.VERSION);
    }

    @Test
    void apiVersionRejectsInvalidValues() {
        assertThrows(IllegalArgumentException.class, () -> new PlatinumApi.ApiVersion(0, 0));
        assertThrows(IllegalArgumentException.class, () -> new PlatinumApi.ApiVersion(1, -1));
    }

    @Test
    void featureStatusDefensivelyCopiesDependencies() {
        List<String> dependencies = new ArrayList<>(List.of("profiles", "economy"));
        PlatinumApi.FeatureStatus snapshot = new PlatinumApi.FeatureStatus(
                "shop.catalogue", "shop", "ENABLED", "ready", dependencies);
        dependencies.add("admin");
        assertEquals(List.of("profiles", "economy"), snapshot.dependencies());
        assertThrows(UnsupportedOperationException.class,
                () -> snapshot.dependencies().add("admin"));
    }

    @Test
    void featureStatusNormalisesMissingOptionalValues() {
        PlatinumApi.FeatureStatus snapshot = new PlatinumApi.FeatureStatus(
                "shop.catalogue", "shop", "DISABLED", null, null);
        assertEquals("", snapshot.reason());
        assertTrue(snapshot.dependencies().isEmpty());
    }
}
