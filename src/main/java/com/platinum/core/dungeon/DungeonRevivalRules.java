package com.platinum.core.dungeon;

/** Pure policy for one checkpoint revival per participant per run. */
public final class DungeonRevivalRules {
    private DungeonRevivalRules() { }

    public static boolean mayRevive(String checkpointId, boolean alreadyUsed) {
        return checkpointId != null && !checkpointId.isBlank() && !alreadyUsed;
    }
}
