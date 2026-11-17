package com.platinum.core.community;

import com.platinum.core.transaction.TransactionId;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class GuildBankReceiptVerifierTest {
    @Test
    void depositChecksExactMemberToGuildTransferAndRequestIdentity() {
        UUID member = UUID.randomUUID();
        UUID guild = UUID.randomUUID();
        BigDecimal amount = new BigDecimal("12.50");
        TransactionId requestId = TransactionId.deterministic("guild-bank", "deposit-1");
        List<Object> actual = new ArrayList<>();

        GuildBankReceiptVerifier.Evidence evidence = GuildBankReceiptVerifier.inspect(
                true, "deposit", member, guild, amount, requestId,
                (sender, recipient, transferAmount, fee, actor, id) -> {
                    actual.add(sender);
                    actual.add(recipient);
                    actual.add(transferAmount);
                    actual.add(fee);
                    actual.add(actor);
                    actual.add(id);
                    return true;
                });

        assertTrue(evidence.lookupSupported());
        assertTrue(evidence.lookupCompleted());
        assertTrue(evidence.transferReceiptFound());
        assertEquals(java.util.Arrays.asList(member, GuildBankService.accountId(guild), amount,
                BigDecimal.ZERO, null, requestId), actual);
    }

    @Test
    void withdrawalChecksExactGuildToMemberTransferAndRequestIdentity() {
        UUID member = UUID.randomUUID();
        UUID guild = UUID.randomUUID();
        BigDecimal amount = new BigDecimal("4.25");
        TransactionId requestId = TransactionId.deterministic("guild-bank", "withdraw-1");

        GuildBankReceiptVerifier.Evidence evidence = GuildBankReceiptVerifier.inspect(
                true, "withdraw", member, guild, amount, requestId,
                (sender, recipient, transferAmount, fee, actor, id) ->
                        sender.equals(GuildBankService.accountId(guild))
                                && recipient.equals(member) && transferAmount.equals(amount)
                                && fee.equals(BigDecimal.ZERO) && actor == null && id.equals(requestId));

        assertTrue(evidence.lookupCompleted());
        assertTrue(evidence.transferReceiptFound());
    }

    @Test
    void unsupportedOrFailedProviderLookupFailsClosed() {
        UUID member = UUID.randomUUID();
        UUID guild = UUID.randomUUID();
        TransactionId requestId = TransactionId.deterministic("guild-bank", "uncertain");
        List<TransactionId> calls = new ArrayList<>();

        GuildBankReceiptVerifier.Evidence unsupported = GuildBankReceiptVerifier.inspect(
                false, "deposit", member, guild, BigDecimal.ONE, requestId,
                (sender, recipient, amount, fee, actor, id) -> {
                    calls.add(id);
                    return true;
                });
        GuildBankReceiptVerifier.Evidence failed = GuildBankReceiptVerifier.inspect(
                true, "deposit", member, guild, BigDecimal.ONE, requestId,
                (sender, recipient, amount, fee, actor, id) -> {
                    calls.add(id);
                    throw new IllegalStateException("provider unavailable");
                });

        assertFalse(unsupported.lookupCompleted());
        assertFalse(unsupported.transferReceiptFound());
        assertFalse(failed.lookupCompleted());
        assertFalse(failed.transferReceiptFound());
        assertEquals(List.of(requestId), calls);
    }

    @Test
    void invalidRequestInputsFailClosedWithoutProviderCalls() {
        TransactionId requestId = TransactionId.deterministic("guild-bank", "invalid");
        assertFalse(GuildBankReceiptVerifier.inspect(true, "unknown", UUID.randomUUID(),
                UUID.randomUUID(), BigDecimal.ONE, requestId, (a, b, c, d, e, f) -> true).lookupCompleted());
        assertFalse(GuildBankReceiptVerifier.inspect(true, "deposit", null,
                UUID.randomUUID(), BigDecimal.ONE, requestId, (a, b, c, d, e, f) -> true).lookupCompleted());
        assertFalse(GuildBankReceiptVerifier.inspect(true, "deposit", UUID.randomUUID(),
                UUID.randomUUID(), BigDecimal.ZERO, requestId, (a, b, c, d, e, f) -> true).lookupCompleted());
        assertFalse(GuildBankReceiptVerifier.inspect(true, "deposit", UUID.randomUUID(),
                UUID.randomUUID(), BigDecimal.ONE, requestId, null).lookupCompleted());
    }
}
