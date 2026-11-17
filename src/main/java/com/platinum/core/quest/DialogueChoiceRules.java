package com.platinum.core.quest;

import java.util.OptionalInt;

/** Pure, bounded parser for player replies to a numbered dialogue prompt. */
public final class DialogueChoiceRules {
    private DialogueChoiceRules() { }

    public static OptionalInt parse(String message, int availableChoices) {
        if (message == null || availableChoices < 1 || availableChoices > 6) {
            return OptionalInt.empty();
        }
        String value = message.trim();
        if (!value.matches("[1-6]")) return OptionalInt.empty();
        int index = value.charAt(0) - '1';
        return index < availableChoices ? OptionalInt.of(index) : OptionalInt.empty();
    }
}
