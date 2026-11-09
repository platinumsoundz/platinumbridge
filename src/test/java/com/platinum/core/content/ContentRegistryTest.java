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
    void rejectsInvalidSchemaVersion() {
        assertThrows(IllegalArgumentException.class, () -> new ContentDefinition(
                ContentId.parse("platinum:invalid"), ContentKind.ITEM, 0, Map.of()));
    }
}
