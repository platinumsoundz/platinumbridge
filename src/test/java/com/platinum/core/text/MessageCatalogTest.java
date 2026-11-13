package com.platinum.core.text;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class MessageCatalogTest {

    @Test
    void normalizesClientLocalesAndFallsBackForInvalidValues() {
        assertEquals("en_us", MessageCatalog.normalizeLocale("en-US"));
        assertEquals("fr_fr", MessageCatalog.normalizeLocale("fr_FR"));
        assertEquals("de", MessageCatalog.normalizeLocale("de"));
        assertEquals("en_us", MessageCatalog.normalizeLocale("../messages"));
        assertEquals("en_us", MessageCatalog.normalizeLocale(null));
    }

    @Test
    void interpolatesOnlyNamedPlaceholdersAndBoundsReplacementValues() {
        assertEquals("Switch to World", MessageCatalog.interpolate(
                "Switch to {category}", Map.of("category", "World")));
        String rendered = MessageCatalog.interpolate(
                "Hello {player}", Map.of("player", "A".repeat(300)));
        assertEquals(262, rendered.length());
        assertTrue(rendered.startsWith("Hello "));
        assertEquals("Keep {bad-key}", MessageCatalog.interpolate(
                "Keep {bad-key}", Map.of("bad-key", "changed")));
    }
}
