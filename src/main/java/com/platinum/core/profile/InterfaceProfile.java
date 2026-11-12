package com.platinum.core.profile;

/**
 * Player-selected presentation defaults. Explicit per-channel preferences and
 * server feature gates always take precedence over these profile defaults.
 */
public enum InterfaceProfile {
    CLASSIC("Classic", true, true, true, true),
    COMPACT("Compact", true, true, false, false),
    RPG("RPG", true, true, true, true),
    MINIMAL("Minimal", false, false, false, false),
    ACCESSIBILITY("Accessibility", true, true, false, false);

    private final String displayName;
    private final boolean sidebar;
    private final boolean health;
    private final boolean nameplates;
    private final boolean mobTracker;

    InterfaceProfile(String displayName, boolean sidebar, boolean health,
                     boolean nameplates, boolean mobTracker) {
        this.displayName = displayName;
        this.sidebar = sidebar;
        this.health = health;
        this.nameplates = nameplates;
        this.mobTracker = mobTracker;
    }

    public String displayName() { return displayName; }
    public boolean sidebarDefault() { return sidebar; }
    public boolean healthDefault() { return health; }
    public boolean nameplatesDefault() { return nameplates; }
    public boolean mobTrackerDefault() { return mobTracker; }

    public InterfaceProfile next() {
        InterfaceProfile[] values = values();
        return values[(ordinal() + 1) % values.length];
    }
}
