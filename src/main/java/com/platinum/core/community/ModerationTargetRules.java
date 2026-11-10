package com.platinum.core.community;

/** Prevents moderators from using peer-level actions against staff roles. */
public final class ModerationTargetRules {
    private ModerationTargetRules() { }

    public static boolean isProtectedStaff(boolean operator, boolean administrator,
                                           boolean developer, boolean moderator) {
        return operator || administrator || developer || moderator;
    }

    public static boolean mayAct(boolean actorHasAdminOverride, boolean targetIsProtectedStaff) {
        return actorHasAdminOverride || !targetIsProtectedStaff;
    }
}
