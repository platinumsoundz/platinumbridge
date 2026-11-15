package com.platinum.core.setup;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Creates bounded, integrity-checked copies of the plugin configuration file.
 *
 * This is a backup/inspection primitive only. It deliberately has no restore,
 * configuration-write or apply method. A later workflow must gate restoration
 * against fresh owner approval and preserve the current file first.
 */
public final class ServerSetupConfigBackupStore {
    private static final int MAGIC = 0x50424342; // PBCB
    private static final int VERSION = 1;
    public static final long MAX_CONFIG_BYTES = 8L * 1024L * 1024L;
    public static final int MAX_BACKUPS = 10;
    private static final String PREFIX = "setup-config-";
    private static final String SUFFIX = ".backup";

    private final Path directory;

    public ServerSetupConfigBackupStore(Path directory) {
        this.directory = Objects.requireNonNull(directory, "directory")
                .toAbsolutePath().normalize();
        if (this.directory.getParent() == null) {
            throw new IllegalArgumentException("Backup directory must not be a filesystem root");
        }
    }

    /** Captures the exact bytes of a regular, non-symlink configuration file. */
    public synchronized Path createBackup(Path configFile) throws IOException {
        Path source = Objects.requireNonNull(configFile, "configFile")
                .toAbsolutePath().normalize();
        rejectSymlinkComponents(source);
        if (Files.isSymbolicLink(source)
                || !Files.isRegularFile(source, LinkOption.NOFOLLOW_LINKS)) {
            throw new IOException("Configuration source must be a regular, non-symbolic-link file");
        }
        var before = Files.readAttributes(source,
                java.nio.file.attribute.BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS);
        long size = before.size();
        if (!before.isRegularFile() || size <= 0 || size > MAX_CONFIG_BYTES) {
            throw new IOException("Configuration source size or file type is invalid");
        }
        byte[] bytes;
        try (var input = Files.newInputStream(source, LinkOption.NOFOLLOW_LINKS)) {
            bytes = input.readNBytes((int) MAX_CONFIG_BYTES + 1);
        }
        var after = Files.readAttributes(source,
                java.nio.file.attribute.BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS);
        if (bytes.length != size || bytes.length > MAX_CONFIG_BYTES
                || !after.isRegularFile() || after.size() != before.size()
                || after.lastModifiedTime().toMillis() != before.lastModifiedTime().toMillis()
                || (before.fileKey() != null && !before.fileKey().equals(after.fileKey()))) {
            throw new IOException("Configuration source changed or exceeded its size limit while being read");
        }
        return createBackupFromBytes(source, bytes);
    }

    /**
     * Creates a backup from the exact bytes already captured and parsed by
     * ServerSetupConfigCapture. It never rereads the live configuration.
     */
    public synchronized Path createBackup(ServerSetupConfigCapture.Capture<?> capture)
            throws IOException {
        Objects.requireNonNull(capture, "capture");
        Path source = capture.sourcePath().toAbsolutePath().normalize();
        rejectSymlinkComponents(source);
        if (Files.isSymbolicLink(source)
                || !Files.isRegularFile(source, LinkOption.NOFOLLOW_LINKS)) {
            throw new IOException("Captured configuration source is no longer a regular, non-symbolic-link file");
        }
        var attributes = Files.readAttributes(
                source, java.nio.file.attribute.BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS);
        if (attributes.fileKey() == null
                || !capture.fileIdentity().equals(attributes.fileKey().toString())
                || attributes.size() != capture.sourceSize()
                || attributes.lastModifiedTime().toMillis() != capture.sourceModifiedAtEpochMillis()) {
            throw new IOException("Live configuration identity or metadata changed after exact capture");
        }
        byte[] bytes = capture.sourceBytes();
        if (bytes.length != capture.sourceSize()
                || !sha256(bytes).equals(capture.sourceSha256())) {
            throw new IOException("Captured configuration bytes failed their integrity check");
        }
        return createBackupFromBytes(source, bytes);
    }

    private Path createBackupFromBytes(Path source, byte[] bytes) throws IOException {
        if (bytes.length <= 0 || bytes.length > MAX_CONFIG_BYTES) {
            throw new IOException("Configuration backup payload size is invalid");
        }
        createSafeDirectory();
        String name = PREFIX + System.currentTimeMillis() + "-" + UUID.randomUUID() + SUFFIX;
        Path destination = directory.resolve(name);
        Path temporary = Files.createTempFile(directory, "setup-config-", ".tmp");
        boolean moved = false;
        try {
            try (var raw = Files.newOutputStream(temporary);
                 DataOutputStream output = new DataOutputStream(new BufferedOutputStream(raw))) {
                output.writeInt(MAGIC);
                output.writeInt(VERSION);
                output.writeLong(System.currentTimeMillis());
                output.writeUTF(source.getFileName().toString());
                output.writeInt(bytes.length);
                output.writeUTF(sha256(bytes));
                output.write(bytes);
                output.flush();
            }
            try (var channel = java.nio.channels.FileChannel.open(
                    temporary, java.nio.file.StandardOpenOption.WRITE)) {
                channel.force(true);
            }
            try {
                Files.move(temporary, destination, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException unsupported) {
                throw new IOException("Atomic backup creation is not supported", unsupported);
            }
            moved = true;
        } finally {
            if (!moved) Files.deleteIfExists(temporary);
        }
        enforceRetention();
        return destination;
    }

    /** Reads and verifies a backup without changing the live configuration. */
    public synchronized Backup readVerified(Path backupFile) throws IOException {
        createSafeDirectory();
        Path backup = Objects.requireNonNull(backupFile, "backupFile")
                .toAbsolutePath().normalize();
        rejectSymlinkComponents(backup);
        if (!backup.getParent().equals(directory) || Files.isSymbolicLink(backup)
                || !Files.isRegularFile(backup, LinkOption.NOFOLLOW_LINKS)) {
            throw new IOException("Backup must be a regular file directly inside the configured backup directory");
        }
        if (Files.size(backup) > MAX_CONFIG_BYTES + 16_384L) {
            throw new IOException("Backup file exceeds its size limit");
        }
        try (DataInputStream input = new DataInputStream(
                new BufferedInputStream(Files.newInputStream(backup, LinkOption.NOFOLLOW_LINKS)))) {
            if (input.readInt() != MAGIC || input.readInt() != VERSION) {
                throw new IOException("Backup header or version is invalid");
            }
            long createdAt = input.readLong();
            String sourceName = input.readUTF();
            int length = input.readInt();
            String expectedDigest = input.readUTF();
            if (createdAt <= 0 || sourceName.isBlank() || length <= 0
                    || length > MAX_CONFIG_BYTES || !expectedDigest.matches("[a-f0-9]{64}")) {
                throw new IOException("Backup metadata is invalid");
            }
            byte[] bytes = input.readNBytes(length);
            if (bytes.length != length || input.read() != -1) {
                throw new IOException("Backup payload is truncated or contains trailing data");
            }
            String actualDigest = sha256(bytes);
            if (!MessageDigest.isEqual(
                    expectedDigest.getBytes(java.nio.charset.StandardCharsets.US_ASCII),
                    actualDigest.getBytes(java.nio.charset.StandardCharsets.US_ASCII))) {
                throw new IOException("Backup integrity check failed");
            }
            return new Backup(backup, createdAt, sourceName, actualDigest, bytes);
        } catch (java.io.EOFException malformed) {
            throw new IOException("Backup file is truncated", malformed);
        }
    }

    public synchronized List<Path> listBackups() throws IOException {
        createSafeDirectory();
        List<Path> backups = new ArrayList<>();
        try (var paths = Files.list(directory)) {
            paths.filter(path -> path.getFileName().toString().startsWith(PREFIX)
                            && path.getFileName().toString().endsWith(SUFFIX))
                    .forEach(backups::add);
        }
        backups.sort(Comparator.comparing(path -> path.getFileName().toString()));
        return List.copyOf(backups);
    }

    private void createSafeDirectory() throws IOException {
        rejectSymlinkComponents(directory);
        Files.createDirectories(directory);
        if (Files.isSymbolicLink(directory)
                || !Files.isDirectory(directory, LinkOption.NOFOLLOW_LINKS)) {
            throw new IOException("Backup location must be a real directory");
        }
    }

    private void enforceRetention() throws IOException {
        List<Path> backups = new ArrayList<>(listBackups());
        backups.sort(Comparator.comparing(path -> path.getFileName().toString()));
        while (backups.size() > MAX_BACKUPS) {
            Path oldest = backups.remove(0);
            if (Files.isSymbolicLink(oldest)
                    || !Files.isRegularFile(oldest, LinkOption.NOFOLLOW_LINKS)) {
                throw new IOException("Refusing to prune an unsafe backup path");
            }
            Files.delete(oldest);
        }
    }

    private static void rejectSymlinkComponents(Path path) throws IOException {
        Path current = path.getRoot();
        for (Path part : path) {
            current = current.resolve(part);
            if (Files.exists(current, LinkOption.NOFOLLOW_LINKS) && Files.isSymbolicLink(current)) {
                throw new IOException("Symbolic links are not allowed in backup paths");
            }
        }
    }

    private static String sha256(byte[] bytes) throws IOException {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException impossible) {
            throw new IOException("SHA-256 is unavailable", impossible);
        }
    }

    public record Backup(Path path, long createdAtEpochMillis, String sourceFileName,
                         String sha256, byte[] content) {
        public Backup {
            path = Objects.requireNonNull(path, "path");
            sourceFileName = Objects.requireNonNull(sourceFileName, "sourceFileName");
            sha256 = Objects.requireNonNull(sha256, "sha256");
            content = Objects.requireNonNull(content, "content").clone();
        }

        @Override
        public byte[] content() {
            return content.clone();
        }
    }

}
