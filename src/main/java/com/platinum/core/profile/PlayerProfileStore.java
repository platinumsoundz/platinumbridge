package com.platinum.core.profile;

import com.platinum.core.content.ContentId;
import com.platinum.core.sleeve.SleeveIds;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * File-backed profile persistence. All methods are synchronous and must be
 * called from the server thread until an asynchronous storage adapter is added.
 */
public final class PlayerProfileStore {

    private final JavaPlugin plugin;
    private final Path profileDirectory;

    public PlayerProfileStore(JavaPlugin plugin) {
        this.plugin = plugin;
        this.profileDirectory = plugin.getDataFolder().toPath().resolve("profiles");
    }

    public PlayerProfile load(UUID playerId) throws IOException {
        Files.createDirectories(profileDirectory);
        Path file = profilePath(playerId);
        if (!Files.exists(file)) {
            return new PlayerProfile(playerId);
        }

        YamlConfiguration yaml = new YamlConfiguration();
        try {
            yaml.load(file.toFile());
        } catch (InvalidConfigurationException exception) {
            throw new IOException("Profile file is invalid YAML: " + file, exception);
        }
        String storedId = yaml.getString("player-uuid");
        if (storedId != null && !playerId.toString().equalsIgnoreCase(storedId)) {
            throw new IOException("Profile UUID mismatch in file " + file + ".");
        }
        int schema = yaml.getInt("schema-version", 0);
        if (schema > PlayerProfile.CURRENT_SCHEMA_VERSION) {
            throw new IOException("Profile " + playerId + " uses newer schema " + schema
                    + "; this plugin supports " + PlayerProfile.CURRENT_SCHEMA_VERSION + ".");
        }

        // Schema 0 is the initial unversioned format. Schemas 0-2 remain readable;
        // Sleeve and explicit ability-lock fields are optional in older profiles.
        long experience = Math.max(0L, yaml.getLong("progression.experience", 0L));
        int level = Math.max(1, yaml.getInt("progression.level", 1));

        Set<String> abilities = new LinkedHashSet<>(
                yaml.getStringList("progression.unlocked-abilities"));
        Set<String> lockedAbilities = new LinkedHashSet<>(
                yaml.getStringList("progression.locked-abilities"));

        ConfigurationSection stats = yaml.getConfigurationSection("statistics");
        Map<String, Double> statistics = flattenStatistics(stats);

        Set<ContentId> ownedSleeves = new LinkedHashSet<>();
        for (String storedSleeveId : yaml.getStringList("progression.owned-sleeves")) {
            try {
                ContentId sleeveId = ContentId.parse(storedSleeveId);
                if (SleeveIds.isCanonicalSleeve(sleeveId)) {
                    ownedSleeves.add(sleeveId);
                } else {
                    plugin.getLogger().warning("Ignoring non-canonical Sleeve ID in profile " + playerId);
                }
            } catch (IllegalArgumentException invalidId) {
                plugin.getLogger().warning("Ignoring invalid Sleeve ID in profile " + playerId);
            }
        }

        ContentId equippedSleeve = null;
        String storedEquippedSleeve = yaml.getString("progression.equipped-sleeve");
        if (storedEquippedSleeve != null && !storedEquippedSleeve.isBlank()) {
            try {
                ContentId parsed = ContentId.parse(storedEquippedSleeve);
                if (ownedSleeves.contains(parsed)) {
                    equippedSleeve = parsed;
                } else {
                    plugin.getLogger().warning("Ignoring equipped Sleeve not owned by profile " + playerId);
                }
            } catch (IllegalArgumentException invalidId) {
                plugin.getLogger().warning("Ignoring invalid equipped Sleeve ID in profile " + playerId);
            }
        }

        return new PlayerProfile(playerId, experience, level, abilities, statistics,
                ownedSleeves, lockedAbilities, equippedSleeve);
    }


    /**
     * Reads dotted statistic IDs from nested YAML sections without dropping
     * their parent path. For example statistics.movement.distance is restored
     * as the profile key movement.distance.
     */
    static Map<String, Double> flattenStatistics(ConfigurationSection stats) {
        Map<String, Double> flattened = new LinkedHashMap<>();
        if (stats == null) {
            return flattened;
        }
        for (String key : stats.getKeys(true)) {
            if (stats.isConfigurationSection(key)) {
                continue;
            }
            Object raw = stats.get(key);
            if (raw instanceof Number number) {
                double value = number.doubleValue();
                if (Double.isFinite(value)) {
                    flattened.put(key, value);
                }
            }
        }
        return flattened;
    }

    public void save(PlayerProfile profile) throws IOException {
        Files.createDirectories(profileDirectory);
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("schema-version", PlayerProfile.CURRENT_SCHEMA_VERSION);
        yaml.set("player-uuid", profile.playerId().toString());
        yaml.set("progression.experience", profile.experience());
        yaml.set("progression.level", profile.level());
        yaml.set("progression.unlocked-abilities", new java.util.ArrayList<>(profile.unlockedAbilities()));
        yaml.set("progression.locked-abilities", new java.util.ArrayList<>(profile.lockedAbilities()));
        yaml.set("progression.owned-sleeves", profile.ownedSleeves().stream()
                .map(ContentId::toString).sorted().toList());
        yaml.set("progression.equipped-sleeve",
                profile.equippedSleeve().map(ContentId::toString).orElse(null));
        for (Map.Entry<String, Double> statistic : profile.statistics().entrySet()) {
            yaml.set("statistics." + statistic.getKey(), statistic.getValue());
        }

        Path target = profilePath(profile.playerId());
        Path temporary = profileDirectory.resolve(profile.playerId() + ".yml.tmp");
        Files.writeString(temporary, yaml.saveToString(), StandardCharsets.UTF_8);
        try {
            try {
                Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ignored) {
                Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException failure) {
            Files.deleteIfExists(temporary);
            throw failure;
        }
    }

    public boolean exists(UUID playerId) {
        return Files.isRegularFile(profilePath(playerId));
    }

    public boolean delete(UUID playerId) throws IOException {
        return Files.deleteIfExists(profilePath(playerId));
    }

    private Path profilePath(UUID playerId) {
        return profileDirectory.resolve(playerId + ".yml");
    }
}
