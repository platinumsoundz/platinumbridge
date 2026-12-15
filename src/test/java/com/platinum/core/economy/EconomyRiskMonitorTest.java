package com.platinum.core.economy;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class EconomyRiskMonitorTest {
    private static final UUID ACCOUNT = UUID.fromString("00000000-0000-0000-0000-000000000010");

    @Test
    void largeTransactionsProduceReviewSignalWithoutBlocking() {
        EconomyRiskMonitor monitor = new EconomyRiskMonitor(new BigDecimal("500.00"), 8, 60);

        var signals = monitor.observe(ACCOUNT, "tx-large", new BigDecimal("500.00"), true, "player shop sale");

        assertEquals(1, signals.size());
        assertEquals("large_transaction", signals.getFirst().type());
        assertTrue(signals.getFirst().details().contains("player shop sale"));
    }

    @Test
    void rapidTransactionsAreFlaggedOnlyAfterConfiguredThreshold() {
        EconomyRiskMonitor monitor = new EconomyRiskMonitor(new BigDecimal("10000.00"), 3, 60);

        assertTrue(monitor.observe(ACCOUNT, "tx-1", BigDecimal.ONE, true, "test").isEmpty());
        assertTrue(monitor.observe(ACCOUNT, "tx-2", BigDecimal.ONE, false, "test").isEmpty());
        var signals = monitor.observe(ACCOUNT, "tx-3", BigDecimal.ONE, true, "test");

        assertEquals(1, signals.size());
        assertEquals("rapid_transactions", signals.getFirst().type());
        assertTrue(signals.getFirst().details().contains("count=3"));
    }

    @Test
    void monitorRejectsUnsafeThresholdConfiguration() {
        assertThrows(IllegalArgumentException.class,
                () -> new EconomyRiskMonitor(BigDecimal.ZERO, 8, 60));
        assertThrows(IllegalArgumentException.class,
                () -> new EconomyRiskMonitor(BigDecimal.ONE, 1, 60));
    }
}
