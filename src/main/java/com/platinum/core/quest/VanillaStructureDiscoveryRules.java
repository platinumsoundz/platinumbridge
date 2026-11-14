package com.platinum.core.quest;

import java.util.Map;

/**
 * Allowlist of vanilla advancement outcomes that reliably indicate a landmark
 * journey. Unknown and third-party advancements never advance Platinum quests.
 */
public final class VanillaStructureDiscoveryRules {
    private static final Map<String, String> LANDMARKS = Map.of(
            "minecraft:nether/find_fortress", "nether_fortress",
            "minecraft:nether/loot_bastion", "bastion_remnant",
            "minecraft:end/elytra", "end_city",
            "minecraft:end/enter_end_gateway", "end_gateway",
            "minecraft:story/follow_ender_eye", "stronghold");

    private VanillaStructureDiscoveryRules() {
    }

    public static String landmarkId(String advancementKey) {
        if (advancementKey == null) return null;
        return LANDMARKS.get(advancementKey.trim().toLowerCase(java.util.Locale.ROOT));
    }
}
