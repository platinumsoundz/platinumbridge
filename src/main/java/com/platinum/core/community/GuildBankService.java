package com.platinum.core.community;

import com.platinum.Platinum;
import com.platinum.core.economy.EconomyService;
import com.platinum.core.economy.EconomyTransferResult;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.UUID;

/** Guild treasury backed by the native economy's atomic account-transfer journal. */
public final class GuildBankService {
    private final Platinum plugin;
    private final EconomyService economy;
    private final CommunityService community;

    public GuildBankService(Platinum plugin, EconomyService economy, CommunityService community) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        this.economy = Objects.requireNonNull(economy, "economy");
        this.community = Objects.requireNonNull(community, "community");
    }

    public static UUID accountId(UUID guildId) {
        return UUID.nameUUIDFromBytes(("platinum:guild-bank:" + Objects.requireNonNull(guildId))
                .getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Stable short-window transaction identity prevents a repeated menu click
     * from charging or crediting the same member twice. A later intentional
     * transaction receives a new key after the five-second window.
     */
    public static String transactionId(UUID memberId, UUID guildId, String action,
                                       BigDecimal amount, long nowMillis) {
        Objects.requireNonNull(memberId, "memberId");
        Objects.requireNonNull(guildId, "guildId");
        Objects.requireNonNull(amount, "amount");
        if (!"deposit".equals(action) && !"withdraw".equals(action)) {
            throw new IllegalArgumentException("Unsupported guild bank action.");
        }
        long window = Math.floorDiv(nowMillis, 5_000L);
        String key = "platinum:guild-bank-tx:" + guildId + ":" + memberId + ":" + action + ":"
                + amount.stripTrailingZeros().toPlainString() + ":" + window;
        return UUID.nameUUIDFromBytes(key.getBytes(StandardCharsets.UTF_8)).toString();
    }

    public BigDecimal balance(UUID memberId) {
        UUID guildId = community.guildId(memberId);
        return guildId == null ? null : economy.balance(accountId(guildId));
    }

    public EconomyTransferResult deposit(UUID memberId, BigDecimal amount, String transactionId) {
        UUID guildId = community.guildId(memberId);
        if (guildId == null) return unavailable(transactionId, amount, "You must belong to a guild.");
        return economy.transfer(memberId, accountId(guildId), amount, BigDecimal.ZERO, null,
                transactionId, "Guild bank deposit " + guildId);
    }

    public EconomyTransferResult withdraw(UUID memberId, BigDecimal amount, String transactionId) {
        CommunityService.GuildInfo guild = community.guildInfo(memberId);
        if (guild == null) return unavailable(transactionId, amount, "You must belong to a guild.");
        if (!GuildRoleRules.canWithdraw(guild.role())) {
            return unavailable(transactionId, amount, "Only guild owners and officers may withdraw guild funds.");
        }
        return economy.transfer(accountId(guild.id()), memberId, amount, BigDecimal.ZERO, null,
                transactionId, "Guild bank withdrawal " + guild.id());
    }

    public boolean canDisband(UUID guildId) {
        BigDecimal balance = economy.balance(accountId(guildId));
        return balance != null && balance.signum() == 0;
    }

    private EconomyTransferResult unavailable(String id, BigDecimal amount, String message) {
        return new EconomyTransferResult(EconomyTransferResult.Status.INVALID_ACCOUNT, id, "platinum",
                amount, BigDecimal.ZERO, null, null, null, message);
    }
}
