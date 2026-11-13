package com.platinum.core.content;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ContentRegistryTest {

    @Test
    void registersAndFindsContentByStableId() {
        ContentRegistry registry = new ContentRegistry();
        ContentDefinition definition = new ContentDefinition(
                ContentId.parse("platinum:platinum_sword"),
                ContentKind.ITEM,
                1,
                Map.of("java", "items/platinum_sword", "bedrock", "textures/items/platinum_sword"));

        registry.register(definition);

        assertEquals(definition, registry.find(definition.id()).orElseThrow());
        assertEquals(1, registry.definitions().size());
    }

    @Test
    void rejectsDuplicateContentIds() {
        ContentRegistry registry = new ContentRegistry();
        ContentDefinition first = new ContentDefinition(
                ContentId.parse("platinum:platinum_sword"), ContentKind.ITEM, 1, Map.of());
        ContentDefinition duplicate = new ContentDefinition(
                ContentId.parse("platinum:platinum_sword"), ContentKind.ITEM, 2, Map.of());

        registry.register(first);
        assertThrows(IllegalArgumentException.class, () -> registry.register(duplicate));
    }

    @Test
    void storesVersionedPlatformNeutralContentMetadata() {
        ContentDefinition definition = new ContentDefinition(
                ContentId.parse("platinum:storm_wolf"),
                ContentKind.ENTITY,
                2,
                Map.of("java", "entities/storm_wolf", "bedrock", "textures/entity/storm_wolf"),
                "Storm Wolf",
                java.util.Set.of("creature", "rare", "electric"),
                Map.of("health", 42.0D, "movement.speed", 0.32D),
                Map.of("behaviour", "platinum:predator", "progression", "platinum:creature_growth",
                        "reward", "platinum:storm_wolf_drops"));

        assertEquals("Storm Wolf", definition.displayName());
        assertTrue(definition.tags().contains("rare"));
        assertEquals(42.0D, definition.attributes().get("health"));
        assertEquals("platinum:predator", definition.extensionReferences().get("behaviour"));
    }

    @Test
    void frozenRegistryRejectsLateDefinitionsAndReturnsStableSnapshots() {
        ContentRegistry registry = new ContentRegistry();
        ContentDefinition definition = new ContentDefinition(
                ContentId.parse("platinum:stable_item"), ContentKind.ITEM, 1, Map.of());
        registry.register(definition);
        registry.freeze();

        assertTrue(registry.isFrozen());
        assertEquals(java.util.List.of(definition), registry.definitions().stream().toList());
        assertThrows(IllegalStateException.class, () -> registry.register(new ContentDefinition(
                ContentId.parse("platinum:late_item"), ContentKind.ITEM, 1, Map.of())));
    }

    @Test
    void rejectsUnsupportedFutureContentSchemaVersions() {
        assertThrows(IllegalArgumentException.class, () -> new ContentDefinition(
                ContentId.parse("platinum:future_schema"), ContentKind.ITEM,
                ContentDefinition.CURRENT_SCHEMA_VERSION + 1, Map.of()));
    }

    @Test
    void rejectsNonFiniteContentAttributesAndInvalidTags() {
        assertThrows(IllegalArgumentException.class, () -> new ContentDefinition(
                ContentId.parse("platinum:bad_creature"), ContentKind.ENTITY, 1, Map.of(),
                "Bad Creature", java.util.Set.of("Not A Tag"), Map.of("health", Double.NaN), Map.of()));
    }

    @Test
    void rejectsExtensionReferencesThatAreNotCanonicalContentIds() {
        assertThrows(IllegalArgumentException.class, () -> new ContentDefinition(
                ContentId.parse("platinum:storm_wolf"), ContentKind.ENTITY, 1, Map.of(),
                "Storm Wolf", java.util.Set.of(), Map.of(),
                Map.of("behaviour", "not-a-namespaced-id")));
    }

    @Test
    void rejectsInvalidSchemaVersion() {
        assertThrows(IllegalArgumentException.class, () -> new ContentDefinition(
                ContentId.parse("platinum:invalid"), ContentKind.ITEM, 0, Map.of()));
    }
}
