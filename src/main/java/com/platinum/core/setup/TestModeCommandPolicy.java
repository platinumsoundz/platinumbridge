package com.platinum.core.setup;

import java.util.Locale;
import java.util.Set;

/**
 * Restricts the command surface while a future isolated Test Mode is active.
 *
 * <p>This is a second-line command guard, not an activation mechanism. The
 * ModuleRegistry still rejects TEST scope until the complete isolation
 * assessment is integrated. Only owner setup-session controls, the safe
 * safe catalogue are permitted here. Separate diagnostic commands are blocked</p>
 */
public final class TestModeCommandPolicy {

    private static final Set<String> WIZARD_ACTIONS =
            Set.of("start", "resume", "status", "profile", "spawn", "respawn",
                    "answer", "preview", "cancel");

    private TestModeCommandPolicy() { }

    public static boolean isAllowed(String commandName, String[] args) {
        if (commandName == null) return false;
        String command = commandName.trim().toLowerCase(Locale.ROOT);
        String[] arguments = args == null ? new String[0] : args;

        if ("setup".equals(command)) {
            return isAllowedSetup(arguments);
        }
        if (!"platinum".equals(command) || arguments.length == 0) {
            return false;
        }
        if ("setup".equals(normalise(arguments[0]))) {
            String[] setupArguments = java.util.Arrays.copyOfRange(arguments, 1, arguments.length);
            return isAllowedSetup(setupArguments);
        }
        return false;
    }

    private static boolean isAllowedSetup(String[] args) {
        if (args.length == 0) return false;
        String route = normalise(args[0]);
        if ("catalogue".equals(route)) {
            return args.length >= 1 && args.length <= 3;
        }
        if (!"wizard".equals(route) || args.length < 2) return false;

        String action = normalise(args[1]);
        if (!WIZARD_ACTIONS.contains(action)) return false;
        return switch (action) {
            case "start", "resume", "status", "preview", "cancel" -> args.length == 2;
            case "profile", "spawn", "respawn" -> args.length == 3;
            case "answer" -> args.length == 4;
            default -> false;
        };
    }

    private static String normalise(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }
}
