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
        assertEquals(BuiltInContentCatalog.PLATINUM_SWORD,
                legacy.resolve("weapon.platinum_sword").orElseThrow());
        assertEquals(BuiltInContentCatalog.GRAPPLING_HOOK,
                legacy.resolve("utility.grappling_hook").orElseThrow());
        assertEquals(2, content.definitions().size());
    }
}
