package com.platinum.core.community;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class GuildBankServiceTest {
    @Test
    void repeatedSameActionWithinWindowUsesSameTransactionId() {
        UUID member = UUID.randomUUID();
        String first = GuildBankService.transactionId(member, "deposit",
                new BigDecimal("10.00"), 100_000L);
        String repeated = GuildBankService.transactionId(member, "deposit",
                new BigDecimal("10.0"), 104_999L);

        assertEquals(first, repeated);
    }

    @Test
    void differentActionsAmountsMembersOrWindowsUseDifferentIds() {
        UUID member = UUID.randomUUID();
        String deposit = GuildBankService.transactionId(member, "deposit",
                new BigDecimal("10.00"), 100_000L);

        assertNotEquals(deposit, GuildBankService.transactionId(member, "withdraw",
                new BigDecimal("10.00"), 100_000L));
        assertNotEquals(deposit, GuildBankService.transactionId(member, "deposit",
                new BigDecimal("100.00"), 100_000L));
        assertNotEquals(deposit, GuildBankService.transactionId(UUID.randomUUID(), "deposit",
                new BigDecimal("10.00"), 100_000L));
        assertNotEquals(deposit, GuildBankService.transactionId(member, "deposit",
                new BigDecimal("10.00"), 105_000L));
    }

    @Test
    void rejectsUnknownActionsAndNullIdentityInputs() {
        assertThrows(IllegalArgumentException.class, () -> GuildBankService.transactionId(
                UUID.randomUUID(), "transfer", BigDecimal.TEN, 1L));
        assertThrows(NullPointerException.class, () -> GuildBankService.transactionId(
                null, "deposit", BigDecimal.TEN, 1L));
    }
}
