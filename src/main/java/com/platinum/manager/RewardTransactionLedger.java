package com.platinum.manager;

import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.logging.Logger;

/**
 * Durable at-most-once gate for reward distribution.
 *
 * A transaction is recorded as STARTED before any provider is invoked.
 * STARTED and FAILED transactions are deliberately not replayed automatically:
 * a provider may have completed an external side effect before a crash/error.
 * Such transactions require operator reconciliation.
 */
public final class RewardTransactionLedger {

    public enum State {
        STARTED,
        COMPLETED,
        FAILED
    }

    public enum BeginResult {
        STARTED,
        ALREADY_EXISTS,
        UNAVAILABLE
    }

    private final Logger logger;
    private final Path file;
    private final Map<String, State> transactions = new LinkedHashMap<>();
    private boolean available = true;

    public RewardTransactionLedger(JavaPlugin plugin) {
        this(plugin.getDataFolder().toPath(), plugin.getLogger());
    }

    RewardTransactionLedger(Path dataFolder, Logger logger) {
        this.logger = Objects.requireNonNull(logger, "logger");
        this.file = Objects.requireNonNull(dataFolder, "dataFolder").resolve("reward-transactions.yml");
        load();
    }

    public synchronized BeginResult begin(String transactionId) {
        String id = storageKey(transactionId);
        if (!available) {
            return BeginResult.UNAVAILABLE;
        }
        if (transactions.containsKey(id)) {
            return BeginResult.ALREADY_EXISTS;
        }
        transactions.put(id, State.STARTED);
        if (!persist()) {
            transactions.remove(id);
            return BeginResult.UNAVAILABLE;
        }
        return BeginResult.STARTED;
    }

    public synchronized boolean complete(String transactionId) {
        return transition(transactionId, State.COMPLETED);
    }

    public synchronized boolean fail(String transactionId) {
        return transition(transactionId, State.FAILED);
    }

    public synchronized State state(String transactionId) {
        return transactions.get(storageKey(transactionId));
    }

    public synchronized boolean isAvailable() {
        return available;
    }

    public synchronized int size() {
        return transactions.size();
    }

    public synchronized Map<State, Long> stateCounts() {
        Map<State, Long> counts = new LinkedHashMap<>();
        for (State state : State.values()) counts.put(state, 0L);
        for (State state : transactions.values()) counts.put(state, counts.get(state) + 1L);
        return java.util.Collections.unmodifiableMap(counts);
    }

    private boolean transition(String transactionId, State next) {
        String id = storageKey(transactionId);
        if (!available || transactions.get(id) != State.STARTED) {
            return false;
        }
        transactions.put(id, next);
        if (!persist()) {
            transactions.put(id, State.STARTED);
            return false;
        }
        return true;
    }

    private void load() {
        Path backup = file.resolveSibling(file.getFileName() + ".bak");
        try {
            if (!Files.isRegularFile(file)) {
                if (Files.isRegularFile(backup)) {
                    transactions.putAll(readLedger(backup));
                    logger.warning("Primary reward ledger missing; recovered its last known-good backup.");
                }
                return;
            }
            try {
                transactions.putAll(readLedger(file));
            } catch (Exception primaryFailure) {
                if (!Files.isRegularFile(backup)) throw primaryFailure;
                transactions.putAll(readLedger(backup));
                logger.warning("Primary reward ledger was invalid; loaded the last known-good backup. "
                        + "The damaged primary file was preserved for inspection.");
            }
        } catch (Exception failure) {
            available = false;
            logger.severe("Reward ledger could not be loaded; reward distribution is disabled: "
                    + failure.getMessage());
        }
    }

    private static Map<String, State> readLedger(Path source) throws IOException {
        YamlConfiguration yaml = new YamlConfiguration();
        try {
            yaml.load(source.toFile());
        } catch (org.bukkit.configuration.InvalidConfigurationException invalid) {
            throw new IOException("Invalid reward ledger YAML: " + source, invalid);
        }
        Map<String, State> restored = new LinkedHashMap<>();
        for (String key : yaml.getKeys(false)) {
            String decoded;
            try {
                decoded = new String(Base64.getUrlDecoder().decode(key), StandardCharsets.UTF_8);
                if (!storageKey(decoded).equals(key)) throw new IllegalArgumentException("Non-canonical transaction key.");
                restored.put(key, State.valueOf(yaml.getString(key)));
            } catch (RuntimeException invalid) {
                throw new IOException("Invalid reward transaction entry: " + key, invalid);
            }
        }
        return restored;
    }

    static boolean isValidLedgerFile(Path candidate) {
        if (!Files.isRegularFile(candidate)) return false;
        try {
            readLedger(candidate);
            return true;
        } catch (IOException invalid) {
            return false;
        }
    }

    private boolean persist() {
        Path temporary = file.resolveSibling(file.getFileName() + ".tmp");
        try {
            Files.createDirectories(file.getParent());
            YamlConfiguration yaml = new YamlConfiguration();
            for (Map.Entry<String, State> entry : transactions.entrySet()) {
                yaml.set(entry.getKey(), entry.getValue().name());
            }
            Files.writeString(temporary, yaml.saveToString(), StandardCharsets.UTF_8);
            Path backup = file.resolveSibling(file.getFileName() + ".bak");
            if (Files.isRegularFile(file)) {
                if (isValidLedgerFile(file)) {
                    Files.copy(file, backup, StandardCopyOption.REPLACE_EXISTING);
                } else if (!Files.isRegularFile(backup)) {
                    throw new IOException("Refusing to replace an invalid reward ledger without a known-good backup.");
                }
            }
            try {
                Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException unsupported) {
                Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
            }
            return true;
        } catch (IOException failure) {
            available = false;
            logger.severe("Reward ledger could not be saved; reward distribution is disabled: "
                    + failure.getMessage());
            try {
                Files.deleteIfExists(temporary);
            } catch (IOException cleanupFailure) {
                logger.warning("Could not remove temporary reward ledger: "
                        + cleanupFailure.getMessage());
            }
            return false;
        }
    }

    private static String storageKey(String transactionId) {
        String normalized = normalize(transactionId);
        return Base64.getUrlEncoder().withoutPadding()
                .encodeToString(normalized.getBytes(StandardCharsets.UTF_8));
    }

    private static String normalize(String transactionId) {
        String id = Objects.requireNonNull(transactionId, "transactionId").trim();
        if (!id.matches("[A-Za-z0-9][A-Za-z0-9._:-]{0,127}")) {
            throw new IllegalArgumentException("Invalid reward transaction ID.");
        }
        return id;
    }
}
