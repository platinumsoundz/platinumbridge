package com.platinum.core.profile;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.Comparator;
import java.util.Optional;
import java.util.UUID;
import java.util.logging.Logger;
import java.util.stream.Stream;

/**
 * Resolves and permanently records the server owner from trusted player history.
 * Explicit configuration wins; otherwise the earliest validated first-join record wins.
 */
public final class OwnerIdentityService {
    private static final String OWNER_FILE = "owner-identity.yml";
    private static final long MAX_PROFILE_BYTES = 16L * 1024L * 1024L;

    private final Path dataDirectory;
    private final Logger logger;

    public OwnerIdentityService(JavaPlugin plugin) {
        this(plugin.getDataFolder().toPath(), plugin.getLogger());
    }

    OwnerIdentityService(Path dataDirectory, Logger logger) {
        this.dataDirectory = dataDirectory.toAbsolutePath().normalize();
        this.logger = logger;
    }

    public Optional<UUID> resolve(String configuredOwnerUuid) throws IOException {
        UUID configured = parse(configuredOwnerUuid);
        if (configuredOwnerUuid != null && !configuredOwnerUuid.isBlank() && configured == null) {
            logger.warning("[Owner] Configured owner UUID is invalid; checking the persisted owner identity.");
        }
        if (configured != null) {
            persist(configured);
            logger.info("[Owner] Owner identity resolved from explicit configuration.");
            return Optional.of(configured);
        }

        Optional<UUID> persisted = readPersisted();
        if (persisted.isPresent()) {
            logger.info("[Owner] Using the previously persisted owner identity.");
            return persisted;
        }

        Optional<UUID> discovered = discoverEarliestProfile();
        if (discovered.isEmpty()) {
            logger.warning("[Owner] No reliable first-join record was found. Owner remains unassigned; no joining player will be selected automatically.");
            return Optional.empty();
        }
        persist(discovered.get());
        logger.info("[Owner] Owner identity discovered from the earliest validated player profile.");
        return discovered;
    }

    private Optional<UUID> readPersisted() throws IOException {
        Path file = dataDirectory.resolve(OWNER_FILE);
        if (!safeDirectory(dataDirectory)) throw new IOException("Owner identity data directory is unsafe.");
        if (!Files.exists(file, LinkOption.NOFOLLOW_LINKS)) return Optional.empty();
        if (!safeRegularFile(file) || Files.size(file) > 4096L) {
            throw new IOException("Persisted owner identity file is unsafe or oversized.");
        }
        YamlConfiguration yaml = new YamlConfiguration();
        try {
            yaml.load(file.toFile());
        } catch (IOException | InvalidConfigurationException invalid) {
            throw new IOException("Persisted owner identity file is invalid; refusing to guess an owner.", invalid);
        }
        UUID owner = parse(yaml.getString("owner-uuid"));
        if (owner == null) throw new IOException("Persisted owner identity contains an invalid UUID.");
        return Optional.of(owner);
    }

    private Optional<UUID> discoverEarliestProfile() throws IOException {
        Path profiles = dataDirectory.resolve("profiles");
        if (!Files.exists(profiles, LinkOption.NOFOLLOW_LINKS)) return Optional.empty();
        if (!safeDirectory(profiles)) throw new IOException("Player profile directory is unsafe.");
        try (Stream<Path> files = Files.list(profiles)) {
            return files.filter(path -> path.getFileName().toString().matches(
                            "[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}\\.yml"))
                    .filter(OwnerIdentityService::safeRegularFile)
                    .filter(path -> {
                        try { return Files.size(path) <= MAX_PROFILE_BYTES; }
                        catch (IOException unavailable) { return false; }
                    })
                    .map(this::readCandidate)
                    .flatMap(Optional::stream)
                    .min(Comparator.comparingLong(Candidate::firstJoinedAt)
                            .thenComparing(candidate -> candidate.playerId().toString()))
                    .map(Candidate::playerId);
        }
    }

    private Optional<Candidate> readCandidate(Path file) {
        String filename = file.getFileName().toString();
        UUID filenameId;
        try { filenameId = UUID.fromString(filename.substring(0, filename.length() - 4)); }
        catch (IllegalArgumentException invalid) { return Optional.empty(); }
        if (!PlayerProfileStore.isValidProfileFile(file, filenameId)) return Optional.empty();

        YamlConfiguration yaml = new YamlConfiguration();
        try {
            yaml.load(file.toFile());
        } catch (IOException | InvalidConfigurationException invalid) {
            return Optional.empty();
        }
        String storedId = yaml.getString("player-uuid");
        long firstJoined = yaml.getLong("lifecycle.first-joined-at", 0L);
        long created = yaml.getLong("lifecycle.created-at", 0L);
        long lastJoined = yaml.getLong("lifecycle.last-joined-at", 0L);
        if (!filenameId.toString().equalsIgnoreCase(storedId)
                || firstJoined <= 0L || created <= 0L
                || firstJoined < created || lastJoined < firstJoined) {
            return Optional.empty();
        }
        return Optional.of(new Candidate(filenameId, firstJoined));
    }

    private void persist(UUID owner) throws IOException {
        if (!safeDirectory(dataDirectory)) throw new IOException("Owner identity data directory is unsafe.");
        Files.createDirectories(dataDirectory);
        if (!safeDirectory(dataDirectory)) throw new IOException("Owner identity data directory became unsafe.");
        Path target = dataDirectory.resolve(OWNER_FILE);
        Path temporary = dataDirectory.resolve(OWNER_FILE + ".tmp");
        if (!safePath(target) || !safePath(temporary)) throw new IOException("Owner identity storage path is unsafe.");
        if (Files.exists(target, LinkOption.NOFOLLOW_LINKS) && !safeRegularFile(target)) {
            throw new IOException("Refusing to replace an unsafe owner identity file.");
        }
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("schema-version", 1);
        yaml.set("owner-uuid", owner.toString());
        yaml.set("source", "configured-or-earliest-validated-profile");
        byte[] bytes = yaml.saveToString().getBytes(StandardCharsets.UTF_8);
        try (var channel = java.nio.channels.FileChannel.open(temporary, StandardOpenOption.CREATE,
                StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE)) {
            var buffer = java.nio.ByteBuffer.wrap(bytes);
            while (buffer.hasRemaining()) channel.write(buffer);
            channel.force(true);
        }
        try {
            Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException unsupported) {
            Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    private static UUID parse(String value) {
        if (value == null || value.isBlank()) return null;
        try { return UUID.fromString(value.trim()); }
        catch (IllegalArgumentException invalid) { return null; }
    }

    private static boolean safeDirectory(Path directory) {
        Path current = directory.toAbsolutePath().normalize();
        while (current != null) {
            if (Files.isSymbolicLink(current)) return false;
            if (Files.exists(current, LinkOption.NOFOLLOW_LINKS)
                    && !Files.isDirectory(current, LinkOption.NOFOLLOW_LINKS)) return false;
            current = current.getParent();
        }
        return true;
    }

    private static boolean safePath(Path path) {
        Path parent = path.toAbsolutePath().normalize().getParent();
        return parent != null && safeDirectory(parent) && !Files.isSymbolicLink(path);
    }

    private static boolean safeRegularFile(Path path) {
        return safePath(path) && Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS);
    }

    private record Candidate(UUID playerId, long firstJoinedAt) { }
}
