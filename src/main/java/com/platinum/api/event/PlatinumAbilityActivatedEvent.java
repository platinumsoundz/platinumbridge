package com.platinum.api.event;

import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

import java.util.Objects;

/** Synchronous notification fired after an ability action succeeds. */
public final class PlatinumAbilityActivatedEvent extends Event {
    private static final HandlerList HANDLERS = new HandlerList();

    private final Player player;
    private final String abilityId;
    private final long cooldownMillis;

    public PlatinumAbilityActivatedEvent(Player player, String abilityId, long cooldownMillis) {
        this.player = Objects.requireNonNull(player, "player");
        this.abilityId = Objects.requireNonNull(abilityId, "abilityId");
        if (cooldownMillis < 0L) throw new IllegalArgumentException("cooldownMillis cannot be negative.");
        this.cooldownMillis = cooldownMillis;
    }

    public Player getPlayer() { return player; }
    public String getAbilityId() { return abilityId; }
    public long getCooldownMillis() { return cooldownMillis; }

    @Override public HandlerList getHandlers() { return HANDLERS; }
    public static HandlerList getHandlerList() { return HANDLERS; }
}
