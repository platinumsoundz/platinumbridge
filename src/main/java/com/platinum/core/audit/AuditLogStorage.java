package com.platinum.core.audit;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Bounded, append-only audit file storage.
 *
 * <p>Each append is forced before the caller removes its record from the
 * in-memory queue. A failed append is rolled back to the original file length
 * where possible. Startup recovery removes only an incomplete final line;
 * earlier records are never rewritten or silently discarded.</p>
 */
final class AuditLogStorage {
    static final long MAX_FILE_BYTES = 64L * 1024L * 1024L;
    static final int MAX_RECORD_BYTES = 64 * 1024;
    private static final int MAX_DAILY_SEGMENTS = 32;
    private static final int RECOVERY_SCAN_BYTES = MAX_RECORD_BYTES;
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("uuuu-MM-dd")
            .withZone(ZoneOffset.UTC);
    private static final Pattern FILE_NAME = Pattern.compile(
            "audit-(\\d{4}-\\d{2}-\\d{2})(?:-(\\d{4}))?\\.jsonl");

    private final Path directory;

    AuditLogStorage(Path directory) {
        this.directory = Objects.requireNonNull(directory, "directory").toAbsolutePath().normalize();
    }

    synchronized void recover() throws IOException {
        requireSafeDirectory();
        Files.createDirectories(directory);
        requireSafeDirectory();
        try (var files = Files.list(directory)) {
            for (Path file : files.toList()) {
                Matcher matcher = FILE_NAME.matcher(file.getFileName().toString());
                if (!matcher.matches()) continue;
                requireSafeRegularFile(file);
                if (Files.size(file) > MAX_FILE_BYTES) {
                    throw new IOException("Audit segment exceeds the 64 MiB safety limit: " + file.getFileName());
                }
                repairIncompleteTail(file);
            }
        }
    }

    synchronized void append(Instant timestamp, String jsonLine) throws IOException {
        Objects.requireNonNull(timestamp, "timestamp");
        Objects.requireNonNull(jsonLine, "jsonLine");
        byte[] payload = (jsonLine + System.lineSeparator()).getBytes(StandardCharsets.UTF_8);
        if (payload.length > MAX_RECORD_BYTES) {
            throw new IOException("Audit record exceeds the 64 KiB safety limit.");
        }
        requireSafeDirectory();
        String date = DAY.format(timestamp);
        List<Path> segments = segmentsFor(date);
        Path target;
        if (segments.isEmpty()) {
            target = segmentPath(date, 0);
        } else {
            target = segments.get(segments.size() - 1);
            requireSafeRegularFile(target);
            // A previous failed append may have left a partial tail if rollback
            // itself could not complete. Repair only that final incomplete line.
            repairIncompleteTail(target);
            if (Files.size(target) > MAX_FILE_BYTES - payload.length) {
                int next = segmentNumber(segments.get(segments.size() - 1)) + 1;
                if (next >= MAX_DAILY_SEGMENTS) {
                    throw new IOException("Daily audit segment limit reached for " + date + ".");
                }
                target = segmentPath(date, next);
            }
        }
        appendDurably(target, payload);
    }

    private List<Path> segmentsFor(String date) throws IOException {
        List<Path> segments = new ArrayList<>();
        try (var files = Files.list(directory)) {
            for (Path file : files.toList()) {
                Matcher matcher = FILE_NAME.matcher(file.getFileName().toString());
                if (matcher.matches() && date.equals(matcher.group(1))) segments.add(file);
            }
        }
        segments.sort(Comparator.comparingInt(this::segmentNumber));
        if (segments.size() > MAX_DAILY_SEGMENTS
                || segments.stream().anyMatch(path -> segmentNumber(path) >= MAX_DAILY_SEGMENTS)) {
            throw new IOException("Daily audit segment count exceeds the safety limit for " + date + ".");
        }
        return segments;
    }

    private int segmentNumber(Path file) {
        Matcher matcher = FILE_NAME.matcher(file.getFileName().toString());
        if (!matcher.matches()) return Integer.MAX_VALUE;
        String suffix = matcher.group(2);
        return suffix == null ? 0 : Integer.parseInt(suffix);
    }

    private Path segmentPath(String date, int segment) {
        String name = segment == 0 ? "audit-" + date + ".jsonl"
                : "audit-" + date + "-" + String.format(java.util.Locale.ROOT, "%04d", segment) + ".jsonl";
        return directory.resolve(name);
    }

    private void appendDurably(Path file, byte[] payload) throws IOException {
        if (Files.exists(file, LinkOption.NOFOLLOW_LINKS)) requireSafeRegularFile(file);
        long originalSize = Files.exists(file, LinkOption.NOFOLLOW_LINKS) ? Files.size(file) : 0L;
        if (originalSize > MAX_FILE_BYTES - payload.length) {
            throw new IOException("Audit segment has no remaining capacity: " + file.getFileName());
        }
        try (FileChannel channel = FileChannel.open(file, StandardOpenOption.CREATE,
                StandardOpenOption.WRITE, StandardOpenOption.APPEND, LinkOption.NOFOLLOW_LINKS)) {
            ByteBuffer buffer = ByteBuffer.wrap(payload);
            while (buffer.hasRemaining()) {
                if (channel.write(buffer) <= 0) throw new IOException("Audit append made no forward progress.");
            }
            channel.force(true);
        } catch (IOException failure) {
            try (FileChannel rollback = FileChannel.open(file, StandardOpenOption.WRITE, LinkOption.NOFOLLOW_LINKS)) {
                rollback.truncate(originalSize);
                rollback.force(true);
            } catch (IOException rollbackFailure) {
                failure.addSuppressed(rollbackFailure);
            }
            throw failure;
        }
    }

    private void repairIncompleteTail(Path file) throws IOException {
        try (FileChannel channel = FileChannel.open(file, StandardOpenOption.READ, StandardOpenOption.WRITE, LinkOption.NOFOLLOW_LINKS)) {
            long size = channel.size();
            if (size == 0L) return;
            ByteBuffer last = ByteBuffer.allocate(1);
            channel.position(size - 1L);
            if (channel.read(last) != 1) throw new IOException("Could not inspect audit segment tail.");
            last.flip();
            if (last.get() == (byte) '\n') return;

            long cursor = size;
            long scanned = 0L;
            ByteBuffer chunk = ByteBuffer.allocate(4096);
            while (cursor > 0L && scanned < RECOVERY_SCAN_BYTES) {
                int length = (int) Math.min(chunk.capacity(), cursor);
                chunk.clear();
                chunk.limit(length);
                channel.position(cursor - length);
                while (chunk.hasRemaining()) {
                    if (channel.read(chunk) < 0) throw new IOException("Unexpected end while recovering audit segment.");
                }
                for (int index = length - 1; index >= 0; index--) {
                    if (chunk.get(index) == (byte) '\n') {
                        channel.truncate(cursor - length + index + 1L);
                        channel.force(true);
                        return;
                    }
                }
                cursor -= length;
                scanned += length;
            }
            if (cursor == 0L) {
                channel.truncate(0L);
                channel.force(true);
                return;
            }
            throw new IOException("Incomplete audit tail exceeds the recovery scan limit: " + file.getFileName());
        }
    }

    private void requireSafeDirectory() throws IOException {
        Path current = directory;
        while (current != null) {
            if (Files.isSymbolicLink(current)) {
                throw new IOException("Audit storage path contains a symbolic link: " + current);
            }
            if (Files.exists(current, LinkOption.NOFOLLOW_LINKS)
                    && !Files.isDirectory(current, LinkOption.NOFOLLOW_LINKS)) {
                throw new IOException("Audit storage path is not a directory: " + current);
            }
            current = current.getParent();
        }
    }

    private static void requireSafeRegularFile(Path file) throws IOException {
        if (Files.isSymbolicLink(file) || !Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) {
            throw new IOException("Audit segment is not a safe regular file: " + file.getFileName());
        }
    }
}
