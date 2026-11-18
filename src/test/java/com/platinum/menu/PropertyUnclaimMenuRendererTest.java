package com.platinum.menu;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PropertyUnclaimMenuRendererTest {

    @Test
    void snapshotPreservesTheExactClaimIdentityAndLocation() {
        var snapshot = new PropertyUnclaimMenuRenderer.Snapshot(
                "world_4_-2", "Workshop", "PlayerOne", 4, -2);

        assertEquals("world_4_-2", snapshot.claimKey());
        assertEquals("Workshop", snapshot.claimName());
        assertEquals("PlayerOne", snapshot.ownerName());
        assertEquals(4, snapshot.chunkX());
        assertEquals(-2, snapshot.chunkZ());
    }

    @Test
    void snapshotRequiresStableClaimAndDisplayIdentity() {
        assertThrows(IllegalArgumentException.class, () -> new PropertyUnclaimMenuRenderer.Snapshot(
                "", "Workshop", "PlayerOne", 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new PropertyUnclaimMenuRenderer.Snapshot(
                "world_0_0", " ", "PlayerOne", 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new PropertyUnclaimMenuRenderer.Snapshot(
                "world_0_0", "Workshop", null, 0, 0));
    }
}
