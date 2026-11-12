package com.platinum.core.ui;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class HudModuleTest {

    @Test
    void survivalResourcesRequireAnAvailableModuleAndEnabledFeature() {
        assertTrue(HudModule.survivalResourceVisible(true, true));
        assertFalse(HudModule.survivalResourceVisible(false, true));
        assertFalse(HudModule.survivalResourceVisible(true, false));
        assertFalse(HudModule.survivalResourceVisible(false, false));
    }
}
