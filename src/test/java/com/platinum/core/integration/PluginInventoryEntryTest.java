package com.platinum.core.integration;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PluginInventoryEntryTest {
    @Test
    void metadataListsAreDefensivelyCopiedAndSorted() {
        List<String> commands = new ArrayList<>(List.of("zeta", "alpha", "alpha"));
        PluginInventoryEntry entry = new PluginInventoryEntry(
                "Example", "1.2.3", true, "example.Main",
                List.of("Core"), List.of("Optional"), List.of(),
                commands, List.of("example.use"), List.of("example.api.Service"), "");

        commands.add("later");
        assertEquals(List.of("alpha", "zeta"), entry.commands());
        assertThrows(UnsupportedOperationException.class, () -> entry.commands().add("mutate"));
    }

    @Test
    void rejectsBlankPluginNamesAndNormalisesNullText() {
        assertThrows(IllegalArgumentException.class, () -> new PluginInventoryEntry(
                " ", null, false, null, List.of(), List.of(), List.of(),
                List.of(), List.of(), List.of(), null));

        PluginInventoryEntry entry = new PluginInventoryEntry(
                "Example", null, false, null, List.of(), List.of(), List.of(),
                List.of(), List.of(), List.of(), null);
        assertEquals("", entry.version());
        assertEquals("", entry.mainClass());
        assertEquals("", entry.inspectionError());
    }
}
