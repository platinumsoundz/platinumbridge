package com.platinum.core.community;

import com.platinum.core.transaction.TransactionId;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;

/**
 * Fail-closed adapter for exact Guild Bank transfer-receipt lookups.
 * This helper only reads provider evidence and never executes a transfer.
 */
public final class GuildBankReceiptVerifier {
    @FunctionalInterface
    public interface Lookup {
        boolean hasProcessedTransfer(UUID sender, UUID recipient, BigDecimal amount,
                                     BigDecimal fee, UUID actor, TransactionId requestId);
    }

    public record Evidence(boolean lookupSupported, boolean lookupCompleted,
                           boolean transferReceiptFound) { }

    private GuildBankReceiptVerifier() { }

    public static Evidence inspect(boolean supported, String action, UUID memberId, UUID guildId,
                                   BigDecimal amount, TransactionId requestId, Lookup lookup) {
        if (!supported || memberId == null || guildId == null || amount == null
                || amount.signum() <= 0 || requestId == null || lookup == null
                || !("deposit".equals(action) || "withdraw".equals(action))) {
            return new Evidence(supported, false, false);
        }
        UUID bank = GuildBankService.accountId(guildId);
        UUID sender = "deposit".equals(action) ? memberId : bank;
        UUID recipient = "deposit".equals(action) ? bank : memberId;
        try {
            boolean found = lookup.hasProcessedTransfer(sender, recipient, amount,
                    BigDecimal.ZERO, null, requestId);
            return new Evidence(true, true, found);
        } catch (RuntimeException failure) {
            return new Evidence(true, false, false);
        }
    }
}
