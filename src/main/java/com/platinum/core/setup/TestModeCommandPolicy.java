package com.platinum.core.setup;

import java.util.ArrayList;
import java.util.List;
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

    /** Safe, non-sensitive tab suggestions for the future TEST command surface. */
    public static List<String> suggestions(String commandName, String[] args) {
        if (commandName == null) return List.of();
        String command = normalise(commandName);
        String[] supplied = args == null ? new String[0] : args;
        String[] route;
        if ("setup".equals(command)) {
            route = supplied;
        } else if ("platinum".equals(command) && supplied.length > 0
                && "setup".equals(normalise(supplied[0]))) {
            route = java.util.Arrays.copyOfRange(supplied, 1, supplied.length);
        } else if ("platinum".equals(command) && supplied.length <= 1) {
            return filter(supplied.length == 0 ? "" : supplied[0], List.of("setup"));
        } else {
            return List.of();
        }

        if (route.length == 0) return List.of();
        if (route.length == 1) {
            return filter(route[0], List.of("catalogue", "wizard"));
        }
        String root = normalise(route[0]);
        if ("catalogue".equals(root) && route.length == 2) {
            return filter(route[1], List.of(
                    "all", "player", "moderator", "admin", "owner", "roles", "world", "diagnostics"));
        }
        if ("catalogue".equals(root) && route.length == 3) {
            return filter(route[2], List.of("1"));
        }
        if (!"wizard".equals(root)) return List.of();
        if (route.length == 2) {
            return filter(route[1], List.of(
                    "start", "resume", "status", "profile", "spawn", "respawn",
                    "answer", "preview", "cancel"));
        }
        String action = normalise(route[1]);
        if (route.length == 3) {
            return switch (action) {
                case "profile" -> filter(route[2], List.of(
                        "survival", "rpg", "town-community", "mini-games", "hardcore",
                        "prison", "skyblock", "creative", "custom"));
                case "spawn" -> filter(route[2], List.of("WORLD_SPAWN", "CUSTOM", "VILLAGE_HUB"));
                case "respawn" -> filter(route[2], List.of("WORLD_DEFAULT", "SERVER_SPAWN"));
                case "answer" -> filter(route[2], ServerSetupQuestionnaire.questions().stream()
                        .map(ServerSetupQuestionnaire.Question::id).toList());
                default -> List.of();
            };
        }
        if (route.length == 4 && "answer".equals(action)) {
            ServerSetupQuestionnaire.Question question =
                    ServerSetupQuestionnaire.Question.fromId(route[2]);
            return question == null ? List.of()
                    : filter(route[3], question.options().keySet().stream().sorted().toList());
        }
        return List.of();
    }

    private static List<String> filter(String prefix, List<String> values) {
        String needle = normalise(prefix);
        List<String> matches = new ArrayList<>();
        for (String value : values) {
            if (value.toLowerCase(Locale.ROOT).startsWith(needle)) matches.add(value);
        }
        return List.copyOf(matches);
    }

    private static boolean isAllowedSetup(String[] args) {
        if (args.length == 0) return false;
        String route = normalise(args[0]);
        if ("catalogue".equals(route)) {
            if (args.length < 1 || args.length > 3) return false;
            if (args.length >= 2 && !Set.of("all", "player", "moderator", "admin",
                    "owner", "roles", "world", "diagnostics").contains(normalise(args[1]))) {
                return false;
            }
            if (args.length == 3) {
                try {
                    if (Integer.parseInt(args[2]) < 1) return false;
                } catch (NumberFormatException invalidPage) {
                    return false;
                }
            }
            return true;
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
