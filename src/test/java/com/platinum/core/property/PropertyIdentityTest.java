package com.platinum.core.property;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class PropertyIdentityTest {

    @Test
    void acceptsCanonicalUuidAndNormalisesCase() {
        UUID expected = UUID.randomUUID();
        assertEquals(expected, PropertyIdentity.parseCanonicalUuid(expected.toString()));
        assertEquals(expected, PropertyIdentity.parseCanonicalUuid(expected.toString().toUpperCase(java.util.Locale.ROOT)));
    }

    @Test
    void rejectsMissingShortenedAndMalformedUuidValues() {
        assertThrows(IllegalArgumentException.class, () -> PropertyIdentity.parseCanonicalUuid(null));
        assertThrows(IllegalArgumentException.class, () -> PropertyIdentity.parseCanonicalUuid(""));
        assertThrows(IllegalArgumentException.class, () -> PropertyIdentity.parseCanonicalUuid("1-1-1-1-1"));
        assertThrows(IllegalArgumentException.class, () -> PropertyIdentity.parseCanonicalUuid("------------------------------------"));
    }
}
