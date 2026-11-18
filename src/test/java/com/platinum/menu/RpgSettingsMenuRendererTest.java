package com.platinum.menu;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RpgSettingsMenuRendererTest {

    @Test
    void toggleEntryKeepsItsPresentationAndConfigurationIdentity() {
        var entry = new RpgSettingsMenuRenderer.ToggleEntry(
                12, "Mob Nameplates", "core.hud.nameplates.mobs", true);

        assertEquals(12, entry.slot());
        assertEquals("Mob Nameplates", entry.label());
        assertEquals("core.hud.nameplates.mobs", entry.path());
        assertEquals(true, entry.active());
    }

    @Test
    void toggleEntryRejectsSlotsOutsideTheMenu() {
        assertThrows(IllegalArgumentException.class, () ->
                new RpgSettingsMenuRenderer.ToggleEntry(-1, "Invalid", "core.invalid", false));
        assertThrows(IllegalArgumentException.class, () ->
                new RpgSettingsMenuRenderer.ToggleEntry(54, "Invalid", "core.invalid", false));
    }

    @Test
    void toggleEntryRequiresReadableLabelAndConfigurationPath() {
        assertThrows(IllegalArgumentException.class, () ->
                new RpgSettingsMenuRenderer.ToggleEntry(10, " ", "core.valid", true));
        assertThrows(IllegalArgumentException.class, () ->
                new RpgSettingsMenuRenderer.ToggleEntry(10, "Valid", "", true));
    }
}
