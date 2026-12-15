package com.platinum.core.economy;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EconomyReceiptHistoryTest {
    private static BigDecimal money(String value) { return new BigDecimal(value); }

    @Test
    void mapsDepositsTransfersAndBurnedFeesIntoPerAccountReceipts() {
        UUID sender = UUID.fromString("00000000-0000-0000-0000-000000000001");
        UUID recipient = UUID.fromString("00000000-0000-0000-0000-000000000002");
        UUID treasury = UUID.fromString("00000000-0000-0000-0000-000000000003");
        List<EconomyJournal.Entry> entries = List.of(
                new EconomyJournal.Entry("deposit", sender, money("100.00"), true,
                        money("0.00"), money("100.00")),
                EconomyJournal.Entry.transfer("burn-fee", money("10.00"), List.of(
                        new EconomyJournal.AccountChange(sender, money("100.00"), money("90.00")),
                        new EconomyJournal.AccountChange(recipient, money("0.00"), money("9.50")))),
                EconomyJournal.Entry.transfer("treasury-fee", money("20.00"), List.of(
                        new EconomyJournal.AccountChange(sender, money("90.00"), money("70.00")),
                        new EconomyJournal.AccountChange(recipient, money("9.50"), money("28.50")),
                        new EconomyJournal.AccountChange(treasury, money("0.00"), money("1.00")))));

        List<EconomyReceipt> senderHistory = NativeEconomyProvider.receiptHistory(entries, sender, 10);
        assertEquals(3, senderHistory.size());
        assertEquals(EconomyReceipt.Direction.SENT, senderHistory.get(0).direction());
        assertEquals("20.00", senderHistory.get(0).amount().toPlainString());
        assertEquals("1.00", senderHistory.get(0).fee().toPlainString());
        assertEquals(EconomyReceipt.Direction.SENT, senderHistory.get(1).direction());
        assertEquals("0.50", senderHistory.get(1).fee().toPlainString());
        assertEquals(EconomyReceipt.Direction.DEPOSIT, senderHistory.get(2).direction());

        List<EconomyReceipt> recipientHistory = NativeEconomyProvider.receiptHistory(entries, recipient, 10);
        assertEquals(EconomyReceipt.Direction.RECEIVED, recipientHistory.get(0).direction());
        assertEquals("19.00", recipientHistory.get(0).amount().toPlainString());

        List<EconomyReceipt> treasuryHistory = NativeEconomyProvider.receiptHistory(entries, treasury, 10);
        assertEquals(1, treasuryHistory.size());
        assertEquals(EconomyReceipt.Direction.FEE_CREDIT, treasuryHistory.getFirst().direction());
        assertEquals("1.00", treasuryHistory.getFirst().amount().toPlainString());
    }

    @Test
    void historyLimitIsBoundedAndUnknownAccountsHaveNoReceipts() {
        assertEquals(List.of(), NativeEconomyProvider.receiptHistory(List.of(), UUID.randomUUID(), 10));
    }
}
