package com.platinum.core.encounter;

/** Pure limits shared by boss, mini-boss, horde, dungeon, arena and wave encounters. */
public final class EncounterRules {
    public static final int MAXIMUM_ACTIVE = 64;
    public static final int MAXIMUM_HISTORY = 2_000;
    public static final int MAXIMUM_PARTICIPANTS = 100;
    public static final double MAXIMUM_DAMAGE_PER_HIT = 1_000_000.0D;

    private EncounterRules() { }

    /** Only persisted world-event hordes may resume after a restart; boss fights must restart cleanly. */
    public static boolean mayResume(EncounterDirector.Type type, EncounterDirector.State state) {
        return type == EncounterDirector.Type.HORDE && state == EncounterDirector.State.INTERRUPTED;
    }

    public static double acceptedDamage(double damage) {
        if (!Double.isFinite(damage) || damage <= 0.0D) return 0.0D;
        return Math.min(MAXIMUM_DAMAGE_PER_HIT, damage);
    }

    public static boolean mayAddParticipant(int currentParticipants, boolean alreadyPresent) {
        return alreadyPresent || Math.max(0, currentParticipants) < MAXIMUM_PARTICIPANTS;
    }

    public static boolean telegraphReady(long nowMillis, long previousMillis, long cooldownMillis) {
        if (nowMillis < 0L || previousMillis < 0L) return false;
        long cooldown = Math.max(1_000L, Math.min(120_000L, cooldownMillis));
        return previousMillis == 0L || nowMillis >= previousMillis
                && nowMillis - previousMillis >= cooldown;
    }
}
