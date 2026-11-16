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
        this(plugin, defaultStorageScope(plugin));
    }

    private static com.platinum.core.setup.TestModeStorageScope defaultStorageScope(JavaPlugin plugin) {
        if (plugin instanceof com.platinum.Platinum platinum) return platinum.storageScope();
        return com.platinum.core.setup.TestModeStorageScope.live();
    }

    public NativeEconomyProvider(JavaPlugin plugin,
                                 com.platinum.core.setup.TestModeStorageScope storageScope) throws IOException {
        this(plugin, com.platinum.core.setup.TestModeStoragePaths.resolve(
                Objects.requireNonNull(plugin, "plugin").getDataFolder().toPath(),
                storageScope, "economy"));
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

    /** Immutable per-account journal history, newest transaction first. */
    public synchronized List<EconomyReceipt> history(UUID accountId, int limit) {
        return receiptHistory(journal.entries(), accountId, limit);
    }

    static List<EconomyReceipt> receiptHistory(List<EconomyJournal.Entry> entries,
                                                UUID accountId, int limit) {
        if (accountId == null || entries == null || entries.isEmpty()) return List.of();
        int safeLimit = Math.max(1, Math.min(50, limit));
        java.util.ArrayList<EconomyReceipt> receipts = new java.util.ArrayList<>();
        for (int index = entries.size() - 1; index >= 0 && receipts.size() < safeLimit; index--) {
            EconomyJournal.Entry entry = entries.get(index);
            if (entry.changes().isEmpty()) {
                if (!accountId.equals(entry.accountId())) continue;
                receipts.add(new EconomyReceipt(index + 1L, entry.transactionId(),
                        entry.deposit() ? EconomyReceipt.Direction.DEPOSIT : EconomyReceipt.Direction.WITHDRAWAL,
                        entry.amount(), BigDecimal.ZERO.setScale(2), null,
                        entry.balanceBefore(), entry.balanceAfter()));
                continue;
            }
            for (int changeIndex = 0; changeIndex < entry.changes().size(); changeIndex++) {
                EconomyJournal.AccountChange change = entry.changes().get(changeIndex);
                if (!accountId.equals(change.accountId())) continue;
                BigDecimal delta = change.balanceAfter().subtract(change.balanceBefore());
                EconomyReceipt.Direction direction = changeIndex == 0
                        ? EconomyReceipt.Direction.SENT
                        : changeIndex == 1 ? EconomyReceipt.Direction.RECEIVED : EconomyReceipt.Direction.FEE_CREDIT;
                BigDecimal amount = changeIndex == 0 ? entry.amount() : delta;
                BigDecimal fee = changeIndex == 0
                        ? entry.amount().subtract(entry.changes().get(1).balanceAfter()
                                .subtract(entry.changes().get(1).balanceBefore()))
                        : BigDecimal.ZERO.setScale(2);
                UUID counterparty = changeIndex == 0 ? entry.changes().get(1).accountId()
                        : entry.changes().getFirst().accountId();
                receipts.add(new EconomyReceipt(index + 1L, entry.transactionId(), direction,
                        amount, fee, counterparty, change.balanceBefore(), change.balanceAfter()));
                break;
            }
        }
        return List.copyOf(receipts);
    }

    static JournalSummary summarize(java.util.List<EconomyJournal.Entry> entries) {
        int deposits = 0;
        int withdrawals = 0;
        int transfers = 0;
        BigDecimal depositTotal = BigDecimal.ZERO.setScale(2);
        BigDecimal withdrawalTotal = BigDecimal.ZERO.setScale(2);
        BigDecimal transferVolume = BigDecimal.ZERO.setScale(2);
        BigDecimal transferFeeBurned = BigDecimal.ZERO.setScale(2);
        for (EconomyJournal.Entry entry : entries) {
            if (!entry.changes().isEmpty()) {
                transfers++;
                transferVolume = transferVolume.add(entry.amount());
                if (entry.changes().size() == 2) {
                    BigDecimal credited = entry.changes().get(1).balanceAfter()
                            .subtract(entry.changes().get(1).balanceBefore());
                    transferFeeBurned = transferFeeBurned.add(entry.amount().subtract(credited));
                }
            } else if (entry.deposit()) {
                deposits++;
                depositTotal = depositTotal.add(entry.amount());
            } else {
                withdrawals++;
                withdrawalTotal = withdrawalTotal.add(entry.amount());
            }
        }
        return new JournalSummary(entries.size(), deposits, withdrawals, transfers,
                depositTotal, withdrawalTotal, transferVolume, transferFeeBurned);
    }

    public record JournalSummary(int transactionCount, int depositCount, int withdrawalCount,
                                 int transferCount, BigDecimal depositTotal,
                                 BigDecimal withdrawalTotal, BigDecimal transferVolume,
                                 BigDecimal transferFeeBurned) { }

    @Override
    public String id() {
        return "platinum";
    }

    @Override
    public boolean supportsAtomicTransfers() {
        return true;
    }

    @Override
    public boolean supportsDurableTransferReceipts() {
        return true;
    }

    @Override
    public synchronized BigDecimal balance(UUID accountId) {
        Objects.requireNonNull(accountId, "accountId");
        String raw = data.getString("balances." + accountId, "0.00");
        try {
            BigDecimal value = new BigDecimal(raw).setScale(2, RoundingMode.UNNECESSARY);
            if (value.signum() < 0 || value.compareTo(MAX_BALANCE) > 0) {
                throw new NumberFormatException("balance outside permitted range");
            }
            return value;
        } catch (NumberFormatException | ArithmeticException invalid) {
            throw new IllegalStateException("Invalid stored economy balance for " + accountId, invalid);
        }
    }

    @Override
    public boolean deposit(UUID accountId, BigDecimal amount, String reason) {
        EconomyTransactionOutcome outcome = transact(accountId, amount, "direct:" + UUID.randomUUID(), true);
        return outcome.status() == EconomyTransactionOutcome.Status.APPLIED;
    }
    @Override
    public boolean withdraw(UUID accountId, BigDecimal amount, String reason) {
        EconomyTransactionOutcome outcome = transact(accountId, amount, "direct:" + UUID.randomUUID(), false);
        return outcome.status() == EconomyTransactionOutcome.Status.APPLIED;
    }

    private BigDecimal normalize(BigDecimal amount) {
        if (amount == null || amount.signum() <= 0
                || amount.compareTo(MAX_BALANCE) > 0) {
            throw new IllegalArgumentException("Amount must be positive and within the Platinum economy limit.");
        }
        return amount.setScale(2, RoundingMode.UNNECESSARY);
    }

    @Override
    public synchronized boolean hasProcessedTransaction(String transactionId) {
        if (transactionId == null || transactionId.isBlank()) return false;
        return journal.containsTransaction(transactionId);
    }

    @Override
    public synchronized EconomyTransactionOutcome transact(UUID accountId, BigDecimal amount,
                                              String transactionId, boolean deposit) {
        Objects.requireNonNull(accountId, "accountId");
        if (transactionId == null || transactionId.isBlank() || transactionId.length() > 128) {
            throw new IllegalArgumentException("A valid transaction ID is required.");
        }
        BigDecimal normalized = normalize(amount);
        String transactionPath = transactionPath(transactionId);
        if (data.contains(transactionPath + ".id")) {
            String previousId = data.getString(transactionPath + ".id");
            String previousAccount = data.getString(transactionPath + ".account");
            String previousAmount = data.getString(transactionPath + ".amount");
            String previousType = data.getString(transactionPath + ".type");
            String requestedType = deposit ? "deposit" : "withdraw";
            if (!transactionId.equals(previousId) || !accountId.toString().equals(previousAccount)
                    || !normalized.toPlainString().equals(previousAmount)
                    || !requestedType.equals(previousType)) {
                throw new IllegalArgumentException("Transaction ID was already used with different transaction details.");
            }
            return new EconomyTransactionOutcome(EconomyTransactionOutcome.Status.DUPLICATE,
                    balance(accountId));
        }

        BigDecimal before = balance(accountId);
        if (!deposit && before.compareTo(normalized) < 0) {
            return new EconomyTransactionOutcome(EconomyTransactionOutcome.Status.INSUFFICIENT_FUNDS, before);
        }
        BigDecimal after = deposit ? before.add(normalized) : before.subtract(normalized);
        if (after.compareTo(MAX_BALANCE) > 0) {
            throw new IllegalArgumentException("Account balance would exceed the Platinum economy limit.");
        }

        EconomyJournal.Entry entry = new EconomyJournal.Entry(
                transactionId, accountId, normalized, deposit, before, after);
        try {
            journal.append(entry);
        } catch (IOException failure) {
            throw new IllegalStateException("Could not durably append the Platinum economy transaction.", failure);
        }

        writeTransaction(entry);
        try {
            persist();
        } catch (RuntimeException snapshotFailure) {
            // The journal record was forced before this point and is the durable
            // commit. Keep the in-memory result and replay it into the snapshot
            // on next startup rather than inviting a duplicate retry/refund.
            plugin.getLogger().severe("[Economy] Transaction " + transactionId
                    + " is durable in the journal, but the balance snapshot could not be refreshed. "
                    + "The journal will reconcile it on next startup.");
        }
        return new EconomyTransactionOutcome(EconomyTransactionOutcome.Status.APPLIED, after);
    }

    @Override
    public synchronized boolean hasProcessedTransfer(UUID sender, UUID recipient, BigDecimal amount,
                                                       BigDecimal fee, UUID feeAccount, String transactionId) {
        if (sender == null || recipient == null || sender.equals(recipient)
                || transactionId == null || transactionId.isBlank()) return false;
        try {
            BigDecimal normalized = normalize(amount);
            BigDecimal normalizedFee = fee == null ? BigDecimal.ZERO.setScale(2)
                    : fee.setScale(2, RoundingMode.UNNECESSARY);
            String path = transactionPath(transactionId);
            return data.contains(path + ".id")
                    && transactionId.equals(data.getString(path + ".id"))
                    && "transfer".equals(data.getString(path + ".type"))
                    && sender.toString().equals(data.getString(path + ".account"))
                    && recipient.toString().equals(data.getString(path + ".recipient"))
                    && normalized.toPlainString().equals(data.getString(path + ".amount"))
                    && normalizedFee.toPlainString().equals(data.getString(path + ".fee"))
                    && (normalizedFee.signum() == 0
                        || (feeAccount == null
                            ? !data.contains(path + ".fee_account")
                            : feeAccount.toString().equals(data.getString(path + ".fee_account"))));
        } catch (RuntimeException invalid) {
            return false;
        }
    }

    @Override
    public synchronized EconomyTransferOutcome transfer(UUID sender, UUID recipient, BigDecimal amount,
                                                          BigDecimal fee, UUID feeAccount, String transactionId) {
        Objects.requireNonNull(sender, "sender");
        Objects.requireNonNull(recipient, "recipient");
        if (sender.equals(recipient)) throw new IllegalArgumentException("Sender and recipient must be different.");
        if (transactionId == null || transactionId.isBlank() || transactionId.length() > 128) {
            throw new IllegalArgumentException("A valid transfer transaction ID is required.");
        }
        BigDecimal normalized = normalize(amount);
        BigDecimal normalizedFee = fee == null ? BigDecimal.ZERO.setScale(2) : fee.setScale(2, RoundingMode.UNNECESSARY);
        if (normalizedFee.signum() < 0 || normalizedFee.compareTo(normalized) >= 0) {
            throw new IllegalArgumentException("Transfer fee must be zero or less than the transfer amount.");
        }
        if (normalizedFee.signum() > 0 && feeAccount != null
                && (feeAccount.equals(sender) || feeAccount.equals(recipient))) {
            throw new IllegalArgumentException("A fee account must be separate from both transfer accounts.");
        }
        String path = transactionPath(transactionId);
        if (data.contains(path + ".id")) {
            boolean same = transactionId.equals(data.getString(path + ".id"))
                    && "transfer".equals(data.getString(path + ".type"))
                    && sender.toString().equals(data.getString(path + ".account"))
                    && recipient.toString().equals(data.getString(path + ".recipient"))
                    && normalized.toPlainString().equals(data.getString(path + ".amount"))
                    && normalizedFee.toPlainString().equals(data.getString(path + ".fee"))
                    && (normalizedFee.signum() == 0
                        || (feeAccount == null
                            ? !data.contains(path + ".fee_account")
                            : feeAccount.toString().equals(data.getString(path + ".fee_account"))));
            if (!same) throw new IllegalArgumentException("Transfer ID was already used with different details.");
            return new EconomyTransferOutcome(EconomyTransferOutcome.Status.DUPLICATE,
                    balance(sender), balance(recipient),
                    normalizedFee.signum() == 0 || feeAccount == null ? BigDecimal.ZERO.setScale(2) : balance(feeAccount));
        }

        BigDecimal senderBefore = balance(sender);
        if (senderBefore.compareTo(normalized) < 0) {
            return new EconomyTransferOutcome(EconomyTransferOutcome.Status.INSUFFICIENT_FUNDS,
                    senderBefore, balance(recipient),
                    normalizedFee.signum() == 0 || feeAccount == null ? BigDecimal.ZERO.setScale(2) : balance(feeAccount));
        }
        BigDecimal recipientCredit = normalized.subtract(normalizedFee);
        BigDecimal senderAfter = senderBefore.subtract(normalized);
        BigDecimal recipientBefore = balance(recipient);
        BigDecimal recipientAfter = recipientBefore.add(recipientCredit);
        if (senderAfter.signum() < 0 || recipientAfter.compareTo(MAX_BALANCE) > 0) {
            throw new IllegalArgumentException("Transfer would create an invalid account balance.");
        }
        java.util.List<EconomyJournal.AccountChange> changes = new java.util.ArrayList<>();
        changes.add(new EconomyJournal.AccountChange(sender, senderBefore, senderAfter));
        changes.add(new EconomyJournal.AccountChange(recipient, recipientBefore, recipientAfter));
        BigDecimal feeAfter = BigDecimal.ZERO.setScale(2);
        if (normalizedFee.signum() > 0 && feeAccount != null) {
            BigDecimal feeBefore = balance(feeAccount);
            feeAfter = feeBefore.add(normalizedFee);            if (feeAfter.compareTo(MAX_BALANCE) > 0) {
                throw new IllegalArgumentException("Fee account would exceed the Platinum economy limit.");
            }
            changes.add(new EconomyJournal.AccountChange(feeAccount, feeBefore, feeAfter));
        }

        EconomyJournal.Entry entry = EconomyJournal.Entry.transfer(transactionId, normalized, changes);
        try {
            journal.append(entry);
        } catch (IOException failure) {
            throw new IllegalStateException("Could not durably append the atomic Platinum transfer.", failure);
        }
        writeTransaction(entry);
        String txPath = transactionPath(transactionId);
        data.set(txPath + ".type", "transfer");
        data.set(txPath + ".recipient", recipient.toString());
        data.set(txPath + ".fee", normalizedFee.toPlainString());
        if (normalizedFee.signum() > 0 && feeAccount != null) data.set(txPath + ".fee_account", feeAccount.toString());
        try {
            persist();
        } catch (RuntimeException snapshotFailure) {
            plugin.getLogger().severe("[Economy] Atomic transfer " + transactionId                    + " is durable in the journal, but the balance snapshot could not be refreshed. "
                    + "The journal will reconcile it on next startup.");
        }
        return new EconomyTransferOutcome(EconomyTransferOutcome.Status.APPLIED,
                senderAfter, recipientAfter, feeAfter);
    }

    private void recoverJournal() throws IOException {
        int recoveredCount = 0;
        for (EconomyJournal.Entry entry : journal.entries()) {
            String path = transactionPath(entry.transactionId());
            if (data.contains(path + ".id")) {
                if (!entry.transactionId().equals(data.getString(path + ".id"))
                        || !entry.accountId().toString().equals(data.getString(path + ".account"))
                        || !entry.amount().toPlainString().equals(data.getString(path + ".amount"))
                        || !(entry.deposit() ? "deposit" : entry.changes().isEmpty() ? "withdraw" : "transfer")
                                .equals(data.getString(path + ".type"))
                        || !entry.balanceAfter().toPlainString().equals(data.getString(path + ".balance_after"))) {
                    throw new IOException("Economy snapshot conflicts with journal transaction "
                            + entry.transactionId() + "; refusing to guess a balance.");
                }
                if (!entry.changes().isEmpty()) {
                    for (EconomyJournal.AccountChange change : entry.changes()) {
                        String changePath = path + ".changes." + change.accountId() + ".";
                        if (!change.balanceBefore().toPlainString().equals(data.getString(changePath + "before"))
                                || !change.balanceAfter().toPlainString().equals(data.getString(changePath + "after"))) {
                            throw new IOException("Economy snapshot transfer details conflict with journal transaction "
                                    + entry.transactionId() + ".");
                        }
                    }
                    BigDecimal recipientCredit = entry.changes().get(1).balanceAfter()
                            .subtract(entry.changes().get(1).balanceBefore());
                    BigDecimal fee = entry.amount().subtract(recipientCredit);
                    if (!entry.changes().get(1).accountId().toString().equals(data.getString(path + ".recipient"))
                            || !fee.toPlainString().equals(data.getString(path + ".fee"))) {
                        throw new IOException("Economy snapshot transfer recipients or fee conflict with journal transaction "
                                + entry.transactionId() + ".");
                    }
                    if (entry.changes().size() == 3
                            && !entry.changes().get(2).accountId().toString().equals(data.getString(path + ".fee_account"))) {
                        throw new IOException("Economy snapshot fee account conflicts with journal transaction "
                                + entry.transactionId() + ".");
                    }
                }
                // A present transaction record may be historical: later valid journal
                // entries can have advanced live account balances. Validate its saved
                // transition metadata above rather than comparing against today's balance.
                continue;
            }

            if (entry.changes().isEmpty()) {
                BigDecimal current = balance(entry.accountId());
                if (current.compareTo(entry.balanceBefore()) != 0) {
                    throw new IOException("Cannot safely reconcile economy transaction "
                            + entry.transactionId() + ": stored balance does not match its recorded before-balance.");
                }
            } else {
                for (EconomyJournal.AccountChange change : entry.changes()) {
                    if (balance(change.accountId()).compareTo(change.balanceBefore()) != 0) {
                        throw new IOException("Cannot safely reconcile atomic transfer "
                                + entry.transactionId() + ": at least one account no longer matches its before-balance.");
                    }
                }
            }
            writeTransaction(entry);
            recoveredCount++;
        }
        for (var checkpoint : journal.latestBalances().entrySet()) {
            BigDecimal snapshotBalance = balance(checkpoint.getKey());
            if (snapshotBalance.compareTo(checkpoint.getValue()) != 0) {
                throw new IOException("Economy snapshot balance conflicts with the journal's final balance for account "
                        + checkpoint.getKey() + "; refusing to guess a balance.");
            }
        }
        if (recoveredCount > 0) {
            try {
                persist();
                plugin.getLogger().info("[Economy] Reconciled " + recoveredCount
                        + " missing journal record(s) into the balance snapshot.");
            } catch (RuntimeException failure) {
                plugin.getLogger().severe("[Economy] Recovered transactions remain durable in the journal, "
                        + "but the balance snapshot could not be refreshed. " + failure.getClass().getSimpleName());
            }
        }
    }

    private void writeTransaction(EconomyJournal.Entry entry) {
        String path = transactionPath(entry.transactionId());
        if (entry.changes().isEmpty()) {
            data.set("balances." + entry.accountId(), entry.balanceAfter().toPlainString());
        } else {
            for (EconomyJournal.AccountChange change : entry.changes()) {
                data.set("balances." + change.accountId(), change.balanceAfter().toPlainString());
            }
        }
        data.set(path + ".id", entry.transactionId());
        data.set(path + ".account", entry.accountId().toString());
        data.set(path + ".amount", entry.amount().toPlainString());
        data.set(path + ".type", entry.deposit() ? "deposit" : entry.changes().isEmpty() ? "withdraw" : "transfer");
        data.set(path + ".balance_after", entry.balanceAfter().toPlainString());
        for (EconomyJournal.AccountChange change : entry.changes()) {
            data.set(path + ".changes." + change.accountId() + ".before", change.balanceBefore().toPlainString());
            data.set(path + ".changes." + change.accountId() + ".after", change.balanceAfter().toPlainString());
        }
        if (!entry.changes().isEmpty()) {
            data.set(path + ".recipient", entry.changes().get(1).accountId().toString());
            BigDecimal credited = entry.changes().get(1).balanceAfter()
                    .subtract(entry.changes().get(1).balanceBefore());
            BigDecimal fee = entry.amount().subtract(credited);
            data.set(path + ".fee", fee.toPlainString());
            if (entry.changes().size() == 3) {
                data.set(path + ".fee_account", entry.changes().get(2).accountId().toString());
            }
        }
    }

    private String transactionPath(String transactionId) {
        String key = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(transactionId.getBytes(StandardCharsets.UTF_8));
        return "transactions." + key;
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
     */    private void writeSnapshot(boolean rotateBackup) throws IOException {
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