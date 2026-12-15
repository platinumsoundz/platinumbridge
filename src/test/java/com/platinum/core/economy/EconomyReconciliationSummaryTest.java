package com.platinum.core.economy;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EconomyReconciliationSummaryTest {
    @Test
    void totalsDepositsWithdrawalsAndTransfersWithoutChangingJournalEntries() {
        UUID account = UUID.fromString("00000000-0000-0000-0000-000000000001");
        List<EconomyJournal.Entry> entries = List.of(
                new EconomyJournal.Entry("d1", account, new BigDecimal("10.00"), true,
                        new BigDecimal("0.00"), new BigDecimal("10.00")),
                new EconomyJournal.Entry("w1", account, new BigDecimal("3.25"), false,
                        new BigDecimal("10.00"), new BigDecimal("6.75")),
                new EconomyJournal.Entry("d2", account, new BigDecimal("2.00"), true,
                        new BigDecimal("6.75"), new BigDecimal("8.75")),
                EconomyJournal.Entry.transfer("t1", new BigDecimal("4.00"), List.of(
                        new EconomyJournal.AccountChange(account, new BigDecimal("8.75"), new BigDecimal("4.75")),
                        new EconomyJournal.AccountChange(UUID.fromString("00000000-0000-0000-0000-000000000002"),
                                new BigDecimal("0.00"), new BigDecimal("4.00")))),
                EconomyJournal.Entry.transfer("t2", new BigDecimal("2.00"), List.of(
                        new EconomyJournal.AccountChange(account, new BigDecimal("4.75"), new BigDecimal("2.75")),
                        new EconomyJournal.AccountChange(UUID.fromString("00000000-0000-0000-0000-000000000002"),
                                new BigDecimal("4.00"), new BigDecimal("5.75")))));

        NativeEconomyProvider.JournalSummary summary = NativeEconomyProvider.summarize(entries);

        assertEquals(5, summary.transactionCount());
        assertEquals(2, summary.depositCount());
        assertEquals(1, summary.withdrawalCount());
        assertEquals(2, summary.transferCount());
        assertEquals(new BigDecimal("6.00"), summary.transferVolume());
        assertEquals(new BigDecimal("0.25"), summary.transferFeeBurned());
        assertEquals(new BigDecimal("12.00"), summary.depositTotal());
        assertEquals(new BigDecimal("3.25"), summary.withdrawalTotal());
        assertEquals(5, entries.size());
    }
}
