package com.platinum.core.setup;

import java.util.Locale;
import java.util.Set;

/**
 * Restricts the command surface while a future isolated Test Mode is active.
 *
 * <p>This is a second-line command guard, not an activation mechanism. The
 * ModuleRegistry still rejects TEST scope until the complete isolation
 * assessment is integrated. Only owner setup-session controls, the safe
 * catalogue and read-only diagnostic entry points are permitted here.</p>
 */
public final class TestModeCommandPolicy {

    private static final Set<String> READ_ONLY_ROOTS =
            Set.of("diagnostics", "health", "modules", "platform", "plugins");
    private static final Set<String> SETUP_ACTIONS =
            Set.of("start", "resume", "status", "answer", "preview", "cancel", "catalogue");

    private TestModeCommandPolicy() { }

    public static boolean isAllowed(String commandName, String[] args) {
        if (commandName == null) return false;
        String command = commandName.trim().toLowerCase(Locale.ROOT);
        String[] arguments = args == null ? new String[0] : args;

        if (READ_ONLY_ROOTS.contains(command)) {
            return arguments.length == 0;
        }
        if ("setup".equals(command)) {
            return isAllowedSetup(arguments);
        }
        if (!"platinum".equals(command)) {
            return false;
        }
        if (arguments.length == 0) return false;

        String root = normalise(arguments[0]);
        if (READ_ONLY_ROOTS.contains(root)) return arguments.length == 1;
        if ("setup".equals(root)) {
            String[] setupArguments = java.util.Arrays.copyOfRange(arguments, 1, arguments.length);
            return isAllowedSetup(setupArguments);
        }
        return false;
    }

    private static boolean isAllowedSetup(String[] args) {
        if (args.length == 0) return false;
        return SETUP_ACTIONS.contains(normalise(args[0]));
    }

    private static String normalise(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }
}
