package com.platinum.core.content;

import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ContentInstanceTest {

    @Test
    void createsIndependentInstancesWithUniqueIdentity() {
        ContentId species = ContentId.parse("platinum:storm_wolf");
        ContentInstance first = ContentInstance.create(species);
        ContentInstance second = ContentInstance.create(species);

        assertNotEquals(first.instanceId(), second.instanceId());
        assertEquals(species, first.contentId());
        assertEquals(1, first.level());
        assertEquals(0L, first.experience());
    }

    @Test
    void rejectsInvalidProgressionAndNonFiniteAttributes() {
        UUID id = UUID.randomUUID();
        ContentId definition = ContentId.parse("platinum:hover_buggy");

        assertThrows(IllegalArgumentException.class, () ->
                new ContentInstance(id, definition, 0, 0L, "", Map.of(), Map.of()));
        assertThrows(IllegalArgumentException.class, () ->
                new ContentInstance(id, definition, 1, -1L, "", Map.of(), Map.of()));
        assertThrows(IllegalArgumentException.class, () ->
                new ContentInstance(id, definition, 1, 0L, "", Map.of("speed", Double.NaN), Map.of()));
    }

    @Test
    void boundsInstanceCustomData() {
        UUID id = UUID.randomUUID();
        ContentId definition = ContentId.parse("platinum:hover_buggy");
        assertThrows(IllegalArgumentException.class, () ->
                new ContentInstance(id, definition, 1, 0L, "x".repeat(65), Map.of(), Map.of()));
        assertThrows(IllegalArgumentException.class, () ->
                new ContentInstance(id, definition, 1, 0L, "", Map.of(),
                        Map.of("notes", "x".repeat(513))));
    }
}
