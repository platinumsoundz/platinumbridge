package com.platinum.core.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.platinum.core.ui.UniversalMenuRules.Action;
import com.platinum.core.ui.UniversalMenuRules.Descriptor;
import com.platinum.core.ui.UniversalMenuRules.Device;
import com.platinum.core.ui.UniversalMenuRules.ExitDecision;
import com.platinum.core.ui.UniversalMenuRules.Screen;
import com.platinum.core.ui.UniversalMenuRules.Settings;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Authored tests for the slice-26 universal menu descriptor prep.
 * Pure Java; evidence level implemented (unverified) until run on
 * a Java 25 host (no JDK locally).
 */
class UniversalMenuRulesTest {

    @Test
    void pauseTitleQuickSettingsShape() {
        assertEquals(List.of(Action.RESUME, Action.QUICK_SETTINGS,
                Action.EXIT_TO_MAIN_MENU),
                UniversalMenuRules.descriptorFor(Screen.PAUSE).actions());
        assertEquals(List.of(Action.PLAY, Action.SETTINGS,
                Action.EXIT_GAME),
                UniversalMenuRules.descriptorFor(Screen.MAIN_MENU).actions());
        assertTrue(UniversalMenuRules.descriptorFor(
                Screen.QUICK_SETTINGS).actions()
                .contains(Action.EXIT_GAME));
        assertEquals(Screen.QUICK_SETTINGS,
                UniversalMenuRules.homeButtonOpens());
        assertEquals("Nether Star GUI",
                UniversalMenuRules.EXISTING_MENU_OWNER);
        assertNull(UniversalMenuRules.descriptorFor(null));
    }

    @Test
    void descriptorStaysHonest() {
        Descriptor d = UniversalMenuRules.descriptorFor(Screen.ATLAS_MAP);
        assertEquals(44, d.minTouchTargetPx());
        assertTrue(d.glyphPlusLabelAlways());
        assertTrue(d.wrappingFocus());
        assertFalse(d.applied());
        assertFalse(d.controlsClientFps());
        assertTrue(d.shedsDecorationOnly());
        assertTrue(d.keepsLabelsCuesWarnings());
        assertThrows(IllegalArgumentException.class, () -> new Descriptor(
                Screen.PAUSE, List.of(), 43, true, true, false, false,
                true, true));
        assertThrows(IllegalArgumentException.class, () -> new Descriptor(
                Screen.PAUSE, List.of(), 44, true, true, true, false,
                true, true));
    }

    @Test
    void promptsAreGlyphPlusLabelAndUnknownFailsClosed() {
        for (Action action : Action.values()) {
            for (Device device : Device.values()) {
                var prompt = UniversalMenuRules.promptFor(action, device);
                assertTrue(prompt.glyphPlusLabel());
                assertFalse(prompt.glyph().isBlank());
                assertFalse(prompt.label().isBlank());
            }
        }
        assertEquals("⌂ HOME", UniversalMenuRules.promptFor(
                Action.QUICK_SETTINGS, Device.TOUCH).glyph());
        assertEquals("Guide", UniversalMenuRules.promptFor(
                Action.QUICK_SETTINGS, Device.GAMEPAD).glyph());
        assertNull(UniversalMenuRules.promptFor(null, Device.TOUCH));
    }

    @Test
    void focusWrapsAndInvalidFailsClosed() {
        assertEquals(0, UniversalMenuRules.moveFocus(2, 3, 1));
        assertEquals(2, UniversalMenuRules.moveFocus(0, 3, -1));
        assertEquals(1, UniversalMenuRules.moveFocus(1, 3, 0));
        assertEquals(-1, UniversalMenuRules.moveFocus(0, 0, 1));
        assertEquals(-1, UniversalMenuRules.moveFocus(3, 3, 1));
        assertEquals(-1, UniversalMenuRules.moveFocus(-1, 3, 1));
    }

    @Test
    void settingsNormaliseForgedValues() {
        Settings s = UniversalMenuRules.normalizeSettings(120, "ultra",
                2.0, Double.NaN, true, true, false, 20);
        assertEquals(60, s.fpsTarget());
        assertEquals("auto", s.qualityTier());
        assertEquals(1.0, s.musicVolume());
        assertEquals(0.8, s.sfxVolume());
        assertTrue(s.muted());
        assertTrue(s.reducedMotion()); // OS flag cannot be overridden off
        assertEquals(44, s.touchTargetPx());
        assertTrue(s.audioStartsOnGestureOnly());
        assertFalse(s.persistsAnything());
        assertFalse(s.currencyConvertsToRealMoney());
        assertEquals(30, UniversalMenuRules.normalizeSettings(30, "low",
                0.5, 0.5, false, false, false, 54).fpsTarget());
    }

    @Test
    void exitConfirmIsPerActionAndOnlyWhenUnsaved() {
        ExitDecision armed = UniversalMenuRules.evaluateExit(
                Action.EXIT_TO_MAIN_MENU, Screen.PAUSE, true, null);
        assertFalse(armed.proceed());
        assertTrue(armed.confirmRequired());
        assertEquals(Action.EXIT_TO_MAIN_MENU, armed.armedAction());
        // Arming Exit to Main Menu never lets Exit Game through.
        ExitDecision other = UniversalMenuRules.evaluateExit(
                Action.EXIT_GAME, Screen.QUICK_SETTINGS, true,
                Action.EXIT_TO_MAIN_MENU);
        assertFalse(other.proceed());
        assertTrue(other.confirmRequired());
        ExitDecision ok = UniversalMenuRules.evaluateExit(
                Action.EXIT_GAME, Screen.QUICK_SETTINGS, true,
                Action.EXIT_GAME);
        assertTrue(ok.proceed());
        assertTrue(ok.saveFirst());
        assertFalse(ok.executesExit());
        assertFalse(ok.disconnectsPlayer());
        // No unsaved risk: no confirm step.
        assertTrue(UniversalMenuRules.evaluateExit(
                Action.EXIT_TO_MAIN_MENU, Screen.PAUSE, false, null)
                .proceed());
    }

    @Test
    void unknownExitInputsFailClosed() {
        assertFalse(UniversalMenuRules.evaluateExit(Action.RESUME,
                Screen.PAUSE, false, null).proceed());
        assertFalse(UniversalMenuRules.evaluateExit(null,
                Screen.PAUSE, false, null).proceed());
        assertFalse(UniversalMenuRules.evaluateExit(Action.EXIT_GAME,
                null, false, null).proceed());
        assertFalse(UniversalMenuRules.evaluateExit(Action.EXIT_GAME,
                Screen.STARTUP, false, null).proceed());
    }
}
