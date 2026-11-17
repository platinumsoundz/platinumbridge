package com.platinum.api.event;

import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

import java.util.Objects;

/** Synchronous notification emitted only after a daily/weekly challenge reward commits. */
public final class PlatinumChallengeCompletedEvent extends Event {
    private static final HandlerList HANDLERS = new HandlerList();

    private final Player player;
    private final String challengeId;
    private final String title;
    private final String period;
    private final long rewardExperience;

    public PlatinumChallengeCompletedEvent(Player player, String challengeId, String title,
                                            String period, long rewardExperience) {
        this.player = Objects.requireNonNull(player, "player");
        this.challengeId = Objects.requireNonNull(challengeId, "challengeId");
        this.title = Objects.requireNonNull(title, "title");
        this.period = Objects.requireNonNull(period, "period");
        if (rewardExperience < 0L) throw new IllegalArgumentException("rewardExperience cannot be negative.");
        this.rewardExperience = rewardExperience;
    }

    public Player getPlayer() { return player; }
    public String getChallengeId() { return challengeId; }
    public String getTitle() { return title; }
    public String getPeriod() { return period; }
    public long getRewardExperience() { return rewardExperience; }

    @Override public HandlerList getHandlers() { return HANDLERS; }
    public static HandlerList getHandlerList() { return HANDLERS; }
}
