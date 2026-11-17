package com.platinum.core.profession;

import java.util.Map;

/** Player-facing names and honest descriptions of the native profession reward loops. */
public final class ProfessionProgressionLabels {
    private record Label(String name, String activity) { }

    private static final Map<String, Label> LABELS = Map.ofEntries(
            Map.entry("alchemist", new Label("Alchemist", "Craft eligible potions, drink them or throw splash/lingering potions")),
            Map.entry("blacksmith", new Label("Blacksmith", "Craft eligible weapons, tools and armour, smelt ingots, and complete anvil or smithing upgrades")),
            Map.entry("chef", new Label("Chef", "Craft food and collect cooked food from furnaces")),
            Map.entry("enchanting", new Label("Enchanter", "Apply eligible enchantments to items")),
            Map.entry("engineer", new Label("Engineer", "Craft redstone machinery and collect eligible refined materials")),
            Map.entry("explorer", new Label("Explorer", "Discover new chunks while travelling; exploration awards have a cooldown")),
            Map.entry("farmer", new Label("Farmer", "Harvest fully grown crops; planted crops count once they mature")),
            Map.entry("fisher", new Label("Fisher", "Catch fish while fishing")),
            Map.entry("forager", new Label("Forager", "Gather natural leaves")),
            Map.entry("hunter", new Label("Hunter", "Defeat eligible naturally spawned hostile mobs")),
            Map.entry("merchant", new Label("Merchant", "Complete eligible marketplace commerce transactions")),
            Map.entry("miner", new Label("Miner", "Mine eligible natural ores and raw-resource blocks")),
            Map.entry("woodcutter", new Label("Woodcutter", "Gather natural logs, wood, stems and hyphae"))
    );

    private ProfessionProgressionLabels() { }

    public static String displayName(String professionId) {
        Label label = lookup(professionId);
        return label == null ? fallback(professionId) : label.name();
    }

    public static String activity(String professionId) {
        Label label = lookup(professionId);
        return label == null ? "No player-facing activity description is registered yet."
                : label.activity();
    }

    public static boolean isKnown(String professionId) {
        return lookup(professionId) != null;
    }

    private static Label lookup(String professionId) {
        if (professionId == null || professionId.isBlank()) return null;
        return LABELS.get(professionId.trim().toLowerCase(java.util.Locale.ROOT));
    }

    private static String fallback(String professionId) {
        if (professionId == null || professionId.isBlank()) return "Unknown profession";
        String normalized = professionId.trim().replace('_', ' ').replace('-', ' ');
        return normalized.substring(0, 1).toUpperCase(java.util.Locale.ROOT) + normalized.substring(1);
    }
}
