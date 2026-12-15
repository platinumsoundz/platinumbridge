package com.platinum.core.pack;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JavaPackMetadataTest {

    @Test
    void emitsConfiguredPackFormat() {
        JavaPackMetadata metadata = new JavaPackMetadata(15, "PlatinumBridge assets");
        assertTrue(metadata.toJson().contains("\"pack_format\": 15"));
    }

    @Test
    void escapesDescription() {
        JavaPackMetadata metadata = new JavaPackMetadata(15, "Platinum \"Bridge\"\nAssets");
        assertTrue(metadata.toJson().contains("Platinum \\\"Bridge\\\"\\nAssets"));
    }

    @Test
    void rejectsUnknownPackFormat() {
        assertThrows(IllegalArgumentException.class,
                () -> new JavaPackMetadata(0, "Assets"));
    }
}
