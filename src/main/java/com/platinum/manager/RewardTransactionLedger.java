package com.platinum.manager;

import com.platinum.core.transaction.TransactionId;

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

    static final long MAX_FILE_BYTES = 16L * 1024L * 1024L;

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

    public synchronized BeginResult begin(TransactionId transactionId) {
        return begin(Objects.requireNonNull(transactionId, "transactionId").toString());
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

    public synchronized boolean complete(TransactionId transactionId) {
        return complete(Objects.requireNonNull(transactionId, "transactionId").toString());
    }

    public synchronized boolean complete(String transactionId) {
        return transition(transactionId, State.COMPLETED);
    }

    public synchronized boolean fail(TransactionId transactionId) {
        return fail(Objects.requireNonNull(transactionId, "transactionId").toString());
    }

    public synchronized boolean fail(String transactionId) {
        return transition(transactionId, State.FAILED);
    }

    public synchronized State state(TransactionId transactionId) {
        return state(Objects.requireNonNull(transactionId, "transactionId").toString());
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
        Path backup = backupPath();
        try {
            if (!isSafeParentPath(file) || !isSafePath(backup)
                    || !isSafePath(backupTemporaryPath()) || !isSafePath(temporaryPath())) {
                throw new IOException("Reward ledger paths or parent directories are unsafe.");
            }
            boolean primaryPresent = Files.exists(file, java.nio.file.LinkOption.NOFOLLOW_LINKS);
            boolean backupPresent = Files.exists(backup, java.nio.file.LinkOption.NOFOLLOW_LINKS);
            if (backupPresent && !isSafeRegularFile(backup)) {
                throw new IOException("Reward ledger backup path is not a safe regular file.");
            }
            if (primaryPresent && !isSafeRegularFile(file)) {
                if (!isValidLedgerFile(backup)) {
                    throw new IOException("Reward ledger primary path is unsafe and no validated backup is available.");
                }
                transactions.putAll(readLedger(backup));
                logger.warning("Unsafe primary reward ledger path; recovered the last known-good backup.");
                return;
            }
            if (!primaryPresent) {
                if (backupPresent) {
                    transactions.putAll(readLedger(backup));
                    logger.warning("Primary reward ledger missing; recovered its last known-good backup.");
                }
                return;
            }
            try {
                transactions.putAll(readLedger(file));
            } catch (Exception primaryFailure) {
                if (!isValidLedgerFile(backup)) throw primaryFailure;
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
        if (!isSafeRegularFile(source)) {
            throw new IOException("Reward ledger path is not a safe regular file.");
        }
        if (Files.size(source) > MAX_FILE_BYTES) {
            throw new IOException("Reward ledger exceeds its 16 MiB safety limit.");
        }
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
        if (!isSafeRegularFile(candidate)) return false;
        try {
            if (Files.size(candidate) > MAX_FILE_BYTES) return false;
        } catch (IOException unavailable) {
            return false;
        }
        try {
            readLedger(candidate);
            return true;
        } catch (IOException invalid) {
            return false;
        }
    }

    private boolean persist() {
        Path temporary = temporaryPath();
        Path backup = backupPath();
        Path backupTemporary = backupTemporaryPath();
        try {
            if (!isSafeParentPath(file) || !isSafePath(backup)
                    || !isSafePath(backupTemporary) || !isSafePath(temporary)) {
                throw new IOException("Reward ledger paths or parent directories are unsafe.");
            }
            Files.createDirectories(file.getParent());
            if (!isSafeParentPath(file)) throw new IOException("Reward ledger parent became unsafe.");
            if (Files.exists(backup, java.nio.file.LinkOption.NOFOLLOW_LINKS)
                    && !isSafeRegularFile(backup)) {
                throw new IOException("Reward ledger backup path is unsafe.");
            }
            if (Files.exists(temporary, java.nio.file.LinkOption.NOFOLLOW_LINKS)
                    && !isSafeRegularFile(temporary)) {
                throw new IOException("Reward ledger temporary path is unsafe.");
            }
            if (Files.exists(file, java.nio.file.LinkOption.NOFOLLOW_LINKS)
                    && !isSafeRegularFile(file) && !isValidLedgerFile(backup)) {
                throw new IOException("Refusing to replace an unsafe reward ledger primary without a valid backup.");
            }
            YamlConfiguration yaml = new YamlConfiguration();
            for (Map.Entry<String, State> entry : transactions.entrySet()) {
                yaml.set(entry.getKey(), entry.getValue().name());
            }
            String serialized = yaml.saveToString();
            if (serialized.getBytes(StandardCharsets.UTF_8).length > MAX_FILE_BYTES) {
                throw new IOException("Reward ledger exceeds its 16 MiB safety limit.");
            }
            byte[] serializedBytes = serialized.getBytes(StandardCharsets.UTF_8);
            try (var channel = java.nio.channels.FileChannel.open(temporary,
                    java.nio.file.StandardOpenOption.CREATE,
                    java.nio.file.StandardOpenOption.TRUNCATE_EXISTING,
                    java.nio.file.StandardOpenOption.WRITE,
                    java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
                java.nio.ByteBuffer buffer = java.nio.ByteBuffer.wrap(serializedBytes);
                while (buffer.hasRemaining()) channel.write(buffer);
                channel.force(true);
            }
            readLedger(temporary);
            if (isSafeRegularFile(file)) {
                if (isValidLedgerFile(file)) {
                    Files.copy(file, backupTemporary, StandardCopyOption.REPLACE_EXISTING);
                    forceFile(backupTemporary);
                    if (!isValidLedgerFile(backupTemporary)) {
                        throw new IOException("Reward ledger backup candidate failed validation.");
                    }
                    moveAtomically(backupTemporary, backup);
                } else if (!isValidLedgerFile(backup)) {
                    throw new IOException("Refusing to replace an invalid reward ledger without a known-good backup.");
                } else {
                    preserveInvalidPrimary();
                }
            }
            moveAtomically(temporary, file);
            return true;
        } catch (IOException failure) {
            available = false;
            logger.severe("Reward ledger could not be saved; reward distribution is disabled: "
                    + failure.getMessage());
            try {
                Files.deleteIfExists(temporary);
                Files.deleteIfExists(backupTemporary);
            } catch (IOException cleanupFailure) {
                logger.warning("Could not remove temporary reward ledger: "
                        + cleanupFailure.getMessage());
            }
            return false;
        }
    }


    private void preserveInvalidPrimary() throws IOException {
        Path archive = file.resolveSibling(file.getFileName() + ".corrupt-" + java.util.UUID.randomUUID());
        if (!isSafePath(archive)) throw new IOException("Reward ledger archive path is unsafe.");
        try {
            Files.move(file, archive, java.nio.file.StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException unsupported) {
            throw new IOException("Atomic preservation of the damaged reward ledger is unavailable.", unsupported);
        }
    }

    private Path backupPath() {
        return file.resolveSibling(file.getFileName() + ".bak");
    }

    private Path temporaryPath() {
        return file.resolveSibling(file.getFileName() + ".tmp");
    }

    private Path backupTemporaryPath() {
        return file.resolveSibling(file.getFileName() + ".bak.tmp");
    }

    private static void forceFile(Path path) throws IOException {
        try (var channel = java.nio.channels.FileChannel.open(path,
                java.nio.file.StandardOpenOption.WRITE, java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
            channel.force(true);
        }
    }

    private static void moveAtomically(Path source, Path destination) throws IOException {
        try {
            Files.move(source, destination, StandardCopyOption.REPLACE_EXISTING,
                    java.nio.file.StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException unsupported) {
            throw new IOException("Atomic reward ledger replacement is unavailable; refusing a non-atomic save.",
                    unsupported);
        }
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

    private static boolean isSafeRegularFile(Path path) {
        return isSafePath(path) && Files.isRegularFile(path, java.nio.file.LinkOption.NOFOLLOW_LINKS);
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
