package com.platinum.core.setup;

import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ServerSetupSnapshotTest {
    @Test
    void defensivelyCopiesValuesAndExposesImmutableMap() {
        Map<String, String> source = new LinkedHashMap<>();
        source.put("core.spawn-village.mode", "WORLD_SPAWN");
        ServerSetupSnapshot snapshot = new ServerSetupSnapshot(source);
        source.put("core.spawn-village.mode", "CUSTOM");

        assertEquals("WORLD_SPAWN", snapshot.valueOf("core.spawn-village.mode"));
        assertThrows(UnsupportedOperationException.class,
                () -> snapshot.values().put("core.spawn-village.mode", "CUSTOM"));
    }

    @Test
    void rejectsUnsupportedAndNullValues() {
        assertThrows(IllegalArgumentException.class, () ->
                new ServerSetupSnapshot(Map.of("core.modules.trade.enabled", "true")));

        Map<String, String> nullValue = new LinkedHashMap<>();
        nullValue.put("core.spawn-village.mode", null);
        assertThrows(NullPointerException.class, () -> new ServerSetupSnapshot(nullValue));
    }

    @Test
    void missingSupportedValuesRemainMissing() {
        ServerSetupSnapshot snapshot = new ServerSetupSnapshot(
                Map.of("core.spawn-village.mode", "WORLD_SPAWN"));
        assertTrue(snapshot.contains("core.spawn-village.mode"));
        assertFalse(snapshot.contains("core.spawn-village.respawn-mode"));
        assertNull(snapshot.valueOf("core.spawn-village.respawn-mode"));
    }

    @Test
    void fingerprintIsIndependentOfMapOrderingAndChangesWithValues() {
        Map<String, String> first = new LinkedHashMap<>();
        first.put("core.spawn-village.mode", "WORLD_SPAWN");
        first.put("core.spawn-village.respawn-mode", "WORLD_DEFAULT");
        Map<String, String> second = new LinkedHashMap<>();
        second.put("core.spawn-village.respawn-mode", "WORLD_DEFAULT");
        second.put("core.spawn-village.mode", "WORLD_SPAWN");

        assertEquals(new ServerSetupSnapshot(first).snapshotFingerprint(),
                new ServerSetupSnapshot(second).snapshotFingerprint());
        second.put("core.spawn-village.mode", "CUSTOM");
        assertNotEquals(new ServerSetupSnapshot(first).snapshotFingerprint(),
                new ServerSetupSnapshot(second).snapshotFingerprint());
    }

    @Test
    void exposesOnlyTheDocumentedSetupAllowlist() {
        assertEquals(8, ServerSetupSnapshot.supportedPaths().size());
        assertTrue(ServerSetupSnapshot.supportedPaths()
                .contains("core.spawn-village.spawn-location.pitch"));
        assertFalse(ServerSetupSnapshot.supportedPaths()
                .contains("core.modules.trade.enabled"));
    }
}
