package com.platinum.core.economy;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Base64;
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
    private final JavaPlugin plugin;
    private final Path file;
    private final YamlConfiguration data = new YamlConfiguration();
    private final EconomyJournal journal;

    public NativeEconomyProvider(JavaPlugin plugin) throws IOException {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        Path directory = plugin.getDataFolder().toPath().resolve("economy");
        Files.createDirectories(directory);
        this.file = directory.resolve("balances.yml");
        if (Files.exists(file)) {
            try {
                data.load(file.toFile());
            } catch (InvalidConfigurationException invalid) {
                throw new IOException("Native economy balances file is invalid YAML.", invalid);
            }
        }
        this.journal = new EconomyJournal(directory.resolve("transactions.log"));
        recoverJournal();
    }

    @Override
    public String id() {
        return "platinum";
    }

    @Override
    public BigDecimal balance(UUID accountId) {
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
    public boolean hasProcessedTransaction(String transactionId) {
        if (transactionId == null || transactionId.isBlank()) return false;
        return journal.entries().stream().anyMatch(entry -> entry.transactionId().equals(transactionId));
    }

    @Override
    public EconomyTransactionOutcome transact(UUID accountId, BigDecimal amount,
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

    private void recoverJournal() throws IOException {
        int recoveredCount = 0;
        for (EconomyJournal.Entry entry : journal.entries()) {
            String path = transactionPath(entry.transactionId());
            if (data.contains(path + ".id")) {
                if (!entry.transactionId().equals(data.getString(path + ".id"))
                        || !entry.accountId().toString().equals(data.getString(path + ".account"))
                        || !entry.amount().toPlainString().equals(data.getString(path + ".amount"))
                        || !(entry.deposit() ? "deposit" : "withdraw").equals(data.getString(path + ".type"))
                        || !entry.balanceAfter().toPlainString().equals(data.getString(path + ".balance_after"))) {
                    throw new IOException("Economy snapshot conflicts with journal transaction "
                            + entry.transactionId() + "; refusing to guess a balance.");
                }
                continue;
            }

            BigDecimal current = balance(entry.accountId());
            if (current.compareTo(entry.balanceBefore()) != 0) {
                throw new IOException("Cannot safely reconcile economy transaction "
                        + entry.transactionId() + ": stored balance does not match its recorded before-balance.");
            }
            writeTransaction(entry);
            recoveredCount++;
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
        data.set("balances." + entry.accountId(), entry.balanceAfter().toPlainString());
        data.set(path + ".id", entry.transactionId());
        data.set(path + ".account", entry.accountId().toString());
        data.set(path + ".amount", entry.amount().toPlainString());
        data.set(path + ".type", entry.deposit() ? "deposit" : "withdraw");
        data.set(path + ".balance_after", entry.balanceAfter().toPlainString());
    }

    private String transactionPath(String transactionId) {
        String key = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(transactionId.getBytes(StandardCharsets.UTF_8));
        return "transactions." + key;
    }

    private void persist() {
        Path temporary = file.resolveSibling(file.getFileName() + ".tmp");
        try {
            Files.writeString(temporary, data.saveToString(), StandardCharsets.UTF_8);
            try {
                Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException unsupported) {
                Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException failure) {
            try {
                Files.deleteIfExists(temporary);
            } catch (IOException cleanupFailure) {
                failure.addSuppressed(cleanupFailure);
            }
            throw new IllegalStateException("Could not persist Platinum economy balances.", failure);
        }
    }
}
