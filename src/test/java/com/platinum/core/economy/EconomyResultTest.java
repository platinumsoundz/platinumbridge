package com.platinum.core.economy;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class EconomyResultTest {

    @Test
    void onlySuccessIsSuccessful() {
        EconomyResult success = new EconomyResult(EconomyResult.Status.SUCCESS,
                "test-1", "provider", new BigDecimal("5.00"),
                new BigDecimal("15.00"), "ok");
        EconomyResult rejected = new EconomyResult(EconomyResult.Status.PROVIDER_REJECTED,
                "test-2", "provider", new BigDecimal("5.00"), null, "rejected");

        assertTrue(success.successful());
        assertFalse(rejected.successful());
    }

    @Test
    void resultRetainsExactMoneyValues() {
        BigDecimal amount = new BigDecimal("1234.56");
        EconomyResult result = new EconomyResult(EconomyResult.Status.SUCCESS,
                "idempotency-key", "vault", amount, new BigDecimal("9999.99"), "ok");

        assertEquals(0, amount.compareTo(result.amount()));
        assertEquals("idempotency-key", result.transactionId());
    }
}
