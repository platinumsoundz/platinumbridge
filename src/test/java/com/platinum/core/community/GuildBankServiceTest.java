package com.platinum.core.community;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class GuildBankServiceTest {
    @Test
    void repeatedSameActionWithinWindowUsesSameTransactionId() {
        UUID member = UUID.randomUUID();
        UUID guild = UUID.randomUUID();
        String first = GuildBankService.transactionId(member, guild, "deposit",
                new BigDecimal("10.00"), 100_000L);
        String repeated = GuildBankService.transactionId(member, guild, "deposit",
                new BigDecimal("10.0"), 104_999L);

        assertEquals(first, repeated);
    }

    @Test
    void differentActionsAmountsMembersOrWindowsUseDifferentIds() {
        UUID member = UUID.randomUUID();
        UUID guild = UUID.randomUUID();
        String deposit = GuildBankService.transactionId(member, guild, "deposit",
                new BigDecimal("10.00"), 100_000L);

        assertNotEquals(deposit, GuildBankService.transactionId(member, guild, "withdraw",
                new BigDecimal("10.00"), 100_000L));
        assertNotEquals(deposit, GuildBankService.transactionId(member, guild, "deposit",
                new BigDecimal("100.00"), 100_000L));
        assertNotEquals(deposit, GuildBankService.transactionId(UUID.randomUUID(), guild, "deposit",
                new BigDecimal("10.00"), 100_000L));
        assertNotEquals(deposit, GuildBankService.transactionId(member, guild, "deposit",
                new BigDecimal("10.00"), 105_000L));
        assertNotEquals(deposit, GuildBankService.transactionId(member, UUID.randomUUID(), "deposit",
                new BigDecimal("10.00"), 100_000L));
    }

    @Test
    void rejectsUnknownActionsAndNullIdentityInputs() {
        assertThrows(IllegalArgumentException.class, () -> GuildBankService.transactionId(
                UUID.randomUUID(), UUID.randomUUID(), "transfer", BigDecimal.TEN, 1L));
        assertThrows(NullPointerException.class, () -> GuildBankService.transactionId(
                null, UUID.randomUUID(), "deposit", BigDecimal.TEN, 1L));
    }
}
