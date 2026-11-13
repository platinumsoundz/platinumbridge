package com.platinum.core.content;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BuiltInContentCatalogTest {

    @Test
    void registersExistingFirstPartyItemsAndTheirLegacyIds() {
        ContentRegistry content = new ContentRegistry();
        LegacyContentIdentityRegistry legacy = new LegacyContentIdentityRegistry();

        BuiltInContentCatalog.register(content, legacy);

        assertEquals(ContentKind.ITEM, content.find(BuiltInContentCatalog.PLATINUM_SWORD)
                .orElseThrow().kind());
        assertEquals(ContentKind.ITEM, content.find(BuiltInContentCatalog.GRAPPLING_HOOK)
                .orElseThrow().kind());
        var sword = content.find(BuiltInContentCatalog.PLATINUM_SWORD).orElseThrow();
        var hook = content.find(BuiltInContentCatalog.GRAPPLING_HOOK).orElseThrow();
        assertEquals("Platinum Sword", sword.displayName());
        assertTrue(sword.tags().contains("weapon"));
        assertEquals("Grappling Hook", hook.displayName());
        assertTrue(hook.tags().contains("utility"));
        assertEquals(BuiltInContentCatalog.PLATINUM_SWORD,
                legacy.resolve("weapon.platinum_sword").orElseThrow());
        assertEquals(BuiltInContentCatalog.GRAPPLING_HOOK,
                legacy.resolve("utility.grappling_hook").orElseThrow());
        assertEquals(7, content.definitions().size());
        assertTrue(com.platinum.core.sleeve.SleeveIds.all().stream()
                .allMatch(id -> content.find(id).orElseThrow().kind() == ContentKind.SLEEVE));
    }
}
