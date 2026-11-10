package com.platinum.core.economy;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EconomyReconciliationSummaryTest {
    @Test
    void totalsDepositsAndWithdrawalsWithoutChangingJournalEntries() {
        UUID account = UUID.fromString("00000000-0000-0000-0000-000000000001");
        List<EconomyJournal.Entry> entries = List.of(
                new EconomyJournal.Entry("d1", account, new BigDecimal("10.00"), true,
                        new BigDecimal("0.00"), new BigDecimal("10.00")),
                new EconomyJournal.Entry("w1", account, new BigDecimal("3.25"), false,
                        new BigDecimal("10.00"), new BigDecimal("6.75")),
                new EconomyJournal.Entry("d2", account, new BigDecimal("2.00"), true,
                        new BigDecimal("6.75"), new BigDecimal("8.75")));

        NativeEconomyProvider.JournalSummary summary = NativeEconomyProvider.summarize(entries);

        assertEquals(3, summary.transactionCount());
        assertEquals(2, summary.depositCount());
        assertEquals(1, summary.withdrawalCount());
        assertEquals(new BigDecimal("12.00"), summary.depositTotal());
        assertEquals(new BigDecimal("3.25"), summary.withdrawalTotal());
        assertEquals(3, entries.size());
    }
}
