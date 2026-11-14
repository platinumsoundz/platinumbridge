package com.platinum.core.dungeon;

/** Bounded reconnect grace policy for non-leader dungeon participants. */
public final class DungeonReconnectRules {
    public static final long GRACE_MILLIS = 120_000L;

    private DungeonReconnectRules() { }

    public static boolean graceExpired(long disconnectedAt, long now) {
        return disconnectedAt < 0L || now < disconnectedAt
                || now - disconnectedAt >= GRACE_MILLIS;
    }
}
