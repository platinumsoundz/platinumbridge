package com.platinum.core.economy;

import net.milkbowl.vault.economy.Economy;
import net.milkbowl.vault.economy.EconomyResponse;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;
import java.util.UUID;

/**
 * Vault adapter. It delegates to the supplied Vault service and does not
 * create or own a separate balance store.
 */
public final class VaultEconomyProvider implements EconomyProvider {

    private final Economy economy;

    public VaultEconomyProvider(Economy economy) {
        this.economy = Objects.requireNonNull(economy, "economy");
    }

    private OfflinePlayer player(UUID accountId) {
        return Bukkit.getOfflinePlayer(Objects.requireNonNull(accountId, "accountId"));
    }

    @Override
    public String id() {
        return "vault";
    }

    @Override
    public BigDecimal balance(UUID accountId) {
        return BigDecimal.valueOf(economy.getBalance(player(accountId))).setScale(2, RoundingMode.HALF_UP);
    }

    @Override
    public boolean deposit(UUID accountId, BigDecimal amount, String reason) {
        EconomyResponse response = economy.depositPlayer(player(accountId), amount.doubleValue());
        return response != null && response.transactionSuccess();
    }

    @Override
    public boolean withdraw(UUID accountId, BigDecimal amount, String reason) {
        EconomyResponse response = economy.withdrawPlayer(player(accountId), amount.doubleValue());
        return response != null && response.transactionSuccess();
    }
}
