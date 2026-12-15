package com.platinum.core.content;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LegacyContentIdentityRegistryTest {

    @Test
    void resolvesExistingItemIdsWithoutChangingThem() {
        LegacyContentIdentityRegistry registry = new LegacyContentIdentityRegistry();
        ContentId sword = ContentId.parse("platinum:platinum_sword");

        registry.register(sword, "weapon.platinum_sword");

        assertEquals(sword, registry.resolve("weapon.platinum_sword").orElseThrow());
        assertEquals("weapon.platinum_sword", registry.legacyIdentity(sword).orElseThrow());
    }

    @Test
    void rejectsConflictingLegacyMappings() {
        LegacyContentIdentityRegistry registry = new LegacyContentIdentityRegistry();
        registry.register(ContentId.parse("platinum:platinum_sword"), "weapon.platinum_sword");

        assertThrows(IllegalArgumentException.class, () ->
                registry.register(ContentId.parse("platinum:other_sword"), "weapon.platinum_sword"));
    }

    @Test
    void rejectsConflictingCanonicalMappings() {
        LegacyContentIdentityRegistry registry = new LegacyContentIdentityRegistry();
        ContentId sword = ContentId.parse("platinum:platinum_sword");
        registry.register(sword, "weapon.platinum_sword");

        assertThrows(IllegalArgumentException.class, () ->
                registry.register(sword, "weapon.alternate_sword"));
    }
}
