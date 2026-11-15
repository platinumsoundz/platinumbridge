package com.platinum.core.death;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Objects;

/** No-follow path validation for tombstone records and their storage directory. */
final class TombstoneStoragePaths {
    private TombstoneStoragePaths() { }

    static void requireSafeDirectory(Path directory) throws IOException {
        Path current = Objects.requireNonNull(directory, "directory").toAbsolutePath().normalize();
        while (current != null) {
            if (Files.isSymbolicLink(current)) {
                throw new IOException("Tombstone directory path contains a symbolic link: "
                        + current.getFileName());
            }
            if (Files.exists(current, LinkOption.NOFOLLOW_LINKS)
                    && !Files.isDirectory(current, LinkOption.NOFOLLOW_LINKS)) {
                throw new IOException("Tombstone directory path contains a non-directory component: "
                        + current.getFileName());
            }
            current = current.getParent();
        }
    }

    /**
     * Reads a bounded regular file without following a symbolic link at the
     * final path component. The channel remains bound to the opened file even
     * if the directory entry is replaced after the open succeeds.
     */
    static byte[] readRegularFileNoFollow(Path file, long maxBytes) throws IOException {
        if (maxBytes < 0L || maxBytes > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("maxBytes must fit a non-negative byte array.");
        }
        requireSafeFile(file);
        if (!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) {
            throw new IOException("Tombstone candidate is not a regular file.");
        }
        try (FileChannel channel = FileChannel.open(file, StandardOpenOption.READ,
                LinkOption.NOFOLLOW_LINKS)) {
            long initialSize = channel.size();
            if (initialSize > maxBytes) {
                throw new IOException("Tombstone candidate exceeds the per-record size limit.");
            }
            ByteArrayOutputStream output = new ByteArrayOutputStream((int) initialSize);
            ByteBuffer buffer = ByteBuffer.allocate(8 * 1024);
            long total = 0L;
            while (true) {
                int read = channel.read(buffer);
                if (read < 0) break;
                if (read == 0) continue;
                total += read;
                if (total > maxBytes) {
                    throw new IOException("Tombstone candidate exceeds the per-record size limit.");
                }
                buffer.flip();
                byte[] chunk = new byte[buffer.remaining()];
                buffer.get(chunk);
                output.write(chunk);
                buffer.clear();
            }
            if (total != initialSize || channel.size() != initialSize) {
                throw new IOException("Tombstone candidate changed while it was being read.");
            }
            return output.toByteArray();
        }
    }


    /** Returns the size of a regular file opened without following its final path component. */
    static long sizeRegularFileNoFollow(Path file) throws IOException {
        requireSafeFile(file);
        if (!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) {
            throw new IOException("Tombstone candidate is not a regular file.");
        }
        try (FileChannel channel = FileChannel.open(file, StandardOpenOption.READ,
                LinkOption.NOFOLLOW_LINKS)) {
            return channel.size();
        }
    }

    /**
     * Replaces a temporary snapshot with a newly created, forced file.
     * An existing regular destination is unlinked before CREATE_NEW so a
     * stale hard-link alias cannot cause writes to mutate another filename.
     */
    static void writeForcedFileNoFollow(Path destination, byte[] content) throws IOException {
        Objects.requireNonNull(content, "content");
        requireSafeFile(destination);
        if (Files.exists(destination, LinkOption.NOFOLLOW_LINKS)) {
            Files.delete(destination);
        }
        requireSafeFile(destination);
        try (FileChannel output = FileChannel.open(destination, StandardOpenOption.CREATE_NEW,
                StandardOpenOption.WRITE, LinkOption.NOFOLLOW_LINKS)) {
            ByteBuffer buffer = ByteBuffer.wrap(content);
            while (buffer.hasRemaining()) output.write(buffer);
            output.force(true);
        }
    }

    /**
     * Copies a bounded regular file without following either final path component.
     * The destination is forced before this method returns.
     */
    static void copyRegularFileNoFollow(Path source, Path destination, long maxBytes) throws IOException {
        if (maxBytes < 0L) throw new IllegalArgumentException("maxBytes must be non-negative.");
        requireSafeFile(source);
        requireSafeFile(destination);
        Path normalizedSource = source.toAbsolutePath().normalize();
        Path normalizedDestination = destination.toAbsolutePath().normalize();
        if (normalizedSource.equals(normalizedDestination)
                || (Files.exists(destination, LinkOption.NOFOLLOW_LINKS)
                && Files.isSameFile(source, destination))) {
            throw new IOException("Tombstone copy source and destination must be different files.");
        }
        if (!Files.isRegularFile(source, LinkOption.NOFOLLOW_LINKS)) {
            throw new IOException("Tombstone copy source is not a regular file.");
        }
        long sourceSize = Files.size(source);
        if (sourceSize > maxBytes) {
            throw new IOException("Tombstone copy source exceeds the storage size limit.");
        }
        // Unlink an existing destination rather than truncating it in place:
        // the destination may be a hard link to an unrelated durable file.
        if (Files.exists(destination, LinkOption.NOFOLLOW_LINKS)) {
            Files.delete(destination);
        }
        requireSafeFile(destination);
        try (FileChannel input = FileChannel.open(source, StandardOpenOption.READ,
                     LinkOption.NOFOLLOW_LINKS);
             FileChannel output = FileChannel.open(destination, StandardOpenOption.CREATE_NEW,
                     StandardOpenOption.WRITE, LinkOption.NOFOLLOW_LINKS)) {
            long initialSize = input.size();
            if (initialSize != sourceSize) {
                throw new IOException("Tombstone copy source changed before copying began.");
            }
            ByteBuffer buffer = ByteBuffer.allocate(8 * 1024);
            long total = 0L;
            while (true) {
                int read = input.read(buffer);
                if (read < 0) break;
                if (read == 0) continue;
                total += read;
                if (total > maxBytes) {
                    throw new IOException("Tombstone copy source exceeds the storage size limit.");
                }
                buffer.flip();
                while (buffer.hasRemaining()) output.write(buffer);
                buffer.clear();
            }
            if (total != initialSize || input.size() != initialSize) {
                throw new IOException("Tombstone copy source changed while it was being read.");
            }
            output.force(true);
        }
    }

    static void requireSafeFile(Path file) throws IOException {
        Path normalized = Objects.requireNonNull(file, "file").toAbsolutePath().normalize();
        Path parent = normalized.getParent();
        if (parent != null) requireSafeDirectory(parent);
        if (Files.isSymbolicLink(normalized)) {
            throw new IOException("Tombstone file path is a symbolic link: " + normalized.getFileName());
        }
        if (Files.exists(normalized, LinkOption.NOFOLLOW_LINKS)
                && !Files.isRegularFile(normalized, LinkOption.NOFOLLOW_LINKS)) {
            throw new IOException("Tombstone file path is not a regular file: " + normalized.getFileName());
        }
    }
}
