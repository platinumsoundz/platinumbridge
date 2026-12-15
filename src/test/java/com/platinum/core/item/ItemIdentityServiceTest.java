package com.platinum.core.item;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ItemIdentityServiceTest {

    @Test
    void canonicalIdentityValuesAreNormalised() {
        assertEquals(java.util.Optional.of("weapon.platinum_sword"),
                ItemIdentityService.canonicalIdentityValue("  WEAPON.PLATINUM_SWORD "));
    }

    @Test
    void malformedMetadataIdentityIsTreatedAsAbsent() {
        assertTrue(ItemIdentityService.canonicalIdentityValue(null).isEmpty());
        assertTrue(ItemIdentityService.canonicalIdentityValue("").isEmpty());
        assertTrue(ItemIdentityService.canonicalIdentityValue("bad identity").isEmpty());
        assertTrue(ItemIdentityService.canonicalIdentityValue("../admin").isEmpty());
        assertTrue(ItemIdentityService.canonicalIdentityValue("!item").isEmpty());
    }
}
