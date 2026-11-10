package com.platinum.core.economy;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Append-only, checksummed write-ahead journal for native economy mutations.
 *
 * A complete newline-terminated record is durable before a transaction is
 * reported as applied. A torn final line is discarded on recovery; corruption
 * in a complete record fails closed and is never silently skipped.
 */
public final class EconomyJournal {
    private static final int MAX_FILE_BYTES = 64 * 1024 * 1024;
    private static final int MAX_LINE_BYTES = 4096;
    private static final BigDecimal MAX_BALANCE = new BigDecimal("1000000000000.00");

    private final Path file;
    private final Map<String, Entry> entries = new LinkedHashMap<>();

    public EconomyJournal(Path file) throws IOException {
        this.file = Objects.requireNonNull(file, "file").toAbsolutePath().normalize();
        Path parent = this.file.getParent();
        if (parent != null) Files.createDirectories(parent);
        loadAndRepairTail();
    }

    public synchronized List<Entry> entries() {
        return List.copyOf(entries.values());
    }

    /** Constant-time durable idempotency lookup for dependent recovery workflows. */
    public synchronized boolean containsTransaction(String transactionId) {
        return transactionId != null && entries.containsKey(transactionId);
    }

    /**
     * Appends and forces one transaction record. Returns false only when the
     * exact same transaction is already present; conflicting reuse is rejected.
     */
    public synchronized boolean append(Entry entry) throws IOException {
        validate(entry);
        Entry previous = entries.get(entry.transactionId());
        if (previous != null) {
            if (previous.equals(entry)) return false;
            throw new IllegalArgumentException("Transaction ID is already journalled with different details.");
        }

        String payload = encodePayload(entry);
        String line = payload + "|" + sha256(payload) + "\n";
        byte[] bytes = line.getBytes(StandardCharsets.UTF_8);
        if (bytes.length > MAX_LINE_BYTES) throw new IOException("Economy journal record exceeds its size limit.");
        long currentSize = Files.exists(file) ? Files.size(file) : 0L;
        if (currentSize > MAX_FILE_BYTES - bytes.length) {
            throw new IOException("Economy journal reached its 64 MiB safety limit; maintenance is required before more transactions.");
        }

        try (FileChannel channel = FileChannel.open(file, StandardOpenOption.CREATE,
                StandardOpenOption.WRITE, StandardOpenOption.APPEND)) {
            ByteBuffer buffer = ByteBuffer.wrap(bytes);
            while (buffer.hasRemaining()) channel.write(buffer);
            channel.force(true);
        }
        entries.put(entry.transactionId(), entry);
        return true;
    }

    private void loadAndRepairTail() throws IOException {
        if (!Files.exists(file)) return;
        long size = Files.size(file);
        if (size > MAX_FILE_BYTES) throw new IOException("Economy journal exceeds the 64 MiB safety limit.");
        byte[] bytes = Files.readAllBytes(file);
        int lineStart = 0;
        for (int i = 0; i < bytes.length; i++) {
            if (bytes[i] != '\n') continue;
            int length = i - lineStart;
            if (length <= 0 || length > MAX_LINE_BYTES) {
                throw new IOException("Economy journal contains an invalid complete record length.");
            }
            String line = new String(bytes, lineStart, length, StandardCharsets.UTF_8);
            parseLine(line);
            lineStart = i + 1;
        }
        if (lineStart < bytes.length) {
            // The last append was interrupted before its terminating newline.
            // It was never acknowledged as durable, so remove only this tail.
            try (FileChannel channel = FileChannel.open(file, StandardOpenOption.WRITE)) {
                channel.truncate(lineStart);
                channel.force(true);
            }
        }
    }

    private void parseLine(String line) throws IOException {
        int checksumSeparator = line.lastIndexOf('|');
        if (checksumSeparator <= 0) throw new IOException("Economy journal record has no checksum.");
        String payload = line.substring(0, checksumSeparator);
        String checksum = line.substring(checksumSeparator + 1);
        if (!sha256(payload).equals(checksum)) {
            throw new IOException("Economy journal checksum mismatch; refusing unsafe recovery.");
        }
        String[] fields = payload.split("\\|", -1);
        if (fields.length != 7 || !"1".equals(fields[0])) {
            throw new IOException("Unsupported or malformed economy journal record.");
        }
        try {
            String transactionId = new String(Base64.getUrlDecoder().decode(fields[1]), StandardCharsets.UTF_8);
            UUID accountId = UUID.fromString(fields[2]);
            BigDecimal amount = new BigDecimal(fields[3]);
            boolean deposit = switch (fields[4]) {
                case "D" -> true;
                case "W" -> false;
                default -> throw new IllegalArgumentException("Invalid transaction direction.");
            };
            BigDecimal before = new BigDecimal(fields[5]);
            BigDecimal after = new BigDecimal(fields[6]);
            Entry entry = new Entry(transactionId, accountId, amount, deposit, before, after);
            validate(entry);
            Entry previous = entries.putIfAbsent(transactionId, entry);
            if (previous != null && !previous.equals(entry)) {
                throw new IllegalArgumentException("Conflicting transaction ID in journal.");
            }
        } catch (RuntimeException invalid) {
            throw new IOException("Economy journal contains an invalid transaction record.", invalid);
        }
    }

    private static String encodePayload(Entry entry) {
        String id = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(entry.transactionId().getBytes(StandardCharsets.UTF_8));
        return "1|" + id + "|" + entry.accountId() + "|" + entry.amount().toPlainString()
                + "|" + (entry.deposit() ? "D" : "W") + "|"
                + entry.balanceBefore().toPlainString() + "|" + entry.balanceAfter().toPlainString();
    }

    private static void validate(Entry entry) {
        Objects.requireNonNull(entry, "entry");
        if (entry.transactionId() == null || entry.transactionId().isBlank()
                || entry.transactionId().length() > 128 || entry.accountId() == null) {
            throw new IllegalArgumentException("Invalid economy journal identity.");
        }
        BigDecimal amount = money(entry.amount(), true);
        BigDecimal before = money(entry.balanceBefore(), false);
        BigDecimal after = money(entry.balanceAfter(), false);
        BigDecimal expected = entry.deposit() ? before.add(amount) : before.subtract(amount);
        if (!entry.deposit() && before.compareTo(amount) < 0) {
            throw new IllegalArgumentException("Journal withdrawal would create a negative balance.");
        }
        if (before.compareTo(MAX_BALANCE) > 0 || after.compareTo(MAX_BALANCE) > 0
                || expected.compareTo(MAX_BALANCE) > 0 || expected.compareTo(after) != 0) {
            throw new IllegalArgumentException("Journal balance transition is inconsistent or out of range.");
        }
    }

    private static BigDecimal money(BigDecimal value, boolean positive) {
        Objects.requireNonNull(value, "money value");
        BigDecimal normalized = value.setScale(2, RoundingMode.UNNECESSARY);
        if (positive ? normalized.signum() <= 0 : normalized.signum() < 0) {
            throw new IllegalArgumentException("Invalid journal money value.");
        }
        return normalized;
    }

    private static String sha256(String value) throws IOException {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            return java.util.HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException impossible) {
            throw new IOException("SHA-256 is unavailable.", impossible);
        }
    }

    public record Entry(String transactionId, UUID accountId, BigDecimal amount,
                        boolean deposit, BigDecimal balanceBefore, BigDecimal balanceAfter) { }
}
