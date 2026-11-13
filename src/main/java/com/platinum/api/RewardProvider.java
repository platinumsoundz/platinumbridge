package com.platinum.api;

import org.bukkit.entity.Player;
import java.util.Map;

/**
 * Legacy reward hook retained for existing integrations.
 *
 * <p>New integrations should prefer the versioned, read-only {@link PlatinumApi}
 * for discovery and capability checks. This callback may perform side effects;
 * callers should treat the context map as read-only. Implementations should
 * override {@link #providerId()} with a stable identifier rather than relying
 * on the default Java class name.</p>
 */
public interface RewardProvider {

    /** Stable diagnostic identifier; implementations may override this. */
    default String providerId() {
        return getClass().getName();
    }

    /**
     * Determines if the specific provider should grant rewards for the given trigger.
     * * @param player The player involved in the event.
     * @param triggerType The type of event (e.g., "LEVEL_UP", "QUEST_COMPLETE").
     * @return true if rewards should be processed.
     */
    boolean shouldReward(Player player, String triggerType);

    /**
     * Executes the reward logic.
     * * @param player The player receiving the rewards.
     * @param context Additional metadata (e.g., level reached, quest ID).
     */
    void grantRewards(Player player, Map<String, Object> context);
}