package com.platinum.core.pack;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipFile;

import static org.junit.jupiter.api.Assertions.*;

class ResourcePackArchiveBuilderTest {

    @TempDir
    Path temporaryDirectory;

    private final ResourcePackArchiveBuilder builder = new ResourcePackArchiveBuilder();

    @Test
    void buildsBedrockMcpackWithRootManifest() throws Exception {
        Path source = Files.createDirectory(temporaryDirectory.resolve("bedrock"));
        Files.writeString(source.resolve("manifest.json"), "{\"format_version\":2}");
        Path textures = Files.createDirectory(source.resolve("textures"));
        Files.writeString(textures.resolve("item.txt"), "placeholder");

        Path archive = builder.buildBedrockPack(source, temporaryDirectory.resolve("test.mcpack"));

        assertTrue(Files.isRegularFile(archive));
        try (ZipFile zip = new ZipFile(archive.toFile())) {
            assertNotNull(zip.getEntry("manifest.json"));
            assertNotNull(zip.getEntry("textures/item.txt"));
        }
    }

    @Test
    void buildsJavaPackWithRootMetadata() throws Exception {
        Path source = Files.createDirectory(temporaryDirectory.resolve("java"));
        Files.writeString(source.resolve("pack.mcmeta"), "{\"pack\":{}}");

        Path archive = builder.buildJavaPack(source, temporaryDirectory.resolve("test.zip"));

        try (ZipFile zip = new ZipFile(archive.toFile())) {
            assertNotNull(zip.getEntry("pack.mcmeta"));
        }
    }

    @Test
    void rejectsMissingPackDescriptor() throws Exception {
        Path source = Files.createDirectory(temporaryDirectory.resolve("missing"));

        assertThrows(IOException.class, () ->
                builder.buildBedrockPack(source, temporaryDirectory.resolve("missing.mcpack")));
    }

    @Test
    void rejectsOutputInsideSourceDirectory() throws Exception {
        Path source = Files.createDirectory(temporaryDirectory.resolve("nested"));
        Files.writeString(source.resolve("manifest.json"), "{}");

        assertThrows(IOException.class, () ->
                builder.buildBedrockPack(source, source.resolve("output.mcpack")));
    }

    @Test
    void rejectsSymbolicLinks() throws Exception {
        Path source = Files.createDirectory(temporaryDirectory.resolve("links"));
        Files.writeString(source.resolve("manifest.json"), "{}");
        Path outside = Files.writeString(temporaryDirectory.resolve("outside.txt"), "outside");
        Path link = source.resolve("linked.txt");
        try {
            Files.createSymbolicLink(link, outside);
        } catch (UnsupportedOperationException | IOException | SecurityException unavailable) {
            return;
        }

        assertThrows(IOException.class, () ->
                builder.buildBedrockPack(source, temporaryDirectory.resolve("links.mcpack")));
    }
}
