package com.platinum.core.economy;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import com.platinum.core.persistence.SafeFileIO;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.Base64;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Platinum-owned economy balances with a durable write-ahead transaction journal.
 *
 * The append-only journal is the recovery source for committed mutations. The
 * YAML file is a compact operational snapshot; a failed snapshot write does
 * not undo a transaction whose journal record has already been forced to disk.
 */
public final class NativeEconomyProvider implements TransactionalEconomyProvider {

    private static final BigDecimal MAX_BALANCE = new BigDecimal("1000000000000.00");
    static final long MAX_SNAPSHOT_BYTES = 64L * 1024L * 1024L;
    private final JavaPlugin plugin;
    private final Path file;
    private final YamlConfiguration data = new YamlConfiguration();
    private final EconomyJournal journal;

    public NativeEconomyProvider(JavaPlugin plugin) throws IOException {
        this(plugin, Objects.requireNonNull(plugin, "plugin").getDataFolder().toPath().resolve("economy"));
    }

    NativeEconomyProvider(JavaPlugin plugin, Path directory) throws IOException {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        directory = Objects.requireNonNull(directory, "directory").toAbsolutePath().normalize();
        requireSafeDirectoryPath(directory);
        Files.createDirectories(directory);
        requireSafeDirectoryPath(directory);
        this.file = directory.resolve("balances.yml");
        Path backup = file.resolveSibling(file.getFileName() + ".bak");
        Path temporary = file.resolveSibling(file.getFileName() + ".tmp");
        Path backupTemporary = backup.resolveSibling(backup.getFileName() + ".tmp");
        requireSafePath(file);
        requireSafePath(backup);
        requireSafePath(temporary);
        requireSafePath(backupTemporary);
        if (Files.exists(file, java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
            try {
                loadSnapshot(data, file);
                validateSnapshot();
            } catch (IOException | InvalidConfigurationException invalid) {
                if (!Files.exists(backup, java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
                    throw new IOException("Native economy balances are invalid and no backup exists.", invalid);
                }
                try {
                    YamlConfiguration verifiedBackup = new YamlConfiguration();
                    loadSnapshot(verifiedBackup, backup);
                    validateConfiguration(verifiedBackup);
                    preserveCorruptSnapshot();
                    data.loadFromString(verifiedBackup.saveToString());
                    validateSnapshot();
                    writeSnapshot(false);
                    plugin.getLogger().warning("[Economy] Restored balances from the verified backup; "
                            + "the damaged primary was preserved for inspection.");
                } catch (IOException | InvalidConfigurationException backupFailure) {
                    backupFailure.addSuppressed(invalid);
                    throw new IOException("Native economy primary and backup snapshots are both invalid.", backupFailure);
                }
            }
        } else if (Files.exists(backup, java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
            try {
                loadSnapshot(data, backup);
                validateSnapshot();
                writeSnapshot(false);
                plugin.getLogger().warning("[Economy] Restored missing balances snapshot from backup.");
            } catch (IOException | InvalidConfigurationException invalidBackup) {
                throw new IOException("Native economy backup snapshot is invalid.", invalidBackup);
            }
        }
        this.journal = new EconomyJournal(directory.resolve("transactions.log"));
        recoverJournal();
    }

    /** Read-only journal snapshot for staff reconciliation; no balances are changed. */
    public synchronized JournalSummary journalSummary() {
        return summarize(journal.entries());
    }

    private void persist() {
        try {
            writeSnapshot(true);
        } catch (IOException failure) {
            throw new IllegalStateException("Could not persist Platinum economy balances.", failure);
        }
    }

    private void validateSnapshot() throws IOException {
        org.bukkit.configuration.ConfigurationSection balances = data.getConfigurationSection("balances");
        if (balances == null) return;
        for (String rawId : balances.getKeys(false)) {
            try {
                UUID.fromString(rawId);
                BigDecimal value = new BigDecimal(data.getString("balances." + rawId, ""));
                BigDecimal normalized = value.setScale(2, RoundingMode.UNNECESSARY);
                if (normalized.signum() < 0 || normalized.compareTo(MAX_BALANCE) > 0) {
                    throw new IllegalArgumentException("Balance is outside the permitted range.");
                }
            } catch (RuntimeException invalid) {
                throw new IOException("Invalid stored economy balance for account " + rawId + ".", invalid);
            }
        }
    }

    private void preserveCorruptSnapshot() throws IOException {
        if (!Files.exists(file, java.nio.file.LinkOption.NOFOLLOW_LINKS)) return;
        requireSafePath(file);
        if (!Files.isRegularFile(file, java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
            throw new IOException("Native economy snapshot is not a regular file.");
        }
        Path corrupt = file.resolveSibling(file.getFileName() + ".corrupt-" + UUID.randomUUID());
        requireSafePath(corrupt);
        try {
            Files.move(file, corrupt, StandardCopyOption.ATOMIC_MOVE);
        } catch (java.nio.file.AtomicMoveNotSupportedException unsupported) {
            throw new IOException("Atomic preservation of the damaged economy snapshot is unavailable.", unsupported);
        }
    }

    /**
     * Rotates only a parseable primary snapshot into .bak. A corrupt primary is
     * preserved separately and never allowed to overwrite the last good backup.
     */
    private void writeSnapshot(boolean rotateBackup) throws IOException {
        Path backup = file.resolveSibling(file.getFileName() + ".bak");
        Path temporary = file.resolveSibling(file.getFileName() + ".tmp");
        Path backupTemporary = backup.resolveSibling(backup.getFileName() + ".tmp");
        requireSafePath(file);
        requireSafePath(backup);
        requireSafePath(temporary);
        requireSafePath(backupTemporary);
        Path journalFile = file.resolveSibling("transactions.log");
        requireDistinctStorageFiles(file, backup, temporary, backupTemporary, journalFile);
        if (rotateBackup && Files.exists(file, java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
            YamlConfiguration previous = new YamlConfiguration();
            boolean previousValid = true;
            try {
                loadSnapshot(previous, file);
                validateConfiguration(previous);
            } catch (IOException | InvalidConfigurationException invalidPrevious) {
                try {
                    YamlConfiguration verifiedBackup = new YamlConfiguration();
                    loadSnapshot(verifiedBackup, backup);
                    validateConfiguration(verifiedBackup);
                } catch (IOException | InvalidConfigurationException invalidBackup) {
                    invalidBackup.addSuppressed(invalidPrevious);
                    throw new IOException("Invalid economy primary has no verified backup; refusing replacement.",
                            invalidBackup);
                }
                previousValid = false;
                preserveCorruptSnapshot();
                plugin.getLogger().warning("[Economy] Existing balance snapshot was invalid; "
                        + "preserving it and keeping the verified backup.");
            }
            if (previousValid) {
                try {
                    copySnapshotNoFollow(file, backupTemporary);
                    YamlConfiguration backupCandidate = new YamlConfiguration();
                    try {
                        loadSnapshot(backupCandidate, backupTemporary);
                        validateConfiguration(backupCandidate);
                    } catch (InvalidConfigurationException invalidBackupCandidate) {
                        throw new IOException("Native economy backup candidate failed YAML validation.",
                                invalidBackupCandidate);
                    }
                    moveReplace(backupTemporary, backup);
                } finally {
                    Files.deleteIfExists(backupTemporary);
                }
            }
        }

        SafeFileIO.writeRegularFileNoFollow(temporary,
                data.saveToString().getBytes(StandardCharsets.UTF_8), MAX_SNAPSHOT_BYTES);
        try {
            YamlConfiguration candidate = new YamlConfiguration();
            try {
                loadSnapshot(candidate, temporary);
                validateConfiguration(candidate);
            } catch (InvalidConfigurationException invalidCandidate) {
                throw new IOException("Native economy snapshot candidate failed YAML validation.", invalidCandidate);
            }
            moveReplace(temporary, file);
        } catch (IOException failure) {
            Files.deleteIfExists(temporary);
            throw failure;
        }
    }

    private void validateConfiguration(YamlConfiguration configuration) throws IOException {
        org.bukkit.configuration.ConfigurationSection balances = configuration.getConfigurationSection("balances");
        if (balances == null) return;
        for (String rawId : balances.getKeys(false)) {
            try {
                UUID.fromString(rawId);
                BigDecimal value = new BigDecimal(configuration.getString("balances." + rawId, ""));
                BigDecimal normalized = value.setScale(2, RoundingMode.UNNECESSARY);
                if (normalized.signum() < 0 || normalized.compareTo(MAX_BALANCE) > 0) {
                    throw new IllegalArgumentException("Balance is outside the permitted range.");
                }
            } catch (RuntimeException invalid) {
                throw new IOException("Invalid stored economy balance for account " + rawId + ".", invalid);
            }
        }
    }

    private static void loadSnapshot(YamlConfiguration target, Path path)
            throws IOException, InvalidConfigurationException {
        byte[] bytes = readSnapshotNoFollow(path);
        try {
            String decoded = StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(bytes)).toString();
            target.loadFromString(decoded);
        } catch (CharacterCodingException malformed) {
            throw new IOException("Native economy snapshot is not valid UTF-8.", malformed);
        }
    }

    private static byte[] readSnapshotNoFollow(Path path) throws IOException {
        requireSafePath(path);
        if (!Files.isRegularFile(path, java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
            throw new IOException("Native economy snapshot is not a regular file.");
        }
        try (FileChannel channel = FileChannel.open(path, StandardOpenOption.READ,
                java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
            long initialSize = channel.size();
            if (initialSize > MAX_SNAPSHOT_BYTES) {
                throw new IOException("Native economy snapshot exceeds 64 MiB.");
            }
            ByteArrayOutputStream output = new ByteArrayOutputStream((int) initialSize);
            ByteBuffer buffer = ByteBuffer.allocate(16 * 1024);
            long total = 0L;
            while (true) {
                int read = channel.read(buffer);
                if (read < 0) break;
                if (read == 0) continue;
                total += read;
                if (total > MAX_SNAPSHOT_BYTES) {
                    throw new IOException("Native economy snapshot exceeds 64 MiB.");
                }
                buffer.flip();
                byte[] chunk = new byte[buffer.remaining()];
                buffer.get(chunk);
                output.write(chunk);
                buffer.clear();
            }
            if (total != initialSize || channel.size() != initialSize) {
                throw new IOException("Native economy snapshot changed while it was being read.");
            }
            return output.toByteArray();
        }
    }

    private static void copySnapshotNoFollow(Path source, Path destination) throws IOException {
        SafeFileIO.copyRegularFileNoFollow(source, destination, MAX_SNAPSHOT_BYTES);
    }

    static void validateSnapshotFile(Path path) throws IOException {
        readSnapshotNoFollow(path);
    }

    static void requireDistinctStorageFiles(Path... paths) throws IOException {
        if (paths == null) throw new IOException("Economy storage paths are missing.");
        for (int i = 0; i < paths.length; i++) {
            Path first = Objects.requireNonNull(paths[i], "storage path").toAbsolutePath().normalize();
            for (int j = i + 1; j < paths.length; j++) {
                Path second = Objects.requireNonNull(paths[j], "storage path").toAbsolutePath().normalize();
                if (Files.exists(first, java.nio.file.LinkOption.NOFOLLOW_LINKS)
                        && Files.exists(second, java.nio.file.LinkOption.NOFOLLOW_LINKS)
                        && Files.isSameFile(first, second)) {
                    throw new IOException("Economy storage paths must not alias the same file: "
                            + first.getFileName() + " and " + second.getFileName());
                }
            }
        }
    }

    private static void requireSafePath(Path path) throws IOException {
        Path normalized = Objects.requireNonNull(path, "path").toAbsolutePath().normalize();
        Path parent = normalized.getParent();
        if (parent != null) requireSafeDirectoryPath(parent);
        if (Files.isSymbolicLink(normalized)) {
            throw new IOException("Native economy storage path is a symbolic link: " + normalized.getFileName());
        }
        if (Files.exists(normalized, java.nio.file.LinkOption.NOFOLLOW_LINKS)
                && !Files.isRegularFile(normalized, java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
            throw new IOException("Native economy storage path is not a regular file: " + normalized.getFileName());
        }
    }

    private static void requireSafeDirectoryPath(Path directory) throws IOException {
        Path current = Objects.requireNonNull(directory, "directory").toAbsolutePath().normalize();
        while (current != null) {
            if (Files.isSymbolicLink(current)) {
                throw new IOException("Native economy directory path contains a symbolic link: "
                        + current.getFileName());
            }
            if (Files.exists(current, java.nio.file.LinkOption.NOFOLLOW_LINKS)
                    && !Files.isDirectory(current, java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
                throw new IOException("Native economy directory path contains a non-directory component: "
                        + current.getFileName());
            }
            current = current.getParent();
        }
    }


    private void moveReplace(Path source, Path destination) throws IOException {
        try {
            Files.move(source, destination, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException unsupported) {
            Files.deleteIfExists(source);
            throw new IOException("Atomic economy snapshot replacement is unavailable; refusing a non-atomic save.",
                    unsupported);
        }
    }
}
