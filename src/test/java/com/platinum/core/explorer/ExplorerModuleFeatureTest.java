package com.platinum.core.explorer;

import com.platinum.core.module.FeatureRegistry;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ExplorerModuleFeatureTest {
    @Test
    void atlasFeaturesRemainOptInAndUseExistingConfigurationPaths() {
        var features = new ExplorerModule().features().stream()
                .collect(java.util.stream.Collectors.toMap(FeatureRegistry.Definition::id, feature -> feature));
        assertEquals("core.atlas.landmarks.enabled", features.get("atlas.landmark-discovery").configPath());
        assertEquals("core.explorer.scope.enabled", features.get("explorer.scope").configPath());
        assertFalse(features.get("atlas.landmark-discovery").enabledByDefault());
        assertFalse(features.get("explorer.scope").enabledByDefault());
        assertEquals(2, features.size());
    }
}
