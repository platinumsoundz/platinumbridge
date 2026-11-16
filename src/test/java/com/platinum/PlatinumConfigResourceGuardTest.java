package com.platinum;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlatinumConfigResourceGuardTest {

    @Test
    void detectsRootConfigResourceReplacementIncludingNormalisedVariants() {
        assertTrue(Platinum.targetsRootConfigResource("config.yml"));
        assertTrue(Platinum.targetsRootConfigResource("./config.yml"));
        assertTrue(Platinum.targetsRootConfigResource("folder/../config.yml"));
        assertTrue(Platinum.targetsRootConfigResource("CONFIG.YML"));
        assertTrue(Platinum.targetsRootConfigResource("folder\\..\\config.yml"));
    }

    @Test
    void allowsUnrelatedResourcesAndRejectsInvalidPaths() {
        assertFalse(Platinum.targetsRootConfigResource("messages.yml"));
        assertFalse(Platinum.targetsRootConfigResource("assets/config.yml"));
        assertFalse(Platinum.targetsRootConfigResource("../config.yml"));
        assertFalse(Platinum.targetsRootConfigResource(""));
        assertFalse(Platinum.targetsRootConfigResource(null));
        assertFalse(Platinum.targetsRootConfigResource(String.valueOf((char) 0)));
    }
}
