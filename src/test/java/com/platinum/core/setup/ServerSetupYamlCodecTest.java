package com.platinum.core.setup;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class ServerSetupYamlCodecTest {
    private static final byte[] VALID = ("""
            core:
              spawn-village:
                mode: CUSTOM
                respawn-mode: SERVER_SPAWN
                spawn-location:
                  world: world
                  x: 12.5
                  y: 72.0
                  z: -4.25
                  yaw: 90.0
                  pitch: 0.0
            """).getBytes(StandardCharsets.UTF_8);

    @Test
    void parsesSetupSnapshotFromTheSuppliedExactYamlBytes() throws Exception {
        ServerSetupSnapshot snapshot = ServerSetupYamlCodec.parseSnapshot(VALID);
        assertEquals("CUSTOM", snapshot.valueOf("core.spawn-village.mode"));
        assertEquals("SERVER_SPAWN", snapshot.valueOf("core.spawn-village.respawn-mode"));
        assertEquals("world", snapshot.valueOf("core.spawn-village.spawn-location.world"));
        assertEquals(8, snapshot.values().size());
    }

    @Test
    void keepsOperatorCommentsWhenTheYamlCandidateIsSerialized() throws Exception {
        byte[] source = ("# Keep this operator note\n" + new String(VALID, StandardCharsets.UTF_8))
                .getBytes(StandardCharsets.UTF_8);
        var parsed = ServerSetupYamlCodec.parseConfiguration(source);
        assertTrue(parsed.saveToString().contains("# Keep this operator note"));
    }

    @Test
    void rejectsMalformedUtf8RatherThanSilentlyReplacingBytes() {
        byte[] malformed = new byte[] { (byte) 0xC3, (byte) 0x28 };
        assertThrows(java.io.IOException.class,
                () -> ServerSetupYamlCodec.parseConfiguration(malformed));
    }

    @Test
    void rejectsMalformedYamlAndOversizedOrEmptyInputs() {
        assertThrows(java.io.IOException.class,
                () -> ServerSetupYamlCodec.parseConfiguration("core: [".getBytes(StandardCharsets.UTF_8)));
        assertThrows(java.io.IOException.class,
                () -> ServerSetupYamlCodec.parseConfiguration(new byte[0]));
        assertThrows(java.io.IOException.class,
                () -> ServerSetupYamlCodec.parseConfiguration(
                        new byte[(int) ServerSetupConfigCapture.MAX_CONFIG_BYTES + 1]));
    }
}
