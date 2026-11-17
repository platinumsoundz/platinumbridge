package com.platinum.core.adventure;

/** State-transition guards shared by companion menus and commands. */
public final class CompanionManagementRules {
    private CompanionManagementRules() { }

    public static boolean maySummon(CompanionRoster.State state, int activeCount, int activeLimit) {
        return state == CompanionRoster.State.STABLED
                && activeCount >= 0
                && activeCount < CompanionRosterRules.clampLimit(activeLimit);
    }

    public static boolean mayStable(CompanionRoster.State state) {
        return state == CompanionRoster.State.ACTIVE;
    }

    public static boolean mayRename(CompanionRoster.State state) {
        return state == CompanionRoster.State.ACTIVE || state == CompanionRoster.State.STABLED;
    }

    public static boolean mayRelease(CompanionRoster.State state) {
        return state == CompanionRoster.State.ACTIVE || state == CompanionRoster.State.STABLED;
    }

    public static boolean mayProgress(CompanionRoster.State state) {
        return state == CompanionRoster.State.ACTIVE;
    }
}
