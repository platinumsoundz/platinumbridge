package com.platinum.core.combat;

import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Bounded in-memory combat-tag tracker; expiry timestamps are also profile-backed. */
public final class CombatTagService {
    public static final String PROFILE_EXPIRY_KEY = "combat.tag-until-ms";
    private final long durationMillis;
    private final Map<UUID, Long> expiry = new HashMap<>();

    public CombatTagService(long durationMillis) {
        if (durationMillis < 1_000L || durationMillis > 600_000L) {
            throw new IllegalArgumentException("Combat tag duration must be between 1 and 600 seconds.");
        }
        this.durationMillis = durationMillis;
    }

    public long tag(Player player, long nowMillis) {
        if (player == null) throw new IllegalArgumentException("Player is required.");
        long until = Math.addExact(nowMillis, durationMillis);
        if (expiry.size() > 20_000) expiry.entrySet().removeIf(entry -> entry.getValue() <= nowMillis);
        expiry.merge(player.getUniqueId(), until, Math::max);
        return expiry.get(player.getUniqueId());
    }

    public boolean isTagged(UUID playerId, long nowMillis) {
        Long until = expiry.get(playerId);
        if (until == null) return false;
        if (until <= nowMillis) {
            expiry.remove(playerId);
            return false;
        }
        return true;
    }

    public long restore(UUID playerId, long storedUntil, long nowMillis) {
        if (storedUntil <= nowMillis) {
            expiry.remove(playerId);
            return 0L;
        }
        expiry.put(playerId, storedUntil);
        return storedUntil;
    }

    public long expiresAt(UUID playerId) {
        return expiry.getOrDefault(playerId, 0L);
    }

    public void clear(UUID playerId) {
        expiry.remove(playerId);
    }
}
