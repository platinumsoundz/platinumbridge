package com.platinum.core.profile;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class PlayerProfileStoreTest {

    @TempDir
    Path temporaryDirectory;

    @Test
    void refusesToTreatDamagedOrMismatchedProfilesAsBackupSources() throws IOException {
        UUID playerId = UUID.randomUUID();
        Path valid = temporaryDirectory.resolve("valid.yml");
        Files.writeString(valid, "schema-version: 4\nplayer-uuid: " + playerId + "\n");
        assertTrue(PlayerProfileStore.isValidProfileFile(valid, playerId));

        Path mismatched = temporaryDirectory.resolve("mismatched.yml");
        Files.writeString(mismatched, "schema-version: 4\nplayer-uuid: " + UUID.randomUUID() + "\n");
        assertFalse(PlayerProfileStore.isValidProfileFile(mismatched, playerId));

        Path damaged = temporaryDirectory.resolve("damaged.yml");
        Files.writeString(damaged, "schema-version: [unterminated");
        assertFalse(PlayerProfileStore.isValidProfileFile(damaged, playerId));
    }

    @Test
    void migratesOnlyLegacyCountersThatAreExactlyRepresentableAsDoubles() {
        assertTrue(PlayerProfileStore.isSafelyMigratableLegacyCounter(9_007_199_254_740_992D));
        assertTrue(PlayerProfileStore.isSafelyMigratableLegacyCounter(125.0D));
        assertFalse(PlayerProfileStore.isSafelyMigratableLegacyCounter(9_007_199_254_740_994D));
        assertFalse(PlayerProfileStore.isSafelyMigratableLegacyCounter(12.5D));
        assertFalse(PlayerProfileStore.isSafelyMigratableLegacyCounter(-1.0D));
        assertFalse(PlayerProfileStore.isSafelyMigratableLegacyCounter(Double.NaN));
    }

    @Test
    void restoresNestedLongCounterPathsWithoutFloatingPointConversion() {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("counters.skills.mining.experience", 9_007_199_254_740_993L);
        Map<String, Long> restored =
                PlayerProfileStore.flattenLongCounters(yaml.getConfigurationSection("counters"));
        assertEquals(9_007_199_254_740_993L, restored.get("skills.mining.experience"));
    }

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
