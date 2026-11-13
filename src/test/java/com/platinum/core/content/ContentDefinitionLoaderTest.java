package com.platinum.core.content;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Set;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class ContentDefinitionLoaderTest {

    @TempDir
    Path temporaryDirectory;

    @Test
    void parsesVersionedCreatureAndVehicleReadyMetadata() {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("schema-version", 1);
        yaml.set("id", "platinum:storm_wolf");
        yaml.set("kind", "ENTITY");
        yaml.set("display-name", "Storm Wolf");
        yaml.set("tags", java.util.List.of("creature", "rare", "electric"));
        yaml.set("assets.java", "entities/storm_wolf");
        yaml.set("assets.bedrock", "textures/entity/storm_wolf");
        yaml.set("attributes.health", 42.0D);
        yaml.set("attributes.movement.speed", 0.32D);
        yaml.set("references.behaviour", "platinum:storm_wolf_ai");
        yaml.set("references.progression", "platinum:creature_growth");
        yaml.set("references.reward", "platinum:storm_wolf_drops");

        ContentDefinition definition = ContentDefinitionLoader.parse(yaml);

        assertEquals(ContentKind.ENTITY, definition.kind());
        assertEquals("Storm Wolf", definition.displayName());
        assertTrue(definition.tags().contains("rare"));
        assertEquals(0.32D, definition.attributes().get("movement.speed"));
        assertEquals("platinum:storm_wolf_ai", definition.extensionReferences().get("behaviour"));
        assertEquals(Set.of("java", "bedrock"), definition.assetReferences().keySet());
    }

    @Test
    void rejectsSymbolicLinkDefinitionFilesWhenSupported() throws IOException {
        Path target = temporaryDirectory.resolve("target.yml");
        Files.writeString(target, """
                schema-version: 1
                id: platinum:linked_definition
                kind: ITEM
                display-name: Linked
                """);
        Path link = temporaryDirectory.resolve("linked.yml");
        try {
            Files.createSymbolicLink(link, target.getFileName());
        } catch (UnsupportedOperationException | SecurityException | IOException unavailable) {
            org.junit.jupiter.api.Assumptions.assumeTrue(false,
                    "Symbolic links are not supported in this test environment.");
            return;
        }

        ContentRegistry registry = new ContentRegistry();
        var summary = ContentDefinitionLoader.loadDirectory(
                temporaryDirectory, registry, Logger.getLogger("content-test"));

        assertEquals(1, summary.loaded());
        assertEquals(1, summary.rejected());
        assertTrue(registry.find(ContentId.parse("platinum:linked_definition")).isPresent());
    }

    @Test
    void rejectsOneBadFileAndContinuesLoadingIndependentDefinitions() throws IOException {
        Path valid = temporaryDirectory.resolve("storm-wolf.yml");
        Files.writeString(valid, """
                schema-version: 1
                id: platinum:storm_wolf
                kind: ENTITY
                display-name: Storm Wolf
                tags: [creature, rare]
                attributes:
                  health: 42
                  movement:
                    speed: 0.32
                """);
        Path invalid = temporaryDirectory.resolve("broken.yml");
        Files.writeString(invalid, "schema-version: [broken");

        ContentRegistry registry = new ContentRegistry();
        var summary = ContentDefinitionLoader.loadDirectory(
                temporaryDirectory, registry, Logger.getLogger("content-test"));

        assertEquals(1, summary.loaded());
        assertEquals(1, summary.rejected());
        assertTrue(registry.find(ContentId.parse("platinum:storm_wolf")).isPresent());
    }
}
