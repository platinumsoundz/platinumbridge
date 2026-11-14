package com.platinum.core.community;

/** Bounded plain-text validation for the session-scoped party chat channel. */
public final class PartyChatRules {
    private PartyChatRules() { }

    public static String clean(String message) {
        return message == null ? "" : message.replaceAll("[\\p{Cntrl}]", " ").trim();
    }

    public static boolean valid(String message) {
        return message != null && !message.isBlank() && message.length() <= 300;
    }
}
