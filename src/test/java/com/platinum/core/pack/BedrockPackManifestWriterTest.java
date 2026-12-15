package com.platinum.core.pack;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class BedrockPackManifestWriterTest {

    @TempDir
    Path temporaryDirectory;

    @Test
    void writesManifestIntoOutputDirectory() throws Exception {
        BedrockPackManifest manifest = new BedrockPackManifest(
                "PlatinumBridge", "Test pack",
                UUID.randomUUID(), UUID.randomUUID(),
                new PackVersion(1, 2, 0), new PackVersion(1, 20, 0));

        Path output = temporaryDirectory.resolve("bedrock-pack");
        Path manifestPath = BedrockPackManifestWriter.write(manifest, output);

        assertEquals(output.resolve("manifest.json").toAbsolutePath().normalize(), manifestPath);
        assertTrue(Files.isRegularFile(manifestPath));
        assertTrue(Files.readString(manifestPath).contains("\"format_version\": 2"));
    }
}
