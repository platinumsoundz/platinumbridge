package com.platinum.core.ui;

import java.util.List;
import java.util.Objects;

/**
 * Universal menu / pause / quick-settings descriptor prep (slice 26)
 * for the standalone Platinum Survival plugin. It converges on the
 * existing menu owner (the Nether Star GUI / shared GUI framework)
 * and preserves established player journeys: it replaces no menu,
 * adds no competing GUI, and unfinished destinations stay hidden,
 * disabled or marked Coming Soon in that GUI. It gives a future
 * wiring pass in the full tree one tidy shape to adopt instead of
 * inventing per-menu rules:
 *
 * <ul>
 *   <li>Pause -&gt; Resume / Quick Settings / Exit to Main Menu.
 *       Main menu -&gt; Play / Settings / Exit Game. The home/guide
 *       prompt opens Quick Settings (FPS/audio/controls + Exit
 *       Game + Exit to Main Menu). Atlas map is a menu screen
 *       like any other: back returns, pause/quick-settings still
 *       work around it.</li>
 *   <li>Touch targets are at least 44px (Bedrock/touch clients),
 *       every prompt is glyph + words label (never icon/colour
 *       alone), and controller/keyboard focus wraps.</li>
 *   <li>Honest performance descriptor: a server plugin cannot set
 *       a client's FPS. FPS targets (30/60) and quality tiers are
 *       presentation descriptors only; tiers shed decoration only,
 *       never labels/cues/warnings. No client setting is claimed
 *       applied.</li>
 *   <li>Exit safety: save before exit, confirm only where unsaved
 *       progress is at risk, and confirm is armed per action
 *       (arming one exit never lets another through). This class
 *       executes nothing: it does not disconnect, teleport, save
 *       or persist; wiring stays in the full tree. In-game
 *       currency never converts to real money.</li>
 * </ul>
 *
 * <p>Pure Java, no Bukkit/Paper types, no 5 Sleeves coupling.
 * Trading stays disabled for public use until full-tree acceptance.
 */
public final class UniversalMenuRules {

    /** Existing menu owner this descriptor converges on. */
    public static final String EXISTING_MENU_OWNER = "Nether Star GUI";
    public static final int MIN_TOUCH_TARGET_PX = 44;
    public static final List<Integer> FPS_TARGETS = List.of(30, 60);
    public static final List<String> QUALITY_TIERS =
            List.of("auto", "low", "balanced", "high");

    public enum Screen {
        STARTUP, LOADING, MAIN_MENU, PAUSE, QUICK_SETTINGS,
        ATLAS_MAP, SETTINGS
    }

    public enum Action {
        PLAY, RESUME, QUICK_SETTINGS, SETTINGS,
        EXIT_TO_MAIN_MENU, EXIT_GAME, BACK
    }

    public enum Device { TOUCH, GAMEPAD, KEYBOARD }

    /** One screen's descriptor; describes, never renders. */
    public record Descriptor(Screen screen, List<Action> actions,
                             int minTouchTargetPx,
                             boolean glyphPlusLabelAlways,
                             boolean wrappingFocus,
                             boolean applied,
                             boolean controlsClientFps,
                             boolean shedsDecorationOnly,
                             boolean keepsLabelsCuesWarnings) {
        public Descriptor {
            Objects.requireNonNull(screen, "screen");
            actions = List.copyOf(Objects.requireNonNull(actions, "actions"));
            if (minTouchTargetPx < MIN_TOUCH_TARGET_PX) {
                throw new IllegalArgumentException("touch target below floor");
            }
            if (!glyphPlusLabelAlways || !wrappingFocus || applied
                    || controlsClientFps || !shedsDecorationOnly
                    || !keepsLabelsCuesWarnings) {
                throw new IllegalArgumentException("descriptor must stay honest");
            }
        }
    }

    /** Glyph + words label prompt; never icon alone. */
    public record Prompt(Action action, String glyph, String label,
                         boolean glyphPlusLabel) {
        public Prompt {
            Objects.requireNonNull(action, "action");
            Objects.requireNonNull(glyph, "glyph");
            Objects.requireNonNull(label, "label");
            if (!glyphPlusLabel || glyph.isBlank() || label.isBlank()) {
                throw new IllegalArgumentException("prompt needs glyph + label");
            }
        }
    }

    /** Normalised quick-settings values; forged input fails safe. */
    public record Settings(int fpsTarget, String qualityTier,
                           double musicVolume, double sfxVolume,
                           boolean muted, boolean reducedMotion,
                           int touchTargetPx,
                           boolean audioStartsOnGestureOnly,
                           boolean persistsAnything,
                           boolean currencyConvertsToRealMoney) {
        public Settings {
            if (!FPS_TARGETS.contains(fpsTarget)) {
                throw new IllegalArgumentException("fps target not 30/60");
            }
            if (!QUALITY_TIERS.contains(qualityTier)) {
                throw new IllegalArgumentException("unknown quality tier");
            }
            if (musicVolume < 0 || musicVolume > 1
                    || sfxVolume < 0 || sfxVolume > 1) {
                throw new IllegalArgumentException("volume outside 0..1");
            }
            if (touchTargetPx < MIN_TOUCH_TARGET_PX) {
                throw new IllegalArgumentException("touch target below floor");
            }
            if (!audioStartsOnGestureOnly || persistsAnything
                    || currencyConvertsToRealMoney) {
                throw new IllegalArgumentException("settings must stay honest");
            }
        }
    }

    /** One exit decision; executes nothing by itself. */
    public record ExitDecision(boolean proceed, boolean confirmRequired,
                               Action armedAction, boolean saveFirst,
                               boolean executesExit,
                               boolean disconnectsPlayer,
                               String reason) {
        public ExitDecision {
            Objects.requireNonNull(reason, "reason");
            if (executesExit || disconnectsPlayer) {
                throw new IllegalArgumentException("descriptor executes nothing");
            }
            if (proceed && confirmRequired) {
                throw new IllegalArgumentException("confirm before proceed");
            }
        }
    }

    private UniversalMenuRules() {
    }

    /** Descriptor for a screen; null screen fails closed (null). */
    public static Descriptor descriptorFor(Screen screen) {
        if (screen == null) {
            return null;
        }
        List<Action> actions = switch (screen) {
            case STARTUP, LOADING -> List.of();
            case MAIN_MENU -> List.of(Action.PLAY, Action.SETTINGS,
                    Action.EXIT_GAME);
            case PAUSE -> List.of(Action.RESUME, Action.QUICK_SETTINGS,
                    Action.EXIT_TO_MAIN_MENU);
            case QUICK_SETTINGS -> List.of(Action.BACK,
                    Action.EXIT_TO_MAIN_MENU, Action.EXIT_GAME);
            case ATLAS_MAP, SETTINGS -> List.of(Action.BACK,
                    Action.QUICK_SETTINGS);
        };
        return new Descriptor(screen, actions, MIN_TOUCH_TARGET_PX,
                true, true, false, false, true, true);
    }

    /** Home/guide opens Quick Settings, from any screen. */
    public static Screen homeButtonOpens() {
        return Screen.QUICK_SETTINGS;
    }

    /** Glyph + label for an action/device; unknown fails closed. */
    public static Prompt promptFor(Action action, Device device) {
        if (action == null) {
            return null;
        }
        Device d = device == null ? Device.TOUCH : device;
        String label = switch (action) {
            case PLAY -> "Play";
            case RESUME -> "Resume";
            case QUICK_SETTINGS -> "Quick Settings";
            case SETTINGS -> "Settings";
            case EXIT_TO_MAIN_MENU -> "Exit to Main Menu";
            case EXIT_GAME -> "Exit Game";
            case BACK -> "Back";
        };
        String glyph = switch (d) {
            case TOUCH -> label + " button";
            case GAMEPAD -> switch (action) {
                case PLAY, RESUME -> "A";
                case BACK, EXIT_TO_MAIN_MENU, EXIT_GAME -> "B";
                case QUICK_SETTINGS -> "Guide";
                case SETTINGS -> "Menu";
            };
            case KEYBOARD -> switch (action) {
                case PLAY, RESUME -> "Enter";
                case BACK, EXIT_TO_MAIN_MENU, EXIT_GAME -> "Esc";
                case QUICK_SETTINGS -> "Q";
                case SETTINGS -> "P";
            };
        };
        if (action == Action.QUICK_SETTINGS && d == Device.TOUCH) {
            glyph = "⌂ HOME";
        }
        return new Prompt(action, glyph, label, true);
    }

    /** Wrapping focus move; invalid input fails closed (-1). */
    public static int moveFocus(int index, int count, int delta) {
        if (count <= 0 || index < 0 || index >= count) {
            return -1;
        }
        return Math.floorMod(index + delta, count);
    }

    /**
     * Normalise possibly-forged settings. An OS reduced-motion flag
     * can never be overridden off in-menu (effective = OS or user).
     */
    public static Settings normalizeSettings(int fpsTarget,
            String qualityTier, double musicVolume, double sfxVolume,
            boolean muted, boolean osReducedMotion,
            boolean userReducedMotion, int touchTargetPx) {
        return new Settings(
                FPS_TARGETS.contains(fpsTarget) ? fpsTarget : 60,
                QUALITY_TIERS.contains(qualityTier) ? qualityTier : "auto",
                clampVolume(musicVolume), clampVolume(sfxVolume), muted,
                osReducedMotion || userReducedMotion,
                Math.max(MIN_TOUCH_TARGET_PX, touchTargetPx),
                true, false, false);
    }

    private static double clampVolume(double value) {
        if (!Double.isFinite(value)) {
            return 0.8;
        }
        return Math.min(1.0, Math.max(0.0, value));
    }

    /**
     * One exit decision. Confirm is per action and only where
     * unsaved progress is at risk; save runs before any exit.
     * Unknown/non-exit actions and screens fail closed.
     */
    public static ExitDecision evaluateExit(Action action, Screen screen,
            boolean hasUnsavedProgress, Action armedAction) {
        if (action != Action.EXIT_TO_MAIN_MENU
                && action != Action.EXIT_GAME) {
            return new ExitDecision(false, false, null, false, false,
                    false, "not-an-exit-action");
        }
        if (screen == null || screen == Screen.STARTUP
                || screen == Screen.LOADING) {
            return new ExitDecision(false, false, null, false, false,
                    false, "unknown-screen");
        }
        if (hasUnsavedProgress && armedAction != action) {
            return new ExitDecision(false, true, action, false, false,
                    false, "confirm-unsaved-progress");
        }
        return new ExitDecision(true, false, null, true, false, false,
                "exit-approved-save-first");
    }
}
