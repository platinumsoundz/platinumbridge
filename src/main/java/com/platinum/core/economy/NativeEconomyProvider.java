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
import java.util.Objects;
import java.util.UUID;

/**
 * Platinum-owned economy balances.
 *
 * This provider does not require Vault or another economy plugin. Each
 * successful balance mutation is persisted atomically before it is reported
 * as successful. All calls are made on the server thread through EconomyService.
 */
public final class NativeEconomyProvider implements TransactionalEconomyProvider {

    private static final BigDecimal MAX_BALANCE = new BigDecimal("1000000000000.00");
    private final JavaPlugin plugin;
    private final Path file;
    private final YamlConfiguration data = new YamlConfiguration();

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
        Objects.requireNonNull(accountId, "accountId");
        BigDecimal normalized = normalize(amount);
        BigDecimal before = balance(accountId);
        BigDecimal after = before.add(normalized);
        if (after.compareTo(MAX_BALANCE) > 0) {
            throw new IllegalArgumentException("Account balance would exceed the Platinum economy limit.");
        }
        data.set("balances." + accountId, after.toPlainString());
        try {
            persist();
            return true;
        } catch (RuntimeException failure) {
            data.set("balances." + accountId, before.toPlainString());
            throw failure;
        }
    }

    @Override
    public boolean withdraw(UUID accountId, BigDecimal amount, String reason) {
        Objects.requireNonNull(accountId, "accountId");
        BigDecimal normalized = normalize(amount);
        BigDecimal before = balance(accountId);
        if (before.compareTo(normalized) < 0) return false;
        data.set("balances." + accountId, before.subtract(normalized).toPlainString());
        try {
            persist();
            return true;
        } catch (RuntimeException failure) {
            data.set("balances." + accountId, before.toPlainString());
            throw failure;
        }
    }

    private BigDecimal normalize(BigDecimal amount) {
        if (amount == null || amount.signum() <= 0) {
            throw new IllegalArgumentException("Amount must be positive.");
        }
        return amount.setScale(2, RoundingMode.UNNECESSARY);
    }

    @Override
    public EconomyTransactionOutcome transact(UUID accountId, BigDecimal amount,
                                              String transactionId, boolean deposit) {
        Objects.requireNonNull(accountId, "accountId");
        if (transactionId == null || transactionId.isBlank() || transactionId.length() > 128) {
            throw new IllegalArgumentException("A valid transaction ID is required.");
        }
        BigDecimal normalized = normalize(amount);
        String key = java.util.Base64.getUrlEncoder().withoutPadding()
                .encodeToString(transactionId.getBytes(StandardCharsets.UTF_8));
        String transactionPath = "transactions." + key;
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
        data.set("balances." + accountId, after.toPlainString());
        data.set(transactionPath + ".id", transactionId);
        data.set(transactionPath + ".account", accountId.toString());
        data.set(transactionPath + ".amount", normalized.toPlainString());
        data.set(transactionPath + ".type", deposit ? "deposit" : "withdraw");
        data.set(transactionPath + ".balance_after", after.toPlainString());
        try {
            persist();
            return new EconomyTransactionOutcome(EconomyTransactionOutcome.Status.APPLIED, after);
        } catch (RuntimeException failure) {
            data.set("balances." + accountId, before.toPlainString());
            data.set(transactionPath, null);
            throw failure;
        }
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
