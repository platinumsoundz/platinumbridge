package com.platinum.core.content;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class ContentPackLoaderTest {
    @TempDir Path temporary;

    @Test void loadsOnlyDefinitionsOwnedByValidatedPackNamespace() throws IOException {
        Path packs = Files.createDirectory(temporary.resolve("content-packs"));
        Path pack = Files.createDirectory(packs.resolve("demo-pack"));
        Path content = Files.createDirectory(pack.resolve("content"));
        Files.writeString(pack.resolve("pack.yml"), """
                schema-version: 1
                id: demo
                name: Demo Pack
                description: A test pack
                version: 1.2.3
                content-directory: content
                """);
        Files.writeString(content.resolve("valid.yml"), """
                schema-version: 2
                id: demo:storm_wolf
                kind: ENTITY
                display-name: Storm Wolf
                """);
        Files.writeString(content.resolve("wrong-namespace.yml"), """
                schema-version: 2
                id: other:intruder
                kind: ITEM
                display-name: Not Owned
                """);

        ContentRegistry registry = new ContentRegistry();
        var summary = ContentPackLoader.loadDirectory(
                packs, registry, Logger.getLogger("content-pack-test"));

        assertEquals(1, summary.packsLoaded());
        assertEquals(1, summary.definitionsLoaded());
        assertEquals(0, summary.rejectedPacks());
        assertEquals(1, summary.rejectedDefinitions());
        assertTrue(registry.find(ContentId.parse("demo:storm_wolf")).isPresent());
        assertTrue(registry.find(ContentId.parse("other:intruder")).isEmpty());
    }

    @Test void rejectsUnsupportedManifestVersionAndUnsafeContentDirectory() throws IOException {
        Path packs = Files.createDirectory(temporary.resolve("packs"));
        Path pack = Files.createDirectory(packs.resolve("invalid"));
        Files.writeString(pack.resolve("pack.yml"), """
                schema-version: 1
                id: invalid
                name: Invalid Pack
                version: 1.0
                content-directory: ../outside
                """);

        var summary = ContentPackLoader.loadDirectory(
                packs, new ContentRegistry(), Logger.getLogger("content-pack-test"));

        assertEquals(0, summary.packsLoaded());
        assertEquals(1, summary.rejectedPacks());
    }

    @Test void absentPackDirectoryIsAnEmptyOptionalFeature() throws IOException {
        var summary = ContentPackLoader.loadDirectory(
                temporary.resolve("not-created"), new ContentRegistry(),
                Logger.getLogger("content-pack-test"));
        assertEquals(new ContentPackLoader.LoadSummary(0, 0, 0, 0), summary);
        assertFalse(Files.exists(temporary.resolve("not-created")));
    }
}
