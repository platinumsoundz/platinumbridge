package com.platinum.core.profile;

/**
 * Player-selected presentation defaults. Explicit per-channel preferences and
 * server feature gates always take precedence over these profile defaults.
 */
public enum InterfaceProfile {
    CLASSIC("Classic", true, true, true, true, false),
    COMPACT("Compact", true, true, false, false, false),
    RPG("RPG", true, true, true, true, false),
    MINIMAL("Minimal", false, false, false, false, false),
    ACCESSIBILITY("Accessibility", true, true, false, false, true);

    private final String displayName;
    private final boolean sidebar;
    private final boolean health;
    private final boolean nameplates;
    private final boolean mobTracker;
    private final boolean reducedMotion;

    InterfaceProfile(String displayName, boolean sidebar, boolean health,
                     boolean nameplates, boolean mobTracker, boolean reducedMotion) {
        this.displayName = displayName;
        this.sidebar = sidebar;
        this.health = health;
        this.nameplates = nameplates;
        this.mobTracker = mobTracker;
        this.reducedMotion = reducedMotion;
    }

    public String displayName() { return displayName; }
    public boolean sidebarDefault() { return sidebar; }
    public boolean healthDefault() { return health; }
    public boolean nameplatesDefault() { return nameplates; }
    public boolean mobTrackerDefault() { return mobTracker; }
    public boolean reducedMotionDefault() { return reducedMotion; }

    public InterfaceProfile next() {
        InterfaceProfile[] values = values();
        return values[(ordinal() + 1) % values.length];
    }
}
