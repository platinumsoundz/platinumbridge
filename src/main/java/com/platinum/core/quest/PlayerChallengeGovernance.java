package com.platinum.core.quest;

import org.bukkit.Material;
import com.platinum.core.setup.TestModeStoragePaths;
import com.platinum.core.setup.TestModeStorageScope;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.channels.FileChannel;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Moderated, data-only player challenge definitions. Approved definitions can
 * only invoke the existing allow-listed QuestService objectives; no scripts,
 * commands, rewards outside bounded XP, or arbitrary event handlers are loaded.
 */
public final class PlayerChallengeGovernance {
    public enum Status { PENDING, APPROVED, REJECTED, DISABLED }
    public record Definition(String id, UUID creator, String title, String description,
                             String objective, String period, int target, int rewardXp,
                             Status status, long createdAt, UUID reviewer, long reviewedAt) { }

    public static final int MAXIMUM_RECORDS = 128;
    public static final int MAXIMUM_APPROVED = 5;
    public static final int MAXIMUM_PENDING_PER_CREATOR = 3;
    public static final int MAXIMUM_TARGET = 500;
    public static final int MAXIMUM_REWARD_XP = 200;
    private static final Set<String> SUBMISSION_OBJECTIVES = Set.of(
            "gather_wood", "monster_hunter", "angler", "mine_ore", "craft_item",
            "explore_biome", "complete_dungeon", "deliver_item", "survive_night",
            "interact_npc", "archaeology", "archery_hit", "target_hit",
            "complete_parkour", "complete_puzzle", "complete_race");
    private static final int SCHEMA = 1;
    private static final long MAXIMUM_FILE_BYTES = 256L * 1024L;

    private final Path file;
    private final Path backup;
    private final Path temporary;
    private final Path backupTemporary;
    private final Map<String, Definition> definitions = new LinkedHashMap<>();

    public PlayerChallengeGovernance(Path dataFolder) throws IOException {
        this(dataFolder, TestModeStorageScope.live());
    }

    public PlayerChallengeGovernance(Path dataFolder, TestModeStorageScope storageScope) throws IOException {
        this.file = TestModeStoragePaths.resolve(dataFolder, storageScope, "dungeons/player-challenges.yml");
        this.backup = file.resolveSibling("player-challenges.yml.bak");
        this.temporary = file.resolveSibling("player-challenges.yml.tmp");
        this.backupTemporary = file.resolveSibling("player-challenges.yml.bak.tmp");
        for (Definition definition : load()) {
            definitions.put(definition.id(), definition);
        }
    }

    public synchronized List<Definition> snapshots() {
        return List.copyOf(definitions.values());
    }

    public synchronized List<Definition> pending() {
        return definitions.values().stream().filter(item -> item.status() == Status.PENDING).toList();
    }

    public synchronized List<QuestService.Challenge> approvedChallenges() {
        return definitions.values().stream().filter(item -> item.status() == Status.APPROVED)
                .map(item -> new QuestService.Challenge(item.id(), item.title(), item.description(),
                        item.objective(), item.period(), item.target(), item.rewardXp(), Material.NETHER_STAR))
                .toList();
    }

    public synchronized Definition submit(UUID creator, String title, String description,
                                          String objective, String period, int target,
                                          int rewardXp, long now) throws IOException {
        String safeTitle = cleanText(title, 32);
        String safeDescription = cleanText(description, 120);
        String safeObjective = QuestObjectiveRules.normalize(objective);
        String safePeriod = period == null ? "" : period.trim().toLowerCase(java.util.Locale.ROOT);
        if (creator == null || safeTitle == null || safeDescription == null
                || !SUBMISSION_OBJECTIVES.contains(safeObjective)
                || !Set.of("daily", "weekly").contains(safePeriod)
                || target < 1 || target > MAXIMUM_TARGET
                || rewardXp < 1 || rewardXp > MAXIMUM_REWARD_XP || now < 0L
                || definitions.size() >= MAXIMUM_RECORDS
                || definitions.values().stream().filter(item -> item.creator().equals(creator)
                && item.status() == Status.PENDING).count() >= MAXIMUM_PENDING_PER_CREATOR) {
            return null;
        }
        String id = "community_" + UUID.randomUUID().toString().replace("-", "");
        Definition definition = new Definition(id, creator, safeTitle, safeDescription,
                safeObjective, safePeriod, target, rewardXp, Status.PENDING, now, null, 0L);
        definitions.put(id, definition);
        persistOrRollback(id, null);
        return definition;
    }

    public synchronized boolean approve(String id, UUID reviewer, long now) throws IOException {
        Definition current = definitions.get(id);
        long approvedCount = definitions.values().stream()
                .filter(item -> item.status() == Status.APPROVED).count();
        if (current == null || current.status() != Status.PENDING || reviewer == null
                || now < current.createdAt() || approvedCount >= MAXIMUM_APPROVED) return false;
        Definition updated = reviewed(current, Status.APPROVED, reviewer, now);
        definitions.put(id, updated);
        persistOrRollback(id, current);
        return true;
    }

    public synchronized boolean reject(String id, UUID reviewer, long now) throws IOException {
        Definition current = definitions.get(id);
        if (current == null || current.status() != Status.PENDING || reviewer == null
                || now < current.createdAt()) return false;
        definitions.put(id, reviewed(current, Status.REJECTED, reviewer, now));
        persistOrRollback(id, current);
        return true;
    }

    public synchronized boolean disable(String id, UUID reviewer, long now) throws IOException {
        Definition current = definitions.get(id);
        if (current == null || current.status() != Status.APPROVED || reviewer == null
                || now < current.createdAt()) return false;
        definitions.put(id, reviewed(current, Status.DISABLED, reviewer, now));
        persistOrRollback(id, current);
        return true;
    }

    private static Definition reviewed(Definition current, Status status, UUID reviewer, long now) {
        return new Definition(current.id(), current.creator(), current.title(), current.description(),
                current.objective(), current.period(), current.target(), current.rewardXp(),
                status, current.createdAt(), reviewer, now);
    }

    private static String cleanText(String value, int maximum) {
        if (value == null) return null;
        String text = value.trim();
        if (text.isBlank() || text.length() > maximum
                || text.codePoints().anyMatch(code -> Character.isISOControl(code)
                || code == '§' || code == '<' || code == '>')) return null;
        return text;
    }

    private List<Definition> load() throws IOException {
        if (!safePath(file) || !safePath(backup) || !safePath(temporary)) {
            throw new IOException("Player challenge storage path is unsafe.");
        }
        boolean primary = Files.exists(file, LinkOption.NOFOLLOW_LINKS);
        boolean fallback = Files.exists(backup, LinkOption.NOFOLLOW_LINKS);
        if (!primary && !fallback) return List.of();
        IOException failure = null;
        if (primary) {
            try { return decode(file); }
            catch (IOException invalid) { failure = invalid; }
        }
        if (fallback) {
            try {
                List<Definition> recovered = decode(backup);
                Files.createDirectories(file.getParent());
                Files.copy(backup, temporary, StandardCopyOption.REPLACE_EXISTING);
                force(temporary);
                decode(temporary);
                atomicMove(temporary, file);
                force(file);
                return recovered;
            } catch (IOException recoveryFailure) {
                if (failure != null) recoveryFailure.addSuppressed(failure);
                throw recoveryFailure;
            } finally {
                Files.deleteIfExists(temporary);
            }
        }
        throw failure == null ? new IOException("No valid player challenge registry exists.") : failure;
    }

    private void persistOrRollback(String id, Definition previous) throws IOException {
        try { persist(); }
        catch (IOException failure) {
            if (previous == null) definitions.remove(id);
            else definitions.put(id, previous);
            throw failure;
        }
    }

    private void persist() throws IOException {
        if (definitions.size() > MAXIMUM_RECORDS
                || !safePath(file) || !safePath(backup)
                || !safePath(temporary) || !safePath(backupTemporary)) {
            throw new IOException("Player challenge registry exceeded bounds or has an unsafe path.");
        }
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Definition definition : definitions.values()) {
            validate(definition);
            Map<String, Object> row = new HashMap<>();
            row.put("id", definition.id());
            row.put("creator", definition.creator().toString());
            row.put("title", definition.title());
            row.put("description", definition.description());
            row.put("objective", definition.objective());
            row.put("period", definition.period());
            row.put("target", definition.target());
            row.put("reward-xp", definition.rewardXp());
            row.put("status", definition.status().name());
            row.put("created-at", definition.createdAt());
            row.put("reviewer", definition.reviewer() == null ? "" : definition.reviewer().toString());
            row.put("reviewed-at", definition.reviewedAt());
            rows.add(row);
        }
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("schema", SCHEMA);
        yaml.set("definitions", rows);
        Files.createDirectories(file.getParent());
        try {
            yaml.save(temporary.toFile());
            force(temporary);
            decode(temporary);
            if (Files.exists(file, LinkOption.NOFOLLOW_LINKS)) {
                if (!safeRegularFile(file)) throw new IOException("Existing player challenge registry is unsafe.");
                decode(file);
                Files.copy(file, backupTemporary, StandardCopyOption.REPLACE_EXISTING);
                force(backupTemporary);
                decode(backupTemporary);
                atomicMove(backupTemporary, backup);
            } else if (Files.exists(backup, LinkOption.NOFOLLOW_LINKS)) {
                if (!safeRegularFile(backup)) throw new IOException("Existing player challenge backup is unsafe.");
                decode(backup);
            }
            atomicMove(temporary, file);
            force(file);
        } finally {
            Files.deleteIfExists(temporary);
            Files.deleteIfExists(backupTemporary);
        }
    }

    private static List<Definition> decode(Path source) throws IOException {
        if (!safeRegularFile(source) || Files.size(source) < 1L || Files.size(source) > MAXIMUM_FILE_BYTES) {
            throw new IOException("Player challenge registry is unsafe or oversized.");
        }
        YamlConfiguration yaml = new YamlConfiguration();
        try { yaml.load(source.toFile()); }
        catch (InvalidConfigurationException invalid) {
            throw new IOException("Player challenge YAML is invalid.", invalid);
        }
        if (yaml.getInt("schema", -1) != SCHEMA) throw new IOException("Unsupported player challenge schema.");
        List<?> rows = yaml.getList("definitions");
        if (rows == null || rows.size() > MAXIMUM_RECORDS) throw new IOException("Player challenge definitions are missing or oversized.");
        List<Definition> result = new ArrayList<>();
        Set<String> ids = new LinkedHashSet<>();
        int approved = 0;
        for (Object value : rows) {
            if (!(value instanceof Map<?, ?> row)) throw new IOException("Invalid player challenge definition.");
            Definition definition;
            try {
                String reviewerValue = string(row, "reviewer");
                definition = new Definition(string(row, "id"), UUID.fromString(string(row, "creator")),
                        string(row, "title"), string(row, "description"), string(row, "objective"),
                        string(row, "period"), integer(row, "target"), integer(row, "reward-xp"),
                        Status.valueOf(string(row, "status")), number(row, "created-at"),
                        reviewerValue.isBlank() ? null : UUID.fromString(reviewerValue),
                        number(row, "reviewed-at"));
                validate(definition);
            } catch (IllegalArgumentException invalid) {
                throw new IOException("Player challenge definition failed validation.", invalid);
            }
            if (!ids.add(definition.id())) throw new IOException("Duplicate player challenge ID.");
            if (definition.status() == Status.APPROVED) approved++;
            result.add(definition);
        }
        if (approved > MAXIMUM_APPROVED) throw new IOException("Approved player challenge count exceeds its cap.");
        return List.copyOf(result);
    }

    private static void validate(Definition definition) throws IOException {
        if (definition == null || definition.id() == null
                || !definition.id().matches("community_[a-f0-9]{32}")
                || definition.creator() == null
                || cleanText(definition.title(), 32) == null
                || cleanText(definition.description(), 120) == null
                || definition.objective() == null || !SUBMISSION_OBJECTIVES.contains(definition.objective())
                || definition.period() == null || !Set.of("daily", "weekly").contains(definition.period())
                || definition.target() < 1 || definition.target() > MAXIMUM_TARGET
                || definition.rewardXp() < 1 || definition.rewardXp() > MAXIMUM_REWARD_XP
                || definition.createdAt() < 0L || definition.status() == null
                || definition.reviewedAt() < 0L) {
            throw new IOException("Player challenge definition fields are invalid.");
        }
        if (definition.status() == Status.PENDING) {
            if (definition.reviewer() != null || definition.reviewedAt() != 0L) {
                throw new IOException("Pending challenge unexpectedly contains review metadata.");
            }
        } else if (definition.reviewer() == null || definition.reviewedAt() < definition.createdAt()) {
            throw new IOException("Reviewed challenge is missing valid reviewer metadata.");
        }
    }

    private static String string(Map<?, ?> row, String key) throws IOException {
        Object value = row.get(key);
        if (!(value instanceof String text)) throw new IOException("Missing player challenge field: " + key);
        return text;
    }

    private static int integer(Map<?, ?> row, String key) throws IOException {
        long value = number(row, key);
        if (value < Integer.MIN_VALUE || value > Integer.MAX_VALUE) throw new IOException("Player challenge integer is out of range.");
        return (int) value;
    }

    private static long number(Map<?, ?> row, String key) throws IOException {
        Object value = row.get(key);
        if (!(value instanceof Number number)) throw new IOException("Invalid player challenge number: " + key);
        try { return new BigDecimal(number.toString()).longValueExact(); }
        catch (NumberFormatException | ArithmeticException invalid) {
            throw new IOException("Player challenge number is not an exact integer: " + key, invalid);
        }
    }

    private static boolean safeRegularFile(Path path) {
        return path != null && !Files.isSymbolicLink(path)
                && Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS);
    }

    private static boolean safePath(Path path) {
        Path current = path.toAbsolutePath().normalize();
        boolean first = true;
        while (current != null) {
            if (Files.isSymbolicLink(current)) return false;
            if (Files.exists(current, LinkOption.NOFOLLOW_LINKS)) {
                if (first && !Files.isRegularFile(current, LinkOption.NOFOLLOW_LINKS)) return false;
                if (!first && !Files.isDirectory(current, LinkOption.NOFOLLOW_LINKS)) return false;
            }
            first = false;
            current = current.getParent();
        }
        return true;
    }

    private static void force(Path path) throws IOException {
        try (FileChannel channel = FileChannel.open(path, StandardOpenOption.WRITE)) {
            channel.force(true);
        }
    }

    private static void atomicMove(Path source, Path target) throws IOException {
        try {
            Files.move(source, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException unsupported) {
            throw new IOException("Atomic player challenge registry replacement is unavailable.", unsupported);
        }
    }
}
