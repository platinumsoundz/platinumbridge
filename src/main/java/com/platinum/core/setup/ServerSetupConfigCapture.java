package com.platinum.core.setup;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.SeekableByteChannel;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Objects;
import java.util.Set;

/**
 * Captures one exact configuration-file byte sequence and derives its setup
 * snapshot from those same bytes. This class is read-only.
 *
 * A parser supplied by the caller must parse only the provided byte array;
 * it must not reopen the live file. The returned capture binds the parsed
 * snapshot fingerprint to the exact source-byte digest.
 */
public final class ServerSetupConfigCapture {
    public static final long MAX_CONFIG_BYTES = 8L * 1024L * 1024L;

    private ServerSetupConfigCapture() {
    }

    @FunctionalInterface
    public interface SnapshotParser<T> {
        T parse(byte[] exactSourceBytes) throws Exception;
    }

    @FunctionalInterface
    public interface SnapshotFingerprint<T> {
        String fingerprint(T snapshot);
    }

    public static <T> Capture<T> capture(
            Path configFile,
            SnapshotParser<T> parser,
            SnapshotFingerprint<T> fingerprint) throws IOException {
        Objects.requireNonNull(configFile, "configFile");
        Objects.requireNonNull(parser, "parser");
        Objects.requireNonNull(fingerprint, "fingerprint");

        Path source = configFile.toAbsolutePath().normalize();
        rejectSymlinkComponents(source);

        BasicFileAttributes before = readRegularFileAttributes(source);
        Object beforeKey = before.fileKey();
        if (beforeKey == null) {
            throw new IOException("Filesystem does not expose a stable file identity; refusing setup capture");
        }
        if (before.size() <= 0 || before.size() > MAX_CONFIG_BYTES) {
            throw new IOException("Configuration file size is outside the permitted range");
        }

        byte[] bytes = readBoundedNoFollow(source);
        BasicFileAttributes after = readRegularFileAttributes(source);
        if (after.fileKey() == null
                || !beforeKey.equals(after.fileKey())
                || before.size() != after.size()
                || !before.lastModifiedTime().equals(after.lastModifiedTime())
                || bytes.length != before.size()
                || bytes.length != after.size()) {
            throw new IOException("Configuration file changed identity or metadata during capture");
        }

        String sourceDigest = sha256(bytes);
        T snapshot;
        try {
            snapshot = Objects.requireNonNull(parser.parse(bytes.clone()), "parsed snapshot");
        } catch (Exception invalid) {
            throw new IOException("Could not parse a setup snapshot from the captured configuration bytes", invalid);
        }
        String snapshotDigest = Objects.requireNonNull(
                fingerprint.fingerprint(snapshot), "snapshot fingerprint");
        if (!snapshotDigest.matches("[a-f0-9]{64}")) {
            throw new IOException("Snapshot parser returned an invalid SHA-256 fingerprint");
        }

        return new Capture<>(source, beforeKey.toString(), before.size(),
                before.lastModifiedTime().toMillis(), sourceDigest, snapshotDigest,
                bytes, snapshot);
    }

    private static byte[] readBoundedNoFollow(Path source) throws IOException {
        Set<OpenOption> options = Set.of(StandardOpenOption.READ, LinkOption.NOFOLLOW_LINKS);
        try (SeekableByteChannel channel = Files.newByteChannel(source, options)) {
            ByteBuffer buffer = ByteBuffer.allocate((int) MAX_CONFIG_BYTES + 1);
            while (buffer.hasRemaining()) {
                int count = channel.read(buffer);
                if (count < 0) break;
                if (count == 0) continue;
            }
            if (buffer.position() == 0 || buffer.position() > MAX_CONFIG_BYTES) {
                throw new IOException("Configuration file is empty or exceeds the capture size limit");
            }
            if (channel.read(ByteBuffer.allocate(1)) > 0) {
                throw new IOException("Configuration file exceeded the capture size limit while being read");
            }
            byte[] bytes = new byte[buffer.position()];
            buffer.flip();
            buffer.get(bytes);
            return bytes;
        }
    }

    private static BasicFileAttributes readRegularFileAttributes(Path source) throws IOException {
        if (Files.isSymbolicLink(source)) {
            throw new IOException("Configuration file must not be a symbolic link");
        }
        BasicFileAttributes attributes = Files.readAttributes(
                source, BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS);
        if (!attributes.isRegularFile()) {
            throw new IOException("Configuration source must be a regular file");
        }
        return attributes;
    }

    private static void rejectSymlinkComponents(Path path) throws IOException {
        Path current = path.getRoot();
        if (current == null) throw new IOException("Configuration path must be absolute");
        for (Path part : path) {
            current = current.resolve(part);
            if (Files.exists(current, LinkOption.NOFOLLOW_LINKS) && Files.isSymbolicLink(current)) {
                throw new IOException("Symbolic links are not allowed in configuration paths");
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

    public record Capture<T>(
            Path sourcePath,
            String fileIdentity,
            long sourceSize,
            long sourceModifiedAtEpochMillis,
            String sourceSha256,
            String snapshotSha256,
            byte[] sourceBytes,
            T snapshot) {
        public Capture {
            sourcePath = Objects.requireNonNull(sourcePath, "sourcePath");
            fileIdentity = Objects.requireNonNull(fileIdentity, "fileIdentity");
            sourceSha256 = requireDigest(sourceSha256, "sourceSha256");
            snapshotSha256 = requireDigest(snapshotSha256, "snapshotSha256");
            sourceBytes = Objects.requireNonNull(sourceBytes, "sourceBytes").clone();
            snapshot = Objects.requireNonNull(snapshot, "snapshot");
            if (sourceSize <= 0 || sourceSize != sourceBytes.length
                    || sourceSize > MAX_CONFIG_BYTES || sourceModifiedAtEpochMillis < 0) {
                throw new IllegalArgumentException("Captured source metadata is inconsistent");
            }
            if (!sha256Unchecked(sourceBytes).equals(sourceSha256)) {
                throw new IllegalArgumentException("Captured source bytes do not match their SHA-256 digest");
            }
        }

        @Override
        public byte[] sourceBytes() {
            return sourceBytes.clone();
        }

        private static String requireDigest(String value, String name) {
            Objects.requireNonNull(value, name);
            if (!value.matches("[a-f0-9]{64}")) {
                throw new IllegalArgumentException(name + " must be a lowercase SHA-256 digest");
            }
            return value;
        }

        private static String sha256Unchecked(byte[] bytes) {
            try {
                return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
            } catch (NoSuchAlgorithmException impossible) {
                throw new IllegalStateException("SHA-256 is unavailable", impossible);
            }
        }
    }
}
