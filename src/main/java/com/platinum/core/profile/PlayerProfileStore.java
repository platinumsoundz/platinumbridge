package com.platinum.core.profile;

import com.platinum.core.content.ContentId;
import com.platinum.core.content.ContentInstance;
import com.platinum.core.sleeve.SleeveIds;
import com.platinum.core.persistence.SafeFileIO;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Base64;
import java.util.Objects;
import java.util.logging.Logger;

/**
 * File-backed profile persistence. All methods are synchronous and must be
 * called from the server thread until an asynchronous storage adapter is added.
 */
public final class PlayerProfileStore {

    static final long MAX_FILE_BYTES = 16L * 1024L * 1024L;

    private final Logger logger;
    private final Path profileDirectory;

    public PlayerProfileStore(JavaPlugin plugin) {
        this(plugin, defaultStorageScope(plugin));
    }

    private static com.platinum.core.setup.TestModeStorageScope defaultStorageScope(JavaPlugin plugin) {
        if (plugin instanceof com.platinum.Platinum platinum) return platinum.storageScope();
        return com.platinum.core.setup.TestModeStorageScope.live();
    }

    public PlayerProfileStore(JavaPlugin plugin,
                              com.platinum.core.setup.TestModeStorageScope storageScope) {
        this(Objects.requireNonNull(plugin, "plugin").getDataFolder().toPath(),
                plugin.getLogger(), storageScope);
    }

    PlayerProfileStore(Path dataFolder, Logger logger) {
        this(dataFolder, logger, com.platinum.core.setup.TestModeStorageScope.live());
    }

    PlayerProfileStore(Path dataFolder, Logger logger,
                       com.platinum.core.setup.TestModeStorageScope storageScope) {
        this.logger = Objects.requireNonNull(logger, "logger");
        this.profileDirectory = com.platinum.core.setup.TestModeStoragePaths.resolve(
                Objects.requireNonNull(dataFolder, "dataFolder"), storageScope, "profiles");
    }

    public PlayerProfile load(UUID playerId) throws IOException {
        return loadWithStatus(playerId).profile();
    }

    public ProfileLoadResult loadWithStatus(UUID playerId) throws IOException {
        if (!isSafeDirectoryPath(profileDirectory)) {
            throw new IOException("Profile directory or one of its parents is unsafe: " + profileDirectory);
        }
        Files.createDirectories(profileDirectory);
        if (!isSafeDirectoryPath(profileDirectory)) {
            throw new IOException("Profile directory became unsafe during creation: " + profileDirectory);
        }
        Path file = profilePath(playerId);
        Path backup = profileDirectory.resolve(playerId + ".yml.bak");
        // Loading does not write temporary files. Check those reserved paths
        // in save(), so an unsafe temp link cannot block reading a valid primary.
        if (!isSafeParentPath(file)) {
            throw new IOException("Profile storage parent path is unsafe for " + playerId);
        }
        boolean primaryPresent = Files.exists(file, java.nio.file.LinkOption.NOFOLLOW_LINKS);
        boolean backupPresent = Files.exists(backup, java.nio.file.LinkOption.NOFOLLOW_LINKS);
        if (primaryPresent && !isSafeRegularFile(file)) {
            if (isSafeRegularFile(backup)) {
                file = backup;
                logger.warning("Primary profile is not a safe regular file; loading the last known-good backup for " + playerId);
            } else {
                throw new IOException("Primary profile is not a safe regular file and no safe backup is available: " + file);
            }
        } else if (!primaryPresent) {
            if (isSafeRegularFile(backup)) {
                file = backup;
                logger.warning("Primary profile missing; loading last known-good backup for " + playerId);
            } else if (backupPresent) {
                throw new IOException("Profile backup is not a safe regular file: " + backup);
            } else {
                return new ProfileLoadResult(new PlayerProfile(playerId), ProfileLoadResult.Origin.NEW);
            }
        }

        YamlConfiguration yaml;
        try {
            yaml = loadYamlNoFollow(file);
        } catch (IOException | InvalidConfigurationException primaryFailure) {
            if (file.equals(backup) || !isSafeRegularFile(backup)) {
                throw new IOException("Profile file could not be read safely and no backup is available: " + file,
                        primaryFailure);
            }
            try {
                yaml = loadYamlNoFollow(backup);
                file = backup;
                logger.warning("Loaded the last known-good backup for profile " + playerId
                        + "; the damaged primary file was preserved for inspection.");
            } catch (IOException | InvalidConfigurationException backupFailure) {
                backupFailure.addSuppressed(primaryFailure);
                throw new IOException("Both primary and backup profile files are invalid for " + playerId,
                        backupFailure);
            }
        }
        String storedId = yaml.getString("player-uuid");
        if (storedId != null && !playerId.toString().equalsIgnoreCase(storedId)) {
            throw new IOException("Profile UUID mismatch in file " + file + ".");
        }
        int schema = yaml.getInt("schema-version", 0);
        if (schema < 0) {
            throw new IOException("Profile " + playerId + " has invalid negative schema " + schema + ".");
        }
        if (schema > PlayerProfile.CURRENT_SCHEMA_VERSION) {
            throw new IOException("Profile " + playerId + " uses newer schema " + schema
                    + "; this plugin supports " + PlayerProfile.CURRENT_SCHEMA_VERSION + ".");
        }

        // Schema 0 is the initial unversioned format. Schemas 0-9 remain readable;
        // newer profile fields are optional in older saves.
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
                    logger.warning("Ignoring non-canonical Sleeve ID in profile " + playerId);
                }
            } catch (IllegalArgumentException invalidId) {
                logger.warning("Ignoring invalid Sleeve ID in profile " + playerId);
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
                    logger.warning("Ignoring equipped Sleeve not owned by profile " + playerId);
                }
            } catch (IllegalArgumentException invalidId) {
                logger.warning("Ignoring invalid equipped Sleeve ID in profile " + playerId);
            }
        }

        PlayerProfile profile = new PlayerProfile(playerId, experience, level, abilities, statistics,
                ownedSleeves, lockedAbilities, equippedSleeve);
        ConfigurationSection counters = yaml.getConfigurationSection("counters");

        flattenLongCounters(counters).forEach(profile::setLongStatistic);
        for (String storedContentId : yaml.getStringList("ownership.content")) {
            try {
                profile.ownContent(ContentId.parse(storedContentId));
            } catch (IllegalArgumentException invalidId) {
                logger.warning("Ignoring invalid owned content ID in profile " + playerId);
            }
        }

        ConfigurationSection instances = yaml.getConfigurationSection("ownership.instances");
        if (instances != null) {
            for (String rawInstanceId : instances.getKeys(false)) {
                try {
                    UUID instanceId = UUID.fromString(rawInstanceId);
                    ConfigurationSection instance = instances.getConfigurationSection(rawInstanceId);
                    if (instance == null) throw new IllegalArgumentException("Instance data is not a section.");
                    ContentId contentId = ContentId.parse(instance.getString("content-id"));
                    Map<String, Double> attributes =
                            flattenStatistics(instance.getConfigurationSection("attributes"));
                    Map<String, String> metadata =
                            flattenStringValues(instance.getConfigurationSection("metadata"));
                    profile.addContentInstance(new ContentInstance(
                            instanceId, contentId, instance.getInt("level", 1),
                            instance.getLong("experience", 0L),
                            instance.getString("custom-name", ""), attributes, metadata));
                } catch (Exception invalidInstance) {
                    logger.warning("Ignoring invalid owned content instance " + rawInstanceId
                            + " in profile " + playerId + ": " + invalidInstance.getMessage());
                }
            }
        }
        // Schema 0-3 stored skill XP/levels as doubles. Migrate only exact whole-number values.
        for (Map.Entry<String, Double> entry : statistics.entrySet()) {
            String key = entry.getKey();
            if (!key.startsWith("skills.") || !(key.endsWith(".experience") || key.endsWith(".level"))
                    || profile.longStatistics().containsKey(key)) continue;
            double legacy = entry.getValue();
            if (isSafelyMigratableLegacyCounter(legacy)) {
                profile.setLongStatistic(key, (long) legacy);
            } else {
                logger.warning("Ignoring inexact legacy skill counter " + key + " for profile " + playerId);
            }
        }
        long createdAt = yaml.getLong("lifecycle.created-at", 0L);
        long firstJoinedAt = yaml.getLong("lifecycle.first-joined-at", 0L);
        long lastJoinedAt = yaml.getLong("lifecycle.last-joined-at", 0L);
        long lastSeenAt = yaml.getLong("lifecycle.last-seen-at", 0L);
        try {
            profile.restoreLifecycleTimestamps(createdAt, firstJoinedAt, lastJoinedAt, lastSeenAt);
        } catch (IllegalArgumentException invalidLifecycle) {
            throw new IOException("Profile " + playerId + " has invalid lifecycle timestamps.", invalidLifecycle);
        }
        ConfigurationSection onboarding = yaml.getConfigurationSection("onboarding.completed");
        Map<String, Long> completedSteps = new LinkedHashMap<>();
        if (onboarding != null) {
            for (String encodedStepId : onboarding.getKeys(false)) {
                try {
                    String stepId = SafeFileIO.decodeUtf8Strict(Base64.getUrlDecoder().decode(encodedStepId));
                    long timestamp = onboarding.getLong(encodedStepId, -1L);
                    if (timestamp >= 0L) completedSteps.put(stepId, timestamp);
                    else logger.warning("Ignoring invalid onboarding completion timestamp for " + playerId);
                } catch (IllegalArgumentException | IOException invalidKey) {
                    logger.warning("Ignoring invalid encoded onboarding step ID in profile " + playerId);
                }
            }
        }
        try {
            profile.restoreOnboardingState(yaml.getInt("onboarding.version", 0), completedSteps);
        } catch (IllegalArgumentException invalidOnboarding) {
            throw new IOException("Profile " + playerId + " has invalid onboarding state.", invalidOnboarding);
        }
        try {
            String rawVisibility = yaml.getString("preferences.profile-visibility", "PRIVATE");
            ProfileVisibility visibility;
            try {
                visibility = ProfileVisibility.valueOf(rawVisibility.trim().toUpperCase(java.util.Locale.ROOT));
            } catch (IllegalArgumentException | NullPointerException invalidVisibility) {
                logger.warning("Invalid profile visibility in " + playerId + "; defaulting to PRIVATE.");
                visibility = ProfileVisibility.PRIVATE;
            }
            profile.restorePreferences(visibility,
                    yaml.getBoolean("preferences.show-online-status", false),
                    yaml.getBoolean("preferences.show-progression", false));
            String rawInterfaceProfile = yaml.getString("preferences.interface-profile", "CLASSIC");
            try {
                profile.setInterfaceProfile(InterfaceProfile.valueOf(
                        rawInterfaceProfile.trim().toUpperCase(java.util.Locale.ROOT)));
            } catch (IllegalArgumentException | NullPointerException invalidProfile) {
                logger.warning("Invalid interface profile in " + playerId + "; defaulting to CLASSIC.");
                profile.setInterfaceProfile(InterfaceProfile.CLASSIC);
            }
        } catch (RuntimeException invalidPreferences) {
            throw new IOException("Profile " + playerId + " has invalid profile preferences.", invalidPreferences);
        }

        return new ProfileLoadResult(profile,
                file.equals(backup) ? ProfileLoadResult.Origin.BACKUP : ProfileLoadResult.Origin.PRIMARY);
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

    static Map<String, String> flattenStringValues(ConfigurationSection section) {
        Map<String, String> flattened = new LinkedHashMap<>();
        if (section == null) return flattened;
        for (String key : section.getKeys(true)) {
            if (section.isConfigurationSection(key)) continue;
            Object raw = section.get(key);
            if (raw instanceof String value) flattened.put(key, value);
        }
        return flattened;
    }

    static boolean isSafelyMigratableLegacyCounter(double value) {
        // Above 2^53, not every integer is exactly representable by a double.
        return Double.isFinite(value) && value >= 0.0D
                && value <= 9_007_199_254_740_992D && value == Math.rint(value);
    }

    static Map<String, Long> flattenLongCounters(ConfigurationSection counters) {
        Map<String, Long> flattened = new LinkedHashMap<>();
        if (counters == null) return flattened;
        for (String key : counters.getKeys(true)) {
            if (counters.isConfigurationSection(key)) continue;
            Object raw = counters.get(key);
            if (raw instanceof Byte || raw instanceof Short || raw instanceof Integer || raw instanceof Long) {
                long value = ((Number) raw).longValue();
                if (value >= 0L) flattened.put(key, value);
            } else if (raw instanceof java.math.BigInteger integer) {
                try {
                    long value = integer.longValueExact();
                    if (value >= 0L) flattened.put(key, value);
                } catch (ArithmeticException ignored) { }
            }
        }
        return flattened;
    }

    public void save(PlayerProfile profile) throws IOException {
        if (!isSafeDirectoryPath(profileDirectory)) {
            throw new IOException("Profile directory or one of its parents is unsafe: " + profileDirectory);
        }
        Files.createDirectories(profileDirectory);
        if (!isSafeDirectoryPath(profileDirectory)) {
            throw new IOException("Profile directory became unsafe during creation: " + profileDirectory);
        }
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("schema-version", PlayerProfile.CURRENT_SCHEMA_VERSION);
        yaml.set("player-uuid", profile.playerId().toString());
        yaml.set("lifecycle.created-at", profile.createdAtMillis());
        yaml.set("lifecycle.first-joined-at", profile.firstJoinedAtMillis());
        yaml.set("lifecycle.last-joined-at", profile.lastJoinedAtMillis());
        yaml.set("lifecycle.last-seen-at", profile.lastSeenAtMillis());
        yaml.set("onboarding.version", profile.onboardingVersion());
        profile.completedOnboardingSteps().forEach((stepId, timestamp) -> {
            String encodedStepId = Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(stepId.getBytes(StandardCharsets.UTF_8));
            yaml.set("onboarding.completed." + encodedStepId, timestamp);
        });
        yaml.set("preferences.profile-visibility", profile.profileVisibility().name());
        yaml.set("preferences.show-online-status", profile.showOnlineStatus());
        yaml.set("preferences.show-progression", profile.showProgression());
        yaml.set("preferences.interface-profile", profile.interfaceProfile().name());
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

        yaml.set("ownership.content", profile.ownedContent().stream()
                .map(ContentId::toString).sorted().toList());
        for (ContentInstance instance : profile.contentInstances().values()) {
            String prefix = "ownership.instances." + instance.instanceId();
            yaml.set(prefix + ".content-id", instance.contentId().toString());
            yaml.set(prefix + ".level", instance.level());
            yaml.set(prefix + ".experience", instance.experience());
            yaml.set(prefix + ".custom-name", instance.customName());
            for (Map.Entry<String, Double> attribute : instance.attributes().entrySet()) {
                yaml.set(prefix + ".attributes." + attribute.getKey(), attribute.getValue());
            }
            for (Map.Entry<String, String> metadata : instance.metadata().entrySet()) {
                yaml.set(prefix + ".metadata." + metadata.getKey(), metadata.getValue());
            }
        }
        for (Map.Entry<String, Long> statistic : profile.longStatistics().entrySet()) {
            yaml.set("counters." + statistic.getKey(), statistic.getValue());
        }
        Path target = profilePath(profile.playerId());
        Path temporary = profileDirectory.resolve(profile.playerId() + ".yml.tmp");
        Path backup = profileDirectory.resolve(profile.playerId() + ".yml.bak");
        Path backupTemporary = profileDirectory.resolve(profile.playerId() + ".yml.bak.tmp");
        if (!isSafeParentPath(target) || !isSafePath(temporary) || !isSafePath(backup)
                || !isSafePath(backupTemporary)) {
            throw new IOException("Profile storage paths are unsafe for " + profile.playerId());
        }
        String serialized = yaml.saveToString();
        byte[] serializedBytes = serialized.getBytes(StandardCharsets.UTF_8);
        if (serializedBytes.length > MAX_FILE_BYTES) {
            throw new IOException("Profile exceeds the 16 MiB safety limit.");
        }
        if (Files.exists(temporary, java.nio.file.LinkOption.NOFOLLOW_LINKS)
                && !isSafeRegularFile(temporary)) {
            throw new IOException("Refusing to write through an unsafe profile temporary path: " + temporary);
        }
        if (Files.exists(backupTemporary, java.nio.file.LinkOption.NOFOLLOW_LINKS)
                && !isSafeRegularFile(backupTemporary)) {
            throw new IOException("Refusing to write through an unsafe profile backup temporary path: " + backupTemporary);
        }
        if (Files.exists(target, java.nio.file.LinkOption.NOFOLLOW_LINKS)
                && !isSafeRegularFile(target) && !isSafeRegularFile(backup)) {
            throw new IOException("Refusing to replace an unsafe profile primary without a safe backup: " + target);
        }
        try {
            try (FileChannel channel = FileChannel.open(temporary, StandardOpenOption.CREATE,
                    StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE,
                    java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
                ByteBuffer buffer = ByteBuffer.wrap(serializedBytes);
                while (buffer.hasRemaining()) channel.write(buffer);
                channel.force(true);
            }
            if (!isValidProfileFile(temporary, profile.playerId())) {
                throw new IOException("New profile snapshot failed validation before replacement: " + temporary);
            }
            if (Files.exists(backup, java.nio.file.LinkOption.NOFOLLOW_LINKS)
                    && (!Files.isRegularFile(backup, java.nio.file.LinkOption.NOFOLLOW_LINKS)
                    || Files.isSymbolicLink(backup))) {
                throw new IOException("Refusing to replace a non-regular profile backup: " + backup);
            }
            if (isSafeRegularFile(target)) {
                if (isValidProfileFile(target, profile.playerId())) {
                    copyRegularFileNoFollow(target, backupTemporary, MAX_FILE_BYTES);
                    if (!isValidProfileFile(backupTemporary, profile.playerId())) {
                        throw new IOException("Profile backup candidate failed validation: " + backupTemporary);
                    }
                    try {
                        Files.move(backupTemporary, backup, StandardCopyOption.REPLACE_EXISTING,
                                StandardCopyOption.ATOMIC_MOVE);
                    } catch (AtomicMoveNotSupportedException unsupported) {
                        throw new IOException("Atomic profile backup rotation is unavailable.", unsupported);
                    }
                } else if (!isValidProfileFile(backup, profile.playerId())) {
                    throw new IOException("Refusing to replace an invalid profile without a known-good backup: " + target);
                } else {
                    preserveCorruptPrimary(target);
                }
            }
            try {
                Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ignored) {
                throw new IOException("Atomic replacement is unavailable; refusing a non-atomic persistence operation.", ignored);
            }
        } catch (IOException failure) {
            Files.deleteIfExists(temporary);
            Files.deleteIfExists(backupTemporary);
            throw failure;
        }
    }

    static boolean isValidProfileFile(Path file, UUID expectedPlayerId) {
        if (expectedPlayerId == null) return false;
        try {
            byte[] bytes = readRegularFileNoFollow(file, MAX_FILE_BYTES);
            YamlConfiguration existing = new YamlConfiguration();
            existing.loadFromString(SafeFileIO.decodeUtf8Strict(bytes));
            String storedId = existing.getString("player-uuid");
            int schema = existing.getInt("schema-version", 0);
            return (storedId == null || expectedPlayerId.toString().equalsIgnoreCase(storedId))
                    && schema >= 0 && schema <= PlayerProfile.CURRENT_SCHEMA_VERSION;
        } catch (IOException | InvalidConfigurationException | RuntimeException invalid) {
            return false;
        }
    }

    public boolean exists(UUID playerId) {
        Path primary = profilePath(playerId);
        Path backup = profileDirectory.resolve(playerId + ".yml.bak");
        return isSafeRegularFile(primary) || isSafeRegularFile(backup);
    }

    /**
     * Exports the exact current profile snapshot to a separate local export
     * directory. Export files are bounded, forced and atomically replaced.
     */
    public Path exportProfile(UUID playerId) throws IOException {
        Objects.requireNonNull(playerId, "playerId");
        if (!isSafeDirectoryPath(profileDirectory)) {
            throw new IOException("Profile directory or one of its parents is unsafe.");
        }
        Path primary = profilePath(playerId);
        Path backup = profileDirectory.resolve(playerId + ".yml.bak");
        Path source = isValidProfileFile(primary, playerId) ? primary
                : isValidProfileFile(backup, playerId) ? backup : null;
        if (source == null) throw new IOException("No validated profile snapshot is available to export.");

        Path exportDirectory = profileDirectory.getParent().resolve("profile-exports");
        if (!isSafeDirectoryPath(exportDirectory)) throw new IOException("Profile export directory is unsafe.");
        Files.createDirectories(exportDirectory);
        if (!isSafeDirectoryPath(exportDirectory)) throw new IOException("Profile export directory became unsafe.");

        Path destination = exportDirectory.resolve(playerId + ".profile.yml");
        Path temporary = exportDirectory.resolve(playerId + ".profile.yml.tmp");
        if (!isSafePath(destination) || !isSafePath(temporary)) {
            throw new IOException("Profile export file paths are unsafe.");
        }
        byte[] bytes = readRegularFileNoFollow(source, MAX_FILE_BYTES);
        if (!isValidProfileSnapshot(bytes, playerId)) {
            throw new IOException("Profile export snapshot failed UUID/schema validation.");
        }
        if (Files.exists(destination, java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
            if (Files.size(destination) > MAX_FILE_BYTES) {
                throw new IOException("Existing profile export exceeds the 16 MiB limit.");
            }
            byte[] existingExport = readRegularFileNoFollow(destination, MAX_FILE_BYTES);
            if (!isValidProfileSnapshot(existingExport, playerId)) {
                throw new IOException("Existing profile export is damaged; refusing to overwrite it.");
            }
        }
        if (Files.exists(temporary, java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
            if (!isSafeRegularFile(temporary)) throw new IOException("Profile export temporary path is unsafe.");
            Files.delete(temporary);
        }
        try {
            writeForced(temporary, bytes);
            try {
                Files.move(temporary, destination, StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException unsupported) {
                throw new IOException("Atomic profile export replacement is unavailable.", unsupported);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
        if (!isValidProfileFile(destination, playerId)) {
            throw new IOException("Exported profile failed post-write validation.");
        }
        return destination;
    }

    /**
     * Imports a complete profile export for the same UUID only. The existing
     * primary is preserved as the recovery backup before the import is committed.
     */
    public void importProfile(UUID playerId, Path exportFile) throws IOException {
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(exportFile, "exportFile");
        Path source = exportFile.toAbsolutePath().normalize();
        if (!isSafeRegularFile(source) || Files.size(source) > MAX_FILE_BYTES) {
            throw new IOException("Profile import is not a safe bounded file.");
        }
        byte[] bytes = readRegularFileNoFollow(source, MAX_FILE_BYTES);
        if (!isValidProfileSnapshot(bytes, playerId)) {
            throw new IOException("Profile import must contain valid YAML/schema and exactly match the target player UUID.");
        }

        if (!isSafeDirectoryPath(profileDirectory)) throw new IOException("Profile directory is unsafe.");
        Files.createDirectories(profileDirectory);
        if (!isSafeDirectoryPath(profileDirectory)) throw new IOException("Profile directory became unsafe.");

        Path target = profilePath(playerId);
        Path backup = profileDirectory.resolve(playerId + ".yml.bak");
        Path temporary = profileDirectory.resolve(playerId + ".yml.tmp");
        Path backupTemporary = profileDirectory.resolve(playerId + ".yml.bak.tmp");
        if (source.equals(target.toAbsolutePath().normalize())
                || source.equals(backup.toAbsolutePath().normalize())
                || !isSafePath(target) || !isSafePath(backup) || !isSafePath(temporary)
                || !isSafePath(backupTemporary)) {
            throw new IOException("Profile import source or destination paths are unsafe.");
        }
        if (Files.exists(backup, java.nio.file.LinkOption.NOFOLLOW_LINKS)
                && !isSafeRegularFile(backup)) {
            throw new IOException("Existing profile backup is not a safe regular file.");
        }
        boolean primaryExists = Files.exists(target, java.nio.file.LinkOption.NOFOLLOW_LINKS);
        if (primaryExists && !isValidProfileFile(target, playerId)) {
            if (!isValidProfileFile(backup, playerId)) {
                throw new IOException("Existing profile is damaged and no validated backup exists; import refused.");
            }
            preserveCorruptPrimary(target);
        } else if (primaryExists) {
            try {
                copyRegularFileNoFollow(target, backupTemporary, MAX_FILE_BYTES);
                if (!isValidProfileFile(backupTemporary, playerId)) {
                    throw new IOException("Profile import backup candidate failed validation.");
                }
                try {
                    Files.move(backupTemporary, backup, StandardCopyOption.REPLACE_EXISTING,
                            StandardCopyOption.ATOMIC_MOVE);
                } catch (AtomicMoveNotSupportedException unsupported) {
                    throw new IOException("Atomic profile import backup rotation is unavailable.", unsupported);
                }
            } finally {
                Files.deleteIfExists(backupTemporary);
            }
        }

        if (Files.exists(temporary, java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
            if (!isSafeRegularFile(temporary)) throw new IOException("Profile import temporary path is unsafe.");
            Files.delete(temporary);
        }
        try {
            writeForced(temporary, bytes);
            if (!isValidProfileFile(temporary, playerId)) {
                throw new IOException("Imported profile candidate failed validation before replacement.");
            }
            try {
                Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException unsupported) {
                throw new IOException("Atomic profile import replacement is unavailable.", unsupported);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
        if (!isValidProfileFile(target, playerId)) {
            throw new IOException("Imported profile failed post-write validation; preserve the backup for manual review.");
        }
        ProfileLoadResult verified = loadWithStatus(playerId);
        if (verified.origin() != ProfileLoadResult.Origin.PRIMARY) {
            throw new IOException("Imported profile did not pass the normal primary-load path; preserve the backup for manual review.");
        }
    }

    private static YamlConfiguration loadYamlNoFollow(Path file)
            throws IOException, InvalidConfigurationException {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.loadFromString(SafeFileIO.decodeUtf8Strict(readRegularFileNoFollow(file, MAX_FILE_BYTES)));
        return yaml;
    }

    /**
     * Reads a bounded profile snapshot through a channel opened without following
     * the final path component. The returned bytes are the exact bytes validated
     * and parsed by the caller.
     */
    private static byte[] readRegularFileNoFollow(Path file, long maximumBytes) throws IOException {
        if (maximumBytes < 0L || maximumBytes > Integer.MAX_VALUE || !isSafeRegularFile(file)) {
            throw new IOException("Profile snapshot is not a safe bounded regular file: " + file);
        }
        try (FileChannel channel = FileChannel.open(file, StandardOpenOption.READ,
                java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
            long initialSize = channel.size();
            if (initialSize > maximumBytes) {
                throw new IOException("Profile snapshot exceeds its configured size limit: " + file);
            }
            java.io.ByteArrayOutputStream output = new java.io.ByteArrayOutputStream((int) initialSize);
            ByteBuffer buffer = ByteBuffer.allocate(8 * 1024);
            long total = 0L;
            while (true) {
                int read = channel.read(buffer);
                if (read < 0) break;
                if (read == 0) continue;
                total += read;
                if (total > maximumBytes) {
                    throw new IOException("Profile snapshot exceeds its configured size limit: " + file);
                }
                buffer.flip();
                byte[] chunk = new byte[buffer.remaining()];
                buffer.get(chunk);
                output.write(chunk);
                buffer.clear();
            }
            if (total != initialSize || channel.size() != initialSize) {
                throw new IOException("Profile snapshot changed while it was being read: " + file);
            }
            return output.toByteArray();
        }
    }

    private static boolean isValidProfileSnapshot(byte[] bytes, UUID expectedPlayerId) {
        if (bytes == null || bytes.length == 0 || bytes.length > MAX_FILE_BYTES
                || expectedPlayerId == null) return false;
        YamlConfiguration yaml = new YamlConfiguration();
        try {
            yaml.loadFromString(SafeFileIO.decodeUtf8Strict(bytes));
        } catch (IOException | InvalidConfigurationException | RuntimeException invalid) {
            return false;
        }
        String storedId = yaml.getString("player-uuid");
        int schema = yaml.getInt("schema-version", 0);
        return expectedPlayerId.toString().equalsIgnoreCase(storedId)
                && schema >= 0 && schema <= PlayerProfile.CURRENT_SCHEMA_VERSION;
    }

    private static void writeForced(Path target, byte[] bytes) throws IOException {
        try (FileChannel channel = FileChannel.open(target, StandardOpenOption.CREATE,
                StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE, java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
            ByteBuffer buffer = ByteBuffer.wrap(bytes);
            while (buffer.hasRemaining()) channel.write(buffer);
            channel.force(true);
        }
    }

    private static void copyRegularFileNoFollow(Path source, Path destination, long maximumBytes)
            throws IOException {
        if (maximumBytes < 0L || !isSafeRegularFile(source) || !isSafePath(destination)) {
            throw new IOException("Profile backup copy paths are unsafe.");
        }
        try (FileChannel input = FileChannel.open(source, StandardOpenOption.READ,
                     java.nio.file.LinkOption.NOFOLLOW_LINKS);
             FileChannel output = FileChannel.open(destination, StandardOpenOption.CREATE,
                     StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE,
                     java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
            long initialSize = input.size();
            if (initialSize > maximumBytes) throw new IOException("Profile backup exceeds its size limit.");
            ByteBuffer buffer = ByteBuffer.allocate(8 * 1024);
            long total = 0L;
            while (true) {
                int read = input.read(buffer);
                if (read < 0) break;
                if (read == 0) continue;
                total += read;
                if (total > maximumBytes) throw new IOException("Profile backup exceeds its size limit.");
                buffer.flip();
                while (buffer.hasRemaining()) output.write(buffer);
                buffer.clear();
            }
            if (total != initialSize || input.size() != initialSize) {
                throw new IOException("Profile primary changed while its backup was being copied.");
            }
            output.force(true);
        }
    }

    private static void forceFile(Path path) throws IOException {
        try (FileChannel channel = FileChannel.open(path, StandardOpenOption.WRITE, java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
            channel.force(true);
        }
    }

    private static boolean isSafeDirectoryPath(Path path) {
        if (path == null) return false;
        Path current = path.toAbsolutePath().normalize();
        while (current != null) {
            if (Files.isSymbolicLink(current)) return false;
            if (Files.exists(current, java.nio.file.LinkOption.NOFOLLOW_LINKS)
                    && !Files.isDirectory(current, java.nio.file.LinkOption.NOFOLLOW_LINKS)) return false;
            current = current.getParent();
        }
        return true;
    }

    private static boolean isSafeParentPath(Path path) {
        if (path == null) return false;
        Path current = path.toAbsolutePath().normalize().getParent();
        while (current != null) {
            if (Files.isSymbolicLink(current)) return false;
            if (Files.exists(current, java.nio.file.LinkOption.NOFOLLOW_LINKS)
                    && !Files.isDirectory(current, java.nio.file.LinkOption.NOFOLLOW_LINKS)) return false;
            current = current.getParent();
        }
        return true;
    }

    private static boolean isSafePath(Path path) {
        if (path == null) return false;
        Path current = path.toAbsolutePath().normalize();
        boolean first = true;
        while (current != null) {
            if (Files.isSymbolicLink(current)) return false;
            if (Files.exists(current, java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
                if (first && !Files.isRegularFile(current, java.nio.file.LinkOption.NOFOLLOW_LINKS)) return false;
                if (!first && !Files.isDirectory(current, java.nio.file.LinkOption.NOFOLLOW_LINKS)) return false;
            }
            first = false;
            current = current.getParent();
        }
        return true;
    }

    private static boolean isSafeRegularFile(Path file) {
        return isSafePath(file) && Files.isRegularFile(file, java.nio.file.LinkOption.NOFOLLOW_LINKS);
    }

    /** Deletes primary, recovery backup and interrupted-write temporary files together. */
    public boolean delete(UUID playerId) throws IOException {
        if (!isSafeDirectoryPath(profileDirectory)) {
            throw new IOException("Profile directory or one of its parents is unsafe: " + profileDirectory);
        }
        Path primary = profilePath(playerId);
        Path backup = profileDirectory.resolve(playerId + ".yml.bak");
        Path temporary = profileDirectory.resolve(playerId + ".yml.tmp");
        if (!isSafePath(primary) || !isSafePath(backup) || !isSafePath(temporary)) {
            throw new IOException("Refusing to delete through an unsafe profile path for " + playerId);
        }
        boolean deleted = false;
        deleted |= Files.deleteIfExists(primary);
        deleted |= Files.deleteIfExists(backup);
        deleted |= Files.deleteIfExists(temporary);
        return deleted;
    }

    private static void preserveCorruptPrimary(Path target) throws IOException {
        Path preserved = target.resolveSibling(target.getFileName()
                + ".corrupt-" + java.util.UUID.randomUUID());
        if (!isSafePath(preserved)) throw new IOException("Damaged profile preservation path is unsafe.");
        try {
            Files.move(target, preserved, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException unsupported) {
            throw new IOException("Atomic preservation of damaged profile data is unavailable.", unsupported);
        }
    }

    private Path profilePath(UUID playerId) {
        return profileDirectory.resolve(playerId + ".yml");
    }
}
