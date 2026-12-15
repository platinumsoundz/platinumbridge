package com.platinum.core.pack;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PackVersionTest {

    @Test
    void formatsVersionForHumanAndManifestUse() {
        PackVersion version = new PackVersion(1, 4, 2);
        assertEquals("1.4.2", version.toString());
        assertEquals("[1, 4, 2]", version.toJsonArray());
    }

    @Test
    void rejectsNegativeComponents() {
        assertThrows(IllegalArgumentException.class, () -> new PackVersion(1, -1, 0));
    }
}
