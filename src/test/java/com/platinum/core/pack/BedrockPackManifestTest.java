package com.platinum.core.pack;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class BedrockPackManifestTest {

    @Test
    void emitsResourceManifestWithConfiguredVersionsAndDistinctIds() {
        UUID header = UUID.fromString("f15b8c30-6e24-4e4e-8a13-16c7d90d21a1");
        UUID module = UUID.fromString("a14c9b6f-3d31-4d9b-9e32-6f4d61c5f8b2");
        BedrockPackManifest manifest = new BedrockPackManifest(
                "PlatinumBridge", "PlatinumBridge Bedrock assets",
                header, module, new PackVersion(1, 0, 0),
                new PackVersion(1, 20, 0));

        String json = manifest.toJson();
        assertTrue(json.contains("\"format_version\": 2"));
        assertTrue(json.contains("\"type\": \"resources\""));
        assertTrue(json.contains("\"version\": [1, 0, 0]"));
        assertTrue(json.contains("\"min_engine_version\": [1, 20, 0]"));
        assertTrue(json.contains(header.toString()));
        assertTrue(json.contains(module.toString()));
    }

    @Test
    void escapesUserFacingManifestText() {
        BedrockPackManifest manifest = new BedrockPackManifest(
                "Platinum \"Bridge\"", "Line one\nLine two",
                UUID.randomUUID(), UUID.randomUUID(),
                new PackVersion(1, 0, 0), new PackVersion(1, 20, 0));

        assertTrue(manifest.toJson().contains("Platinum \\\"Bridge\\\""));
        assertTrue(manifest.toJson().contains("Line one\\nLine two"));
    }

    @Test
    void rejectsReusedHeaderAndModuleUuid() {
        UUID same = UUID.randomUUID();
        assertThrows(IllegalArgumentException.class, () -> new BedrockPackManifest(
                "Pack", "Description", same, same,
                new PackVersion(1, 0, 0), new PackVersion(1, 20, 0)));
    }
}
