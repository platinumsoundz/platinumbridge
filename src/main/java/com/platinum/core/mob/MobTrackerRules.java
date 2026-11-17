package com.platinum.core.mob;

import java.util.Locale;

/** Pure visibility-memory and target-priority policy for per-viewer mob bars. */
public final class MobTrackerRules {
    private MobTrackerRules() { }

    public static boolean shouldTrack(boolean currentlyVisible, long spottedUntil,
                                      long engagedUntil, long nowMillis) {
        return currentlyVisible || spottedUntil > nowMillis || engagedUntil > nowMillis;
    }

    public static int priority(String rank, boolean engaged) {
        int rankPriority = switch (rank == null ? "" : rank.trim().toLowerCase(Locale.ROOT)) {
            case "boss" -> 5;
            case "champion" -> 4;
            case "elite" -> 3;
            case "veteran" -> 2;
            case "hardened" -> 1;
            default -> 0;
        };
        return rankPriority * 10 + (engaged ? 1 : 0);
    }
}
