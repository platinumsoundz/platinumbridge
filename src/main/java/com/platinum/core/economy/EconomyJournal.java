package com.platinum.core.economy;

import com.platinum.core.transaction.TransactionId;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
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

/**
 * Append-only, checksummed write-ahead journal for native economy mutations.
 * Version 1 records are single-account deposits/withdrawals. Version 2 records
 * move value across two or three accounts atomically, including optional fees.
 *
 * A complete newline-terminated record is forced before a transaction is
 * reported as applied. A torn final line is discarded; complete corruption
 * fails closed and is never silently skipped.
 */
public final class EconomyJournal {
    private static final int MAX_FILE_BYTES = 64 * 1024 * 1024;
    private static final int MAX_LINE_BYTES = 8192;
    private static final BigDecimal MAX_BALANCE = new BigDecimal("1000000000000.00");

    private final Path file;
    private final Map<String, Entry> entries = new LinkedHashMap<>();
    private final Map<UUID, BigDecimal> latestBalances = new LinkedHashMap<>();

    public EconomyJournal(Path file) throws IOException {
        this.file = Objects.requireNonNull(file, "file").toAbsolutePath().normalize();
        Path parent = this.file.getParent();
        if (!isSafePath(this.file)) throw new IOException("Economy journal path or parent directory is unsafe.");
        if (parent != null) Files.createDirectories(parent);
        if (!isSafePath(this.file)) {
            throw new IOException("Economy journal path became unsafe during directory creation.");
        }
        loadAndRepairTail();
    }

    public synchronized List<Entry> entries() { return List.copyOf(entries.values()); }

    public synchronized boolean containsTransaction(TransactionId transactionId) {
        return containsTransaction(Objects.requireNonNull(transactionId, "transactionId").toString());
    }

    public synchronized boolean append(TransactionId transactionId, Entry entry) throws IOException {
        Objects.requireNonNull(transactionId, "transactionId");
        Objects.requireNonNull(entry, "entry");
        if (!transactionId.toString().equals(entry.transactionId())) {
            throw new IllegalArgumentException("Typed transaction ID does not match the journal entry.");
        }
        return append(entry);
    }

    public synchronized boolean containsTransaction(String transactionId) {
        return transactionId != null && entries.containsKey(transactionId);
    }

    public synchronized boolean append(Entry entry) throws IOException {
        validate(entry);
        Entry previous = entries.get(entry.transactionId());
        if (previous != null) {
            if (previous.equals(entry)) return false;
            throw new IllegalArgumentException("Transaction ID is already journalled with different details.");
        }
        validateNextTransition(entry);
        String payload = encodePayload(entry);
        String line = payload + "|" + sha256(payload) + "\n";
        byte[] bytes = line.getBytes(StandardCharsets.UTF_8);
        if (bytes.length > MAX_LINE_BYTES) throw new IOException("Economy journal record exceeds its size limit.");
        if (!isSafePath(file)) throw new IOException("Economy journal path or parent directory is unsafe.");
        boolean journalPresent = Files.exists(file, java.nio.file.LinkOption.NOFOLLOW_LINKS);
        if (journalPresent && !isSafeRegularFile(file)) {
            throw new IOException("Economy journal path is not a safe regular file.");
        }
        long currentSize = journalPresent ? Files.size(file) : 0L;
        if (currentSize > MAX_FILE_BYTES - bytes.length) {
            throw new IOException("Economy journal reached its 64 MiB safety limit; maintenance is required before more transactions.");
        }
        try (FileChannel channel = FileChannel.open(file, StandardOpenOption.CREATE,
                StandardOpenOption.WRITE, StandardOpenOption.APPEND,
                java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
            ByteBuffer buffer = ByteBuffer.wrap(bytes);
            while (buffer.hasRemaining()) channel.write(buffer);
            channel.force(true);
        }
        entries.put(entry.transactionId(), entry);
        recordFinalBalances(entry);
        return true;
    }



    /**
     * Rewrites the journal to one canonical line per unique transaction.
     * No unique transaction is discarded; a validated temporary file is
     * atomically promoted only if the source has not changed during compaction.
     */
    public synchronized CompactionResult compact() throws IOException {
        if (!Files.exists(file, java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
            if (!entries.isEmpty()) {
                throw new IOException("Economy journal disappeared after transactions were loaded; refusing compaction.");
            }
            return new CompactionResult(0, 0L, 0L);
        }
        EconomyJournal current = new EconomyJournal(file);
        List<Entry> snapshot = List.copyOf(entries.values());
        if (!current.entries().equals(snapshot)) {
            throw new IOException("Economy journal contains transactions not loaded by this provider; refusing compaction.");
        }
        byte[] originalBytes = readJournalSnapshotNoFollow();
        EconomyJournalReconciliation.validateTransitionChain(snapshot);

        ByteArrayOutputStream canonical = new ByteArrayOutputStream();
        for (Entry entry : snapshot) {
            String payload = encodePayload(entry);
            byte[] line = (payload + "|" + sha256(payload) + "\n").getBytes(StandardCharsets.UTF_8);
            if (line.length > MAX_LINE_BYTES || canonical.size() > MAX_FILE_BYTES - line.length) {
                throw new IOException("Canonical economy journal exceeds its safety limit.");
            }
            canonical.write(line);
        }
        byte[] canonicalBytes = canonical.toByteArray();
        Path temporary = file.resolveSibling(file.getFileName() + ".compact.tmp");
        if (!isSafePath(temporary)) {
            throw new IOException("Economy journal compaction path is unsafe.");
        }
        try {
            try (FileChannel channel = FileChannel.open(temporary, StandardOpenOption.CREATE,
                    StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE,
                    java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
                ByteBuffer buffer = ByteBuffer.wrap(canonicalBytes);
                while (buffer.hasRemaining()) channel.write(buffer);
                channel.force(true);
            }

            EconomyJournal candidate = new EconomyJournal(temporary);
            if (!candidate.entries().equals(snapshot)) {
                throw new IOException("Compacted journal failed transaction read-back validation.");
            }
            if (!java.util.Arrays.equals(originalBytes, readJournalSnapshotNoFollow())) {
                throw new IOException("Economy journal changed during compaction; original was left untouched.");
            }
            try {
                Files.move(temporary, file, java.nio.file.StandardCopyOption.REPLACE_EXISTING,
                        java.nio.file.StandardCopyOption.ATOMIC_MOVE);
            } catch (java.nio.file.AtomicMoveNotSupportedException unsupported) {
                throw new IOException("Atomic economy journal compaction is unavailable; original was left untouched.",
                        unsupported);
            }
            byte[] promoted = readJournalSnapshotNoFollow();
            if (!java.util.Arrays.equals(canonicalBytes, promoted)) {
                throw new IOException("Promoted economy journal failed byte-for-byte verification.");
            }
            return new CompactionResult(snapshot.size(), originalBytes.length, promoted.length);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    public record CompactionResult(int transactionCount, long bytesBefore, long bytesAfter) {
        public long bytesSaved() {
            return Math.max(0L, bytesBefore - bytesAfter);
        }
    }

    private byte[] readJournalSnapshotNoFollow() throws IOException {
        if (!isSafePath(file) || !Files.isRegularFile(file, java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
            throw new IOException("Economy journal path is not a safe regular file.");
        }
        try (FileChannel channel = FileChannel.open(file, StandardOpenOption.READ,
                java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
            long initialSize = channel.size();
            if (initialSize > MAX_FILE_BYTES) {
                throw new IOException("Economy journal exceeds the 64 MiB safety limit.");
            }
            ByteArrayOutputStream output = new ByteArrayOutputStream((int) initialSize);
            ByteBuffer buffer = ByteBuffer.allocate(16 * 1024);
            long total = 0L;
            while (true) {
                int read = channel.read(buffer);
                if (read < 0) break;
                if (read == 0) continue;
                total += read;
                if (total > MAX_FILE_BYTES) {
                    throw new IOException("Economy journal exceeds the 64 MiB safety limit.");
                }
                buffer.flip();
                byte[] chunk = new byte[buffer.remaining()];
                buffer.get(chunk);
                output.write(chunk);
                buffer.clear();
            }
            if (total != initialSize || channel.size() != initialSize) {
                throw new IOException("Economy journal changed while it was being read.");
            }
            return output.toByteArray();
        }
    }

    private void loadAndRepairTail() throws IOException {
        if (!isSafePath(file)) throw new IOException("Economy journal path or parent directory is unsafe.");
        if (!Files.exists(file, java.nio.file.LinkOption.NOFOLLOW_LINKS)) return;
        if (!isSafeRegularFile(file)) {
            throw new IOException("Economy journal path is not a safe regular file.");
        }
        byte[] bytes = readJournalSnapshotNoFollow();
        int lineStart = 0;
        for (int i = 0; i < bytes.length; i++) {
            if (bytes[i] != '\n') continue;
            int length = i - lineStart;
            if (length <= 0 || length > MAX_LINE_BYTES) {
                throw new IOException("Economy journal contains an invalid complete record length.");
            }
            parseLine(new String(bytes, lineStart, length, StandardCharsets.UTF_8));
            lineStart = i + 1;
        }
        List<Entry> loadedEntries = new ArrayList<>(entries.values());
        EconomyJournalReconciliation.validateTransitionChain(loadedEntries);
        latestBalances.putAll(EconomyJournalReconciliation.expectedFinalBalances(loadedEntries));
        if (lineStart < bytes.length) {
            try (FileChannel channel = FileChannel.open(file, StandardOpenOption.WRITE,
                    java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
                channel.truncate(lineStart);
                channel.force(true);
            }
        }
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

    private void validateNextTransition(Entry entry) {
        if (entry.changes().isEmpty()) {
            validateNextBalance(entry.accountId(), entry.balanceBefore());
        } else {
            for (AccountChange change : entry.changes()) {
                validateNextBalance(change.accountId(), change.balanceBefore());
            }
        }
    }

    private void validateNextBalance(UUID accountId, BigDecimal before) {
        BigDecimal previous = latestBalances.get(accountId);
        if (previous != null && previous.compareTo(before) != 0) {
            throw new IllegalArgumentException("Economy journal transition is not contiguous for account "
                    + accountId + ".");
        }
    }

    private void recordFinalBalances(Entry entry) {
        if (entry.changes().isEmpty()) {
            latestBalances.put(entry.accountId(), entry.balanceAfter());
        } else {
            for (AccountChange change : entry.changes()) {
                latestBalances.put(change.accountId(), change.balanceAfter());
            }
        }
    }

    private void parseLine(String line) throws IOException {
        int separator = line.lastIndexOf('|');
        if (separator <= 0) throw new IOException("Economy journal record has no checksum.");
        String payload = line.substring(0, separator);
        if (!sha256(payload).equals(line.substring(separator + 1))) {
            throw new IOException("Economy journal checksum mismatch; refusing unsafe recovery.");
        }
        String[] fields = payload.split("\\|", -1);
        try {
            Entry entry;
            if (fields.length == 7 && "1".equals(fields[0])) {
                String id = decodeId(fields[1]);
                UUID account = UUID.fromString(fields[2]);
                BigDecimal amount = new BigDecimal(fields[3]);
                boolean deposit = switch (fields[4]) {
                    case "D" -> true;
                    case "W" -> false;
                    default -> throw new IllegalArgumentException("Invalid transaction direction.");
                };
                entry = new Entry(id, account, amount, deposit,
                        new BigDecimal(fields[5]), new BigDecimal(fields[6]));
            } else if (fields.length == 5 && "2".equals(fields[0]) && "T".equals(fields[3])) {
                String id = decodeId(fields[1]);
                BigDecimal amount = new BigDecimal(fields[2]);
                List<AccountChange> changes = decodeChanges(fields[4]);
                if (changes.size() < 2) throw new IllegalArgumentException("Transfer requires at least two accounts.");
                AccountChange sender = changes.getFirst();
                entry = new Entry(id, sender.accountId(), amount, false,
                        sender.balanceBefore(), sender.balanceAfter(), changes);
            } else {
                throw new IllegalArgumentException("Unsupported or malformed economy journal record.");
            }
            validate(entry);
            Entry previous = entries.putIfAbsent(entry.transactionId(), entry);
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
        if (entry.changes().isEmpty()) {
            return "1|" + id + "|" + entry.accountId() + "|" + entry.amount().toPlainString()
                    + "|" + (entry.deposit() ? "D" : "W") + "|"
                    + entry.balanceBefore().toPlainString() + "|" + entry.balanceAfter().toPlainString();
        }
        StringBuilder changes = new StringBuilder();
        for (AccountChange change : entry.changes()) {
            if (!changes.isEmpty()) changes.append(';');
            changes.append(change.accountId()).append(',')
                    .append(change.balanceBefore().toPlainString()).append(',')
                    .append(change.balanceAfter().toPlainString());
        }
        String encodedChanges = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(changes.toString().getBytes(StandardCharsets.UTF_8));
        return "2|" + id + "|" + entry.amount().toPlainString() + "|T|" + encodedChanges;
    }

    private static List<AccountChange> decodeChanges(String encoded) {
        String raw = strictUtf8(Base64.getUrlDecoder().decode(encoded));
        List<AccountChange> changes = new ArrayList<>();
        for (String part : raw.split(";", -1)) {
            String[] fields = part.split(",", -1);
            if (fields.length != 3) throw new IllegalArgumentException("Invalid account change.");
            changes.add(new AccountChange(UUID.fromString(fields[0]),
                    new BigDecimal(fields[1]), new BigDecimal(fields[2])));
        }
        return List.copyOf(changes);
    }

    private static String decodeId(String encoded) {
        return strictUtf8(Base64.getUrlDecoder().decode(encoded));
    }

    /**
     * Journal fields are identity-bearing data. Replacement characters from a
     * malformed UTF-8 sequence could collapse distinct byte sequences into the
     * same transaction identity, so reject malformed input instead of repairing it.
     */
    private static String strictUtf8(byte[] bytes) {
        try {
            return StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(bytes))
                    .toString();
        } catch (CharacterCodingException malformed) {
            throw new IllegalArgumentException("Economy journal contains malformed UTF-8.", malformed);
        }
    }

    private static void validate(Entry entry) {
        Objects.requireNonNull(entry, "entry");
        if (entry.transactionId() == null || entry.transactionId().isBlank()
                || entry.transactionId().length() > 128 || entry.accountId() == null) {
            throw new IllegalArgumentException("Invalid economy journal identity.");
        }
        BigDecimal amount = money(entry.amount(), true);
        if (entry.changes().isEmpty()) {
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
            return;
        }
        if (entry.deposit() || entry.changes().size() < 2 || entry.changes().size() > 3) {
            throw new IllegalArgumentException("Invalid atomic transfer record.");
        }
        AccountChange sender = entry.changes().getFirst();
        if (!sender.accountId().equals(entry.accountId())
                || sender.balanceBefore().compareTo(entry.balanceBefore()) != 0
                || sender.balanceAfter().compareTo(entry.balanceAfter()) != 0) {
            throw new IllegalArgumentException("Transfer sender snapshot does not match its primary account.");
        }
        java.util.Set<UUID> accounts = new java.util.HashSet<>();
        BigDecimal net = BigDecimal.ZERO.setScale(2);
        for (int i = 0; i < entry.changes().size(); i++) {
            AccountChange change = entry.changes().get(i);
            if (!accounts.add(change.accountId())) throw new IllegalArgumentException("Duplicate account in transfer.");
            BigDecimal before = money(change.balanceBefore(), false);
            BigDecimal after = money(change.balanceAfter(), false);
            if (before.compareTo(MAX_BALANCE) > 0 || after.compareTo(MAX_BALANCE) > 0) {
                throw new IllegalArgumentException("Transfer account balance is outside the permitted range.");
            }
            BigDecimal delta = after.subtract(before);
            if (i == 0) {
                if (delta.compareTo(amount.negate()) != 0) {
                    throw new IllegalArgumentException("Transfer sender debit does not match the amount.");
                }
            } else if (delta.signum() <= 0) {
                throw new IllegalArgumentException("Transfer recipients must receive a positive credit.");
            }
            net = net.add(delta);
        }
        BigDecimal burned = net.negate();
        if (entry.changes().size() == 3) {
            BigDecimal recipientCredit = entry.changes().get(1).balanceAfter()
                    .subtract(entry.changes().get(1).balanceBefore());
            BigDecimal feeCredit = entry.changes().get(2).balanceAfter()
                    .subtract(entry.changes().get(2).balanceBefore());
            if (recipientCredit.add(feeCredit).compareTo(amount) != 0 || net.signum() != 0) {
                throw new IllegalArgumentException("Transfer fee account does not reconcile to the gross amount.");
            }
        } else if (net.signum() > 0 || burned.compareTo(amount) >= 0
                || entry.changes().get(1).balanceAfter()
                    .subtract(entry.changes().get(1).balanceBefore()).compareTo(amount.subtract(burned)) != 0) {
            throw new IllegalArgumentException("Transfer fee burn does not reconcile to the recipient credit.");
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

    public record AccountChange(UUID accountId, BigDecimal balanceBefore, BigDecimal balanceAfter) {
        public AccountChange {
            Objects.requireNonNull(accountId, "accountId");
            Objects.requireNonNull(balanceBefore, "balanceBefore");
            Objects.requireNonNull(balanceAfter, "balanceAfter");
        }
    }

    public record Entry(String transactionId, UUID accountId, BigDecimal amount,
                        boolean deposit, BigDecimal balanceBefore, BigDecimal balanceAfter,
                        List<AccountChange> changes) {
        public Entry(TransactionId transactionId, UUID accountId, BigDecimal amount,
                     boolean deposit, BigDecimal balanceBefore, BigDecimal balanceAfter) {
            this(Objects.requireNonNull(transactionId, "transactionId").toString(),
                    accountId, amount, deposit, balanceBefore, balanceAfter, List.of());
        }

        public Entry(String transactionId, UUID accountId, BigDecimal amount,
                     boolean deposit, BigDecimal balanceBefore, BigDecimal balanceAfter) {
            this(transactionId, accountId, amount, deposit, balanceBefore, balanceAfter, List.of());
        }
        public Entry {
            changes = changes == null ? List.of() : List.copyOf(changes);
        }
        public static Entry transfer(TransactionId transactionId, BigDecimal amount, List<AccountChange> changes) {
            return transfer(Objects.requireNonNull(transactionId, "transactionId").toString(), amount, changes);
        }

        public static Entry transfer(String transactionId, BigDecimal amount, List<AccountChange> changes) {
            if (changes == null || changes.isEmpty()) throw new IllegalArgumentException("Transfer changes are required.");
            AccountChange sender = changes.getFirst();
            return new Entry(transactionId, sender.accountId(), amount, false,
                    sender.balanceBefore(), sender.balanceAfter(), changes);
        }
    }
}
