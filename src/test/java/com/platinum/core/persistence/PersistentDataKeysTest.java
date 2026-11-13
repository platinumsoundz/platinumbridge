package com.platinum.core.persistence;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PersistentDataKeysTest {
    @Test
    void pluginRenameKeepsTheOriginalPersistentDataNamespace() {
        assertEquals("platinum-core-v1",
                PersistentDataKeys.key("menu_item").getNamespace());
        assertEquals("platinum-core-v1",
                PersistentDataKeys.key("population_npc_id").getNamespace());
        assertEquals("platinum-core-v1",
                PersistentDataKeys.key("vehicle_owner").getNamespace());
    }

    @Test
    void invalidPersistentDataKeysAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> PersistentDataKeys.key("../unsafe"));
        assertThrows(IllegalArgumentException.class, () -> PersistentDataKeys.key("UpperCase"));
        assertThrows(IllegalArgumentException.class, () -> PersistentDataKeys.key(""));
    }
}
