package com.platinum.core.profile;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PlayerProfileStoreTest {

    @Test
    void restoresNestedStatisticPathsAsDottedProfileKeys() {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("statistics.movement.distance", 125.75D);
        yaml.set("statistics.combat.hostile_mobs_killed", 9.0D);
        yaml.set("statistics.progression.mob_kill.last_award_at", 1_800_000_000_000D);

        Map<String, Double> restored =
                PlayerProfileStore.flattenStatistics(yaml.getConfigurationSection("statistics"));

        assertEquals(125.75D, restored.get("movement.distance"));
        assertEquals(9.0D, restored.get("combat.hostile_mobs_killed"));
        assertEquals(1_800_000_000_000D,
                restored.get("progression.mob_kill.last_award_at"));
    }
}
