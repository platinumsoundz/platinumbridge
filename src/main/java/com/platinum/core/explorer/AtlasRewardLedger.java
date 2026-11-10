package com.platinum.core.explorer;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.logging.Logger;

/**
 * Durable, world/profile/player-scoped Atlas points.
 * This is intentionally separate from global currency and shared character XP.
 */
public final class AtlasRewardLedger {
    public static final int MAXIMUM_CLAIMS = 100_000;
    private static final long MAXIMUM_FILE_BYTES = 16L * 1024L * 1024L;

    public enum ClaimResult { AWARDED, ALREADY_CLAIMED, CAPACITY_REACHED }

    public record Claim(String world, String profile, UUID playerId,
                        String discoveryId, long points, Instant claimedAt) {
        public Claim {
            world = requireText(world, "world");
            profile = requireText(profile, "profile");
            Objects.requireNonNull(playerId, "playerId");
            discoveryId = requireText(discoveryId, "discoveryId");
            Objects.requireNonNull(claimedAt, "claimedAt");
            if (points < 1 || points > 1_000_000L) {
                throw new IllegalArgumentException("Atlas points must be between 1 and 1,000,000.");
            }
        }

        String key() {
            return normalize(world) + "|" + normalize(profile) + "|" + playerId + "|" + normalize(discoveryId);
        }
    }

    private final Path file;
    private final Logger logger;
    private final Map<String, Claim> claims = new LinkedHashMap<>();

    public AtlasRewardLedger(Path dataFolder, Logger logger) {
        this.file = dataFolder.resolve("atlas").resolve("rewards.yml");
        this.logger = Objects.requireNonNull(logger, "logger");
    }

    public synchronized void load() throws IOException {
        if (!Files.exists(file)) return;
        if (Files.size(file) > MAXIMUM_FILE_BYTES) {
            throw new IOException("Atlas reward ledger exceeds 16 MiB; original file was preserved.");
        }
        YamlConfiguration yaml = new YamlConfiguration();
        try {
            yaml.load(file.toFile());
        } catch (org.bukkit.configuration.InvalidConfigurationException invalid) {
            throw new IOException("Atlas reward ledger contains invalid YAML; original file was preserved.", invalid);
        }
        ConfigurationSection section = yaml.getConfigurationSection("claims");
        if (section == null) {
            if (yaml.getKeys(false).isEmpty()) return;
            throw new IOException("Reward ledger has an unexpected structure; original file was preserved.");
        }
        for (String key : section.getKeys(false)) {
            if (claims.size() >= MAXIMUM_CLAIMS) {
                logger.warning("[Atlas] Reward ledger reached its claim limit; remaining entries were ignored.");
                break;
            }
            ConfigurationSection entry = section.getConfigurationSection(key);
            if (entry == null) continue;
            try {
                Claim claim = new Claim(entry.getString("world"), entry.getString("profile"),
                        UUID.fromString(entry.getString("player", "")), entry.getString("discovery"),
                        entry.getLong("points"), Instant.parse(entry.getString("claimed-at", "")));
                claims.putIfAbsent(claim.key(), claim);
            } catch (RuntimeException invalid) {
                throw new IOException("Atlas reward ledger contains an invalid claim '" + key
                        + "'; original file was preserved.", invalid);
            }
        }
    }

    public synchronized ClaimResult claim(String world, String profile, UUID playerId,
                                          String discoveryId, long points) throws IOException {
        Claim claim = new Claim(world, profile, playerId, discoveryId, points, Instant.now());
        if (claims.containsKey(claim.key())) return ClaimResult.ALREADY_CLAIMED;
        if (claims.size() >= MAXIMUM_CLAIMS) return ClaimResult.CAPACITY_REACHED;

        Map<String, Claim> candidate = new LinkedHashMap<>(claims);
        candidate.put(claim.key(), claim);
        save(candidate);
        claims.put(claim.key(), claim);
        return ClaimResult.AWARDED;
    }

    public synchronized long balance(String world, String profile, UUID playerId) {
        if (playerId == null) return 0L;
        long total = 0L;
        for (Claim claim : claims.values()) {
            if (claim.playerId().equals(playerId)
                    && claim.world().equalsIgnoreCase(world)
                    && claim.profile().equalsIgnoreCase(profile)) {
                total = Math.addExact(total, claim.points());
            }
        }
        return total;
    }

    public synchronized int claimsFor(String world, String profile, UUID playerId) {
        return (int) claims.values().stream().filter(claim -> claim.playerId().equals(playerId)
                && claim.world().equalsIgnoreCase(world)
                && claim.profile().equalsIgnoreCase(profile)).count();
    }

    public synchronized int size() { return claims.size(); }
    public synchronized List<Claim> snapshot() { return List.copyOf(claims.values()); }
    public Path file() { return file; }

    private void save(Map<String, Claim> snapshot) throws IOException {
        YamlConfiguration yaml = new YamlConfiguration();
        int index = 0;
        for (Claim claim : snapshot.values()) {
            String root = String.format(java.util.Locale.ROOT, "claims.%06d", index++);
            yaml.set(root + ".world", claim.world());
            yaml.set(root + ".profile", claim.profile());
            yaml.set(root + ".player", claim.playerId().toString());
            yaml.set(root + ".discovery", claim.discoveryId());
            yaml.set(root + ".points", claim.points());
            yaml.set(root + ".claimed-at", claim.claimedAt().toString());
        }
        Files.createDirectories(file.getParent());
        Path temporary = file.resolveSibling(file.getFileName() + ".tmp");
        try {
            yaml.save(temporary.toFile());
            if (Files.size(temporary) > MAXIMUM_FILE_BYTES) {
                throw new IOException("Atlas reward snapshot exceeds 16 MiB.");
            }
            try {
                Files.move(temporary, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (java.nio.file.AtomicMoveNotSupportedException unsupported) {
                Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    private static String normalize(String value) { return value.trim().toLowerCase(java.util.Locale.ROOT); }
    private static String requireText(String value, String field) {
        if (value == null || value.isBlank() || value.length() > 128) {
            throw new IllegalArgumentException(field + " must contain 1–128 characters.");
        }
        return value.trim();
    }
}
