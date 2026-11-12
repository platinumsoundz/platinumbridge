package com.platinum.api.event;

import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

import java.util.Objects;

/**
 * Synchronous, cancellable event fired after Platinum's built-in ability checks
 * and immediately before the ability action is executed.
 */
public final class PlatinumAbilityPreActivateEvent extends Event implements Cancellable {
    private static final HandlerList HANDLERS = new HandlerList();

    private final Player player;
    private final String abilityId;
    private boolean cancelled;

    public PlatinumAbilityPreActivateEvent(Player player, String abilityId) {
        this.player = Objects.requireNonNull(player, "player");
        this.abilityId = Objects.requireNonNull(abilityId, "abilityId");
    }

    public Player getPlayer() { return player; }
    public String getAbilityId() { return abilityId; }

    @Override public boolean isCancelled() { return cancelled; }
    @Override public void setCancelled(boolean cancelled) { this.cancelled = cancelled; }
    @Override public HandlerList getHandlers() { return HANDLERS; }
    public static HandlerList getHandlerList() { return HANDLERS; }
}
