package com.platinum.api.event;

import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Immutable notification emitted after the shared encounter ledger commits a boss defeat.
 * Contributions are a snapshot; this event does not imply that optional rewards were granted.
 */
public final class PlatinumBossDefeatedEvent extends Event {
    private static final HandlerList HANDLERS = new HandlerList();

    private final String bossType;
    private final UUID entityId;
    private final UUID worldId;
    private final Map<UUID, Double> contributions;

    public PlatinumBossDefeatedEvent(String bossType, UUID entityId, UUID worldId,
                                     Map<UUID, Double> contributions) {
        this.bossType = normalizeBossType(bossType);
        this.entityId = Objects.requireNonNull(entityId, "entityId");
        this.worldId = Objects.requireNonNull(worldId, "worldId");
        Objects.requireNonNull(contributions, "contributions");
        if (contributions.size() > 128) {
            throw new IllegalArgumentException("Too many boss contributors.");
        }
        Map<UUID, Double> snapshot = new LinkedHashMap<>();
        contributions.forEach((playerId, amount) -> {
            Objects.requireNonNull(playerId, "contributor UUID");
            if (amount == null || !Double.isFinite(amount) || amount <= 0.0D) {
                throw new IllegalArgumentException("Contribution values must be finite and positive.");
            }
            snapshot.put(playerId, amount);
        });
        this.contributions = Map.copyOf(snapshot);
    }

    private static String normalizeBossType(String value) {
        if (value == null) throw new IllegalArgumentException("Boss type is required.");
        String normalized = value.trim().toLowerCase(java.util.Locale.ROOT);
        if (!normalized.matches("[a-z0-9][a-z0-9_-]{0,63}")) {
            throw new IllegalArgumentException("Invalid boss type.");
        }
        return normalized;
    }

    public String getBossType() { return bossType; }
    public UUID getEntityId() { return entityId; }
    public UUID getWorldId() { return worldId; }
    public Map<UUID, Double> getContributions() { return contributions; }

    @Override public HandlerList getHandlers() { return HANDLERS; }
    public static HandlerList getHandlerList() { return HANDLERS; }
}
