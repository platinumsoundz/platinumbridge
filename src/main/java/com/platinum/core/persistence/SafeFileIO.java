package com.platinum.core.persistence;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

/** Bounded, no-follow file operations for durable first-party stores. */
public final class SafeFileIO {
    private SafeFileIO() { }

    public static byte[] readRegularFileNoFollow(Path path, long maximumBytes) throws IOException {
        if (maximumBytes < 0L || maximumBytes > Integer.MAX_VALUE || !isSafeRegularFile(path)) {
            throw new IOException("Storage source is not a safe bounded regular file.");
        }
        try (FileChannel channel = FileChannel.open(path, StandardOpenOption.READ, LinkOption.NOFOLLOW_LINKS)) {
            long initialSize = channel.size();
            if (initialSize > maximumBytes) throw new IOException("Storage source exceeds its size limit.");
            ByteArrayOutputStream output = new ByteArrayOutputStream((int) initialSize);
            ByteBuffer buffer = ByteBuffer.allocate(8192);
            long total = 0L;
            while (true) {
                int read = channel.read(buffer);
                if (read < 0) break;
                if (read == 0) continue;
                total += read;
                if (total > maximumBytes) throw new IOException("Storage source exceeds its size limit.");
                buffer.flip();
                byte[] chunk = new byte[buffer.remaining()];
                buffer.get(chunk);
                output.write(chunk);
                buffer.clear();
            }
            if (total != initialSize || channel.size() != initialSize) {
                throw new IOException("Storage source changed while it was being read.");
            }
            return output.toByteArray();
        }
    }

    public static String decodeUtf8Strict(byte[] bytes) throws IOException {
        if (bytes == null) throw new IOException("Storage text payload is missing.");
        try {
            return StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(bytes)).toString();
        } catch (CharacterCodingException malformed) {
            throw new IOException("Storage text contains malformed UTF-8.", malformed);
        }
    }

    public static void writeRegularFileNoFollow(Path destination, byte[] bytes, long maximumBytes)
            throws IOException {
        if (bytes == null || maximumBytes < 0L || bytes.length > maximumBytes
                || !isSafeWritableFile(destination)) {
            throw new IOException("Storage write path or payload is unsafe.");
        }
        try (FileChannel channel = FileChannel.open(destination, StandardOpenOption.CREATE,
                StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE, LinkOption.NOFOLLOW_LINKS)) {
            ByteBuffer buffer = ByteBuffer.wrap(bytes);
            while (buffer.hasRemaining()) channel.write(buffer);
            channel.force(true);
        }
    }

    public static void copyRegularFileNoFollow(Path source, Path destination, long maximumBytes)
            throws IOException {
        if (maximumBytes < 0L || !isSafeRegularFile(source) || !isSafeWritableFile(destination)
                || source.toAbsolutePath().normalize().equals(destination.toAbsolutePath().normalize())
                || (Files.exists(destination, LinkOption.NOFOLLOW_LINKS) && Files.isSameFile(source, destination))) {
            throw new IOException("Storage copy paths are unsafe or refer to the same file.");
        }
        try (FileChannel input = FileChannel.open(source, StandardOpenOption.READ, LinkOption.NOFOLLOW_LINKS);
             FileChannel output = FileChannel.open(destination, StandardOpenOption.CREATE,
                     StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE, LinkOption.NOFOLLOW_LINKS)) {
            long initialSize = input.size();
            if (initialSize > maximumBytes) throw new IOException("Storage source exceeds its size limit.");
            ByteBuffer buffer = ByteBuffer.allocate(8192);
            long total = 0L;
            while (true) {
                int read = input.read(buffer);
                if (read < 0) break;
                if (read == 0) continue;
                total += read;
                if (total > maximumBytes) throw new IOException("Storage source exceeds its size limit.");
                buffer.flip();
                while (buffer.hasRemaining()) output.write(buffer);
                buffer.clear();
            }
            if (total != initialSize || input.size() != initialSize) {
                throw new IOException("Storage source changed while it was being copied.");
            }
            output.force(true);
        }
    }

    private static boolean isSafeRegularFile(Path path) {
        return isSafePath(path) && Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS);
    }

    private static boolean isSafeWritableFile(Path path) {
        if (!isSafePath(path)) return false;
        return !Files.exists(path, LinkOption.NOFOLLOW_LINKS)
                || Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS);
    }

    private static boolean isSafePath(Path path) {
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
}
