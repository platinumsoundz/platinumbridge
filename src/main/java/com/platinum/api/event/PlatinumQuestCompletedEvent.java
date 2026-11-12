package com.platinum.api.event;

import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

import java.util.Objects;

/** Synchronous notification emitted only after a quest reward transaction commits. */
public final class PlatinumQuestCompletedEvent extends Event {
    private static final HandlerList HANDLERS = new HandlerList();

    private final Player player;
    private final String questId;
    private final String title;
    private final int rewardExperience;

    public PlatinumQuestCompletedEvent(Player player, String questId, String title, int rewardExperience) {
        this.player = Objects.requireNonNull(player, "player");
        this.questId = Objects.requireNonNull(questId, "questId");
        this.title = Objects.requireNonNull(title, "title");
        if (rewardExperience < 0) throw new IllegalArgumentException("rewardExperience cannot be negative.");
        this.rewardExperience = rewardExperience;
    }

    public Player getPlayer() { return player; }
    public String getQuestId() { return questId; }
    public String getTitle() { return title; }
    public int getRewardExperience() { return rewardExperience; }

    @Override public HandlerList getHandlers() { return HANDLERS; }
    public static HandlerList getHandlerList() { return HANDLERS; }
}
