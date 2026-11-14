package com.platinum.core.community;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.UUID;
import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.*;

class GuildBankServiceTest {
    private static String legacyTransactionId(UUID member, UUID guild, String action,
                                              BigDecimal amount, long now) {
        try {
            Method method = GuildBankService.class.getDeclaredMethod("transactionId",
                    UUID.class, UUID.class, String.class, BigDecimal.class, long.class);
            return (String) method.invoke(null, member, guild, action, amount, now);
        } catch (java.lang.reflect.InvocationTargetException failure) {
            Throwable cause = failure.getCause();
            if (cause instanceof RuntimeException runtime) throw runtime;
            if (cause instanceof Error error) throw error;
            throw new AssertionError("Legacy transaction identity failed", cause);
        } catch (ReflectiveOperationException failure) {
            throw new AssertionError("Legacy transaction identity contract changed", failure);
        }
    }

    @Test
    void repeatedSameActionWithinWindowUsesSameTransactionId() {
        UUID member = UUID.randomUUID();
        UUID guild = UUID.randomUUID();
        String first = legacyTransactionId(member, guild, "deposit",
                new BigDecimal("10.00"), 100_000L);
        String repeated = legacyTransactionId(member, guild, "deposit",
                new BigDecimal("10.0"), 104_999L);

        assertEquals(first, repeated);
    }

    @Test
    void differentActionsAmountsMembersOrWindowsUseDifferentIds() {
        UUID member = UUID.randomUUID();
        UUID guild = UUID.randomUUID();
        String deposit = legacyTransactionId(member, guild, "deposit",
                new BigDecimal("10.00"), 100_000L);

        assertNotEquals(deposit, legacyTransactionId(member, guild, "withdraw",
                new BigDecimal("10.00"), 100_000L));
        assertNotEquals(deposit, legacyTransactionId(member, guild, "deposit",
                new BigDecimal("100.00"), 100_000L));
        assertNotEquals(deposit, legacyTransactionId(UUID.randomUUID(), guild, "deposit",
                new BigDecimal("10.00"), 100_000L));
        assertNotEquals(deposit, legacyTransactionId(member, guild, "deposit",
                new BigDecimal("10.00"), 105_000L));
        assertNotEquals(deposit, legacyTransactionId(member, UUID.randomUUID(), "deposit",
                new BigDecimal("10.00"), 100_000L));
    }

    @Test
    void rejectsUnknownActionsAndNullIdentityInputs() {
        assertThrows(IllegalArgumentException.class, () -> legacyTransactionId(
                UUID.randomUUID(), UUID.randomUUID(), "transfer", BigDecimal.TEN, 1L));
        assertThrows(NullPointerException.class, () -> legacyTransactionId(
                null, UUID.randomUUID(), "deposit", BigDecimal.TEN, 1L));
    }
}
