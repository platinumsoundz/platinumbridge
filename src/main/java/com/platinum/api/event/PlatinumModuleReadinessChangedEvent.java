package com.platinum.api.event;

import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

import java.util.Objects;

/** Synchronous immutable snapshot emitted after a module lifecycle pass settles. */
public final class PlatinumModuleReadinessChangedEvent extends Event {
    private static final HandlerList HANDLERS = new HandlerList();

    private final String moduleId;
    private final String displayName;
    private final String previousState;
    private final String currentState;
    private final String reason;

    public PlatinumModuleReadinessChangedEvent(String moduleId, String displayName,
                                               String previousState, String currentState, String reason) {
        this.moduleId = requireText(moduleId, "moduleId");
        this.displayName = requireText(displayName, "displayName");
        this.previousState = requireText(previousState, "previousState");
        this.currentState = requireText(currentState, "currentState");
        this.reason = reason == null ? "" : reason;
    }

    public String getModuleId() { return moduleId; }
    public String getDisplayName() { return displayName; }
    public String getPreviousState() { return previousState; }
    public String getCurrentState() { return currentState; }
    public String getReason() { return reason; }

    private static String requireText(String value, String name) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(name + " is required.");
        return value;
    }

    @Override public HandlerList getHandlers() { return HANDLERS; }
    public static HandlerList getHandlerList() { return HANDLERS; }
}
