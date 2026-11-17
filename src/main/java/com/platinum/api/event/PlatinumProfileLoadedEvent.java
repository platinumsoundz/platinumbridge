package com.platinum.api.event;

import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

import java.util.Objects;
import java.util.UUID;

/** Fired after a player's profile has loaded and its session metadata was saved successfully. */
public final class PlatinumProfileLoadedEvent extends Event {
    private static final HandlerList HANDLERS = new HandlerList();

    private final UUID playerId;
    private final boolean newlyCreated;
    private final boolean recoveredFromBackup;
    private final int level;
    private final long totalExperience;

    public PlatinumProfileLoadedEvent(UUID playerId, boolean newlyCreated,
                                      boolean recoveredFromBackup, int level, long totalExperience) {
        this.playerId = Objects.requireNonNull(playerId, "playerId");
        if (level < 1) throw new IllegalArgumentException("level must be positive.");
        if (totalExperience < 0L) throw new IllegalArgumentException("totalExperience cannot be negative.");
        this.newlyCreated = newlyCreated;
        this.recoveredFromBackup = recoveredFromBackup;
        this.level = level;
        this.totalExperience = totalExperience;
    }

    public UUID getPlayerId() { return playerId; }
    public boolean isNewlyCreated() { return newlyCreated; }
    public boolean isRecoveredFromBackup() { return recoveredFromBackup; }
    public int getLevel() { return level; }
    public long getTotalExperience() { return totalExperience; }

    @Override public HandlerList getHandlers() { return HANDLERS; }
    public static HandlerList getHandlerList() { return HANDLERS; }
}
