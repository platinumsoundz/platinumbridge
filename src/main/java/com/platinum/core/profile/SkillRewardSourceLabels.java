package com.platinum.core.profile;

import java.util.Map;

/**
 * Player-facing explanations for the stable skill reward-source identifiers.
 * These labels deliberately describe the action rather than exposing internal event IDs.
 */
public final class SkillRewardSourceLabels {
    private static final Map<String, String> LABELS = Map.ofEntries(
            Map.entry("projectile.hit", "Landing a successful bow or projectile hit on a living target"),
            Map.entry("mob-kill.hostile", "Defeating an eligible naturally spawned hostile mob"),
            Map.entry("boss.contribution", "Contributing to an eligible boss encounter"),
            Map.entry("damage.defended", "Taking eligible combat damage from a player or hostile mob"),
            Map.entry("block-break.farming", "Harvesting eligible crops"),
            Map.entry("block-break.foraging", "Gathering eligible natural wood, leaves or plants"),
            Map.entry("block-break.mining", "Mining eligible natural resources"),
            Map.entry("fishing.catch", "Catching an eligible item while fishing"),
            Map.entry("block-break.excavation", "Digging eligible natural excavation resources"),
            Map.entry("movement.milestone", "Reaching a valid movement-distance milestone"),
            Map.entry("potion.brew", "Completing an eligible potion brew"),
            Map.entry("potion.throw", "Throwing an eligible splash or lingering potion"),
            Map.entry("potion.consume", "Drinking an eligible potion"),
            Map.entry("item.enchant", "Applying an eligible enchantment to an item")
    );

    private SkillRewardSourceLabels() { }

    /**
     * Returns a readable action label. Unknown IDs remain visible for diagnostics,
     * but are never silently presented as a supported gameplay action.
     */
    public static String describe(String sourceId) {
        if (sourceId == null || sourceId.isBlank()) return "Unspecified reward source";
        String normalized = sourceId.trim().toLowerCase(java.util.Locale.ROOT);
        return LABELS.getOrDefault(normalized, "Unrecognised reward source (" + normalized + ")");
    }

    public static boolean isKnown(String sourceId) {
        return sourceId != null && LABELS.containsKey(sourceId.trim().toLowerCase(java.util.Locale.ROOT));
    }
}
