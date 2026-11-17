package com.platinum.core.adventure;

/** Pure guard for an owner-commanded companion attack target. */
public final class CompanionAttackRules {
    public static final double MAX_COMMAND_RANGE = 16.0D;

    private CompanionAttackRules() { }

    public static boolean mayCommandTarget(boolean hostile, boolean valid,
                                           boolean lineOfSight, boolean protectedArea,
                                           double distance) {
        return hostile && valid && lineOfSight && !protectedArea
                && Double.isFinite(distance) && distance >= 0.0D
                && distance <= MAX_COMMAND_RANGE;
    }
}
