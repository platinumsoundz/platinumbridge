package com.platinum.core.encounter;

import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.LivingEntity;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.persistence.PersistentDataType;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Logger;

/**
 * Shared persistent encounter ledger. Bosses use it immediately; other adapters
 * can use the same API for mini-bosses, hordes, dungeons, arenas and waves.
 * Active encounters are interrupted on restart rather than silently replayed.
 */
public final class EncounterDirector implements AutoCloseable {
    public enum Type { BOSS, MINI_BOSS, HORDE, DUNGEON, ARENA, WAVE }
    public enum State { ACTIVE, COMPLETED, FAILED, CANCELLED, INTERRUPTED }
    public record Snapshot(String id, Type type, UUID entityId, long startedAt,
                           long updatedAt, State state, Map<UUID, Double> contributions) { }

    private static final long MAXIMUM_FILE_BYTES = 8L * 1024L * 1024L;
    private final Logger logger;
    private final Path file;
    private final NamespacedKey encounterKey;
    private final NamespacedKey telegraphKey;
    private final Map<String, MutableEncounter> encounters = new LinkedHashMap<>();
    private boolean available = true;
    private boolean dirty;

    public EncounterDirector(JavaPlugin plugin) {
        this.logger = plugin.getLogger();
        this.file = plugin.getDataFolder().toPath().resolve("encounters").resolve("ledger.yml");
        this.encounterKey = com.platinum.core.persistence.PersistentDataKeys.key("encounter_id");
        this.telegraphKey = com.platinum.core.persistence.PersistentDataKeys.key("encounter_telegraph_at");
        load();
    }

    public synchronized boolean available() { return available; }

    public synchronized boolean begin(LivingEntity entity, Type type) {
        if (entity == null) return false;
        return begin(key(entity.getUniqueId()), entity, type);
    }

    /** Attach multiple mobs to one shared horde/wave encounter ID. */
    public synchronized boolean begin(String encounterId, LivingEntity entity, Type type) {
        requirePrimaryThread();
        String id = normalizeId(encounterId);
        if (!available || entity == null || type == null || !entity.isValid() || entity.isDead()) return false;
        MutableEncounter existing = encounters.get(id);
        if (existing != null) {
            if (EncounterRules.mayResume(type, existing.state) && existing.type == type) {
                existing.state = State.ACTIVE;
                existing.updatedAt = System.currentTimeMillis();
                dirty = true;
                if (!persist()) {
                    existing.state = State.INTERRUPTED;
                    return false;
                }
            }
            if (existing.state != State.ACTIVE || existing.type != type) return false;
            entity.getPersistentDataContainer().set(encounterKey, PersistentDataType.STRING, id);
            return true;
        }
        Map<String, MutableEncounter> before = new LinkedHashMap<>(encounters);
        pruneTerminal();
        long active = encounters.values().stream().filter(item -> item.state == State.ACTIVE).count();
        if (active >= EncounterRules.MAXIMUM_ACTIVE || encounters.size() >= EncounterRules.MAXIMUM_HISTORY) {
            encounters.clear();
            encounters.putAll(before);
            return false;
        }
        long now = System.currentTimeMillis();
        MutableEncounter created = new MutableEncounter(id, type, entity.getUniqueId(), now);
        encounters.put(id, created);
        if (!persist()) {
            encounters.clear();
            encounters.putAll(before);
            return false;
        }
        entity.getPersistentDataContainer().set(encounterKey, PersistentDataType.STRING, id);
        return true;
    }

    public synchronized boolean contribute(LivingEntity entity, UUID playerId, double damage) {
        return entity != null && contribute(
                entity.getPersistentDataContainer().get(encounterKey, PersistentDataType.STRING)
                        == null ? key(entity.getUniqueId())
                        : entity.getPersistentDataContainer().get(encounterKey, PersistentDataType.STRING),
                playerId, damage);
    }

    public synchronized boolean contribute(String encounterId, UUID playerId, double damage) {
        requirePrimaryThread();
        MutableEncounter encounter = encounters.get(normalizeId(encounterId));
        double accepted = EncounterRules.acceptedDamage(damage);
        if (!available || encounter == null || encounter.state != State.ACTIVE
                || playerId == null || accepted <= 0.0D) return false;
        boolean present = encounter.contributions.containsKey(playerId);
        if (!EncounterRules.mayAddParticipant(encounter.contributions.size(), present)) return false;
        encounter.contributions.merge(playerId, accepted, (before, added) ->
                Math.min(1_000_000_000.0D, before + added));
        encounter.updatedAt = System.currentTimeMillis();
        dirty = true;
        return true;
    }

    public synchronized boolean telegraphReady(LivingEntity entity, UUID playerId,
                                               long nowMillis, long cooldownMillis) {
        requirePrimaryThread();
        MutableEncounter encounter = find(entity);
        if (!available || encounter == null || encounter.state != State.ACTIVE || playerId == null) return false;
        long previous = encounter.telegraphs.getOrDefault(playerId, 0L);
        if (!EncounterRules.telegraphReady(nowMillis, previous, cooldownMillis)) return false;
        encounter.telegraphs.put(playerId, nowMillis);
        encounter.updatedAt = nowMillis;
        dirty = true;
        return true;
    }

    public synchronized Map<UUID, Double> contributions(LivingEntity entity) {
        if (!available) return Map.of();
        MutableEncounter encounter = find(entity);
        if (encounter == null || encounter.state != State.ACTIVE) return Map.of();
        return Map.copyOf(encounter.contributions);
    }

    public synchronized Snapshot snapshot(LivingEntity entity) {
        MutableEncounter encounter = find(entity);
        return encounter == null ? null : encounter.snapshot();
    }

    public synchronized boolean complete(LivingEntity entity, State terminalState) {
        if (entity == null) return false;
        String id = entity.getPersistentDataContainer().get(encounterKey, PersistentDataType.STRING);
        return complete(id == null ? key(entity.getUniqueId()) : id, terminalState);
    }

    public synchronized boolean complete(String encounterId, State terminalState) {
        requirePrimaryThread();
        MutableEncounter encounter = encounters.get(normalizeId(encounterId));
        if (!available || encounter == null || encounter.state != State.ACTIVE
                || terminalState == null || terminalState == State.ACTIVE) return false;
        encounter.state = terminalState;
        encounter.updatedAt = System.currentTimeMillis();
        dirty = true;
        return persist();
    }

    public synchronized void flush() {
        requirePrimaryThread();
        if (available && dirty) persist();
    }

    public synchronized int activeCount() {
        return (int) encounters.values().stream().filter(item -> item.state == State.ACTIVE).count();
    }

    private MutableEncounter find(LivingEntity entity) {
        if (entity == null) return null;
        String id = entity.getPersistentDataContainer().get(encounterKey, PersistentDataType.STRING);
        if (id == null) id = key(entity.getUniqueId());
        return encounters.get(id);
    }

    /** Returns false for symbolic links, directories and other non-regular ledger paths. */
    static boolean isSafeLedgerPath(Path path) {
        if (path == null) return false;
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

    private void load() {
        if (!isSafeLedgerPath(file)) {
            available = false;
            logger.severe("[Encounter] Ledger path is unsafe; encounter creation and rewards are disabled.");
            return;
        }
        if (!Files.exists(file, LinkOption.NOFOLLOW_LINKS)) return;
        try {
            if (Files.size(file) > MAXIMUM_FILE_BYTES) throw new IOException("Encounter ledger exceeds 8 MiB.");
            YamlConfiguration yaml = new YamlConfiguration();
            try { yaml.load(file.toFile()); }
            catch (org.bukkit.configuration.InvalidConfigurationException invalid) {
                throw new IOException("Encounter ledger YAML is invalid.", invalid);
            }
            ConfigurationSection root = yaml.getConfigurationSection("encounters");
            if (root == null && !yaml.getKeys(false).isEmpty()) {
                throw new IOException("Encounter ledger has an unexpected root.");
            }
            if (root != null) {
                for (String id : root.getKeys(false)) {
                    if (encounters.size() >= EncounterRules.MAXIMUM_HISTORY) {
                        throw new IOException("Encounter history exceeds its record limit.");
                    }
                    if (!normalizeId(id).equals(id)) throw new IOException("Non-canonical encounter ID: " + id);
                    ConfigurationSection section = root.getConfigurationSection(id);
                    if (section == null) throw new IOException("Invalid encounter record: " + id);
                    Type type = Type.valueOf(section.getString("type", ""));
                    State state = State.valueOf(section.getString("state", ""));
                    UUID entityId = UUID.fromString(section.getString("entity", ""));
                    long startedAt = section.getLong("started-at", 0L);
                    long updatedAt = section.getLong("updated-at", startedAt);
                    if (startedAt < 0L || updatedAt < startedAt) {
                        throw new IOException("Invalid encounter timestamps: " + id);
                    }
                    MutableEncounter item = new MutableEncounter(id, type, entityId, startedAt);
                    item.updatedAt = updatedAt;
                    item.state = state == State.ACTIVE ? State.INTERRUPTED : state;
                    ConfigurationSection contributions = section.getConfigurationSection("contributions");
                    if (contributions != null) {
                        if (contributions.getKeys(false).size() > EncounterRules.MAXIMUM_PARTICIPANTS) {
                            throw new IOException("Encounter participant limit exceeded: " + id);
                        }
                        for (String player : contributions.getKeys(false)) {
                            double value = contributions.getDouble(player, Double.NaN);
                            if (!Double.isFinite(value) || value < 0.0D) {
                                throw new IOException("Invalid encounter contribution: " + id);
                            }
                            item.contributions.put(UUID.fromString(player), value);
                        }
                    }
                    encounters.put(id, item);
                }
            }
            if (encounters.values().stream().anyMatch(item -> item.state == State.INTERRUPTED)) {
                dirty = true;
                persist();
            }
        } catch (Exception failure) {
            available = false;
            encounters.clear();
            logger.severe("[Encounter] Ledger unavailable; encounter creation and rewards are disabled. "
                    + "Original data preserved: " + failure.getMessage());
        }
    }

    private boolean persist() {
        Path temporary = file.resolveSibling(file.getFileName() + ".tmp");
        Path backup = file.resolveSibling(file.getFileName() + ".bak");
        try {
            if (!isSafeLedgerPath(file) || !isSafeLedgerPath(temporary) || !isSafeLedgerPath(backup)) {
                throw new IOException("Encounter ledger, backup or temporary path is unsafe.");
            }
            YamlConfiguration yaml = new YamlConfiguration();
            for (MutableEncounter item : encounters.values()) {
                String root = "encounters." + item.id;
                yaml.set(root + ".type", item.type.name());
                yaml.set(root + ".entity", item.entityId.toString());
                yaml.set(root + ".started-at", item.startedAt);
                yaml.set(root + ".updated-at", item.updatedAt);
                yaml.set(root + ".state", item.state.name());
                for (Map.Entry<UUID, Double> contribution : item.contributions.entrySet()) {
                    yaml.set(root + ".contributions." + contribution.getKey(), contribution.getValue());
                }
            }
            Files.createDirectories(file.getParent());
            yaml.save(temporary.toFile());
            if (Files.size(temporary) > MAXIMUM_FILE_BYTES) throw new IOException("Encounter ledger exceeds 8 MiB.");
            if (Files.exists(file, LinkOption.NOFOLLOW_LINKS)) {
                if (Files.size(file) > MAXIMUM_FILE_BYTES) {
                    throw new IOException("Existing encounter ledger exceeds 8 MiB; refusing backup rotation.");
                }
                Files.copy(file, backup, StandardCopyOption.REPLACE_EXISTING);
            }
            try {
                Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (java.nio.file.AtomicMoveNotSupportedException unsupported) {
                Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
            }
            dirty = false;
            return true;
        } catch (IOException failure) {
            available = false;
            logger.severe("[Encounter] Could not persist encounter state; new encounters are disabled: "
                    + failure.getMessage());
            try { Files.deleteIfExists(temporary); } catch (IOException ignored) { }
            return false;
        }
    }

    private void pruneTerminal() {
        if (encounters.size() < EncounterRules.MAXIMUM_HISTORY) return;
        List<MutableEncounter> terminal = encounters.values().stream()
                .filter(item -> item.state != State.ACTIVE)
                .sorted(Comparator.comparingLong(item -> item.updatedAt)).toList();
        int remove = encounters.size() - EncounterRules.MAXIMUM_HISTORY + 1;
        for (int index = 0; index < Math.min(remove, terminal.size()); index++) {
            encounters.remove(terminal.get(index).id);
        }
    }

    private static String key(UUID entityId) { return "encounter:" + entityId; }

    private static String normalizeId(String value) {
        if (value == null) throw new IllegalArgumentException("Encounter ID is required.");
        String id = value.trim().toLowerCase(java.util.Locale.ROOT);
        if (!id.matches("[a-z0-9][a-z0-9._:-]{0,127}")) {
            throw new IllegalArgumentException("Invalid encounter ID.");
        }
        return id;
    }

    private static void requirePrimaryThread() {
        if (!org.bukkit.Bukkit.isPrimaryThread()) {
            throw new IllegalStateException("Encounter operations must run on the server thread.");
        }
    }

    @Override
    public synchronized void close() {
        if (!available) return;
        for (MutableEncounter item : encounters.values()) {
            if (item.state == State.ACTIVE) {
                item.state = State.INTERRUPTED;
                item.updatedAt = System.currentTimeMillis();
                dirty = true;
            }
        }
        if (dirty) persist();
    }

    private static final class MutableEncounter {
        private final String id;
        private final Type type;
        private final UUID entityId;
        private final long startedAt;
        private long updatedAt;
        private State state = State.ACTIVE;
        private final Map<UUID, Double> contributions = new LinkedHashMap<>();
        private final Map<UUID, Long> telegraphs = new LinkedHashMap<>();

        private MutableEncounter(String id, Type type, UUID entityId, long startedAt) {
            this.id = id;
            this.type = type;
            this.entityId = entityId;
            this.startedAt = startedAt;
            this.updatedAt = startedAt;
        }

        private Snapshot snapshot() {
            return new Snapshot(id, type, entityId, startedAt, updatedAt, state,
                    Map.copyOf(contributions));
        }
    }
}
