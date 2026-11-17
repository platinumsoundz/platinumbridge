package com.platinum.core.economy;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class EconomyJournalReconciliationTest {

    private static final UUID ACCOUNT_A = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID ACCOUNT_B = UUID.fromString("00000000-0000-0000-0000-000000000002");
    private static final UUID ACCOUNT_FEE = UUID.fromString("00000000-0000-0000-0000-000000000003");

    @Test
    void expectedBalancesUseTheLastJournalTransitionForEachAccount() {
        List<EconomyJournal.Entry> entries = List.of(
                deposit("a1", ACCOUNT_A, "0.00", "10.00"),
                EconomyJournal.Entry.transfer("t1", money("4.00"), List.of(
                        new EconomyJournal.AccountChange(ACCOUNT_A, money("10.00"), money("6.00")),
                        new EconomyJournal.AccountChange(ACCOUNT_B, money("0.00"), money("3.00")),
                        new EconomyJournal.AccountChange(ACCOUNT_FEE, money("0.00"), money("1.00")))),
                deposit("b2", ACCOUNT_B, "3.00", "8.00"));

        Map<UUID, BigDecimal> expected = EconomyJournalReconciliation.expectedFinalBalances(entries);

        assertEquals(money("6.00"), expected.get(ACCOUNT_A));
        assertEquals(money("8.00"), expected.get(ACCOUNT_B));
        assertEquals(money("1.00"), expected.get(ACCOUNT_FEE));
        assertEquals(3, expected.size());
    }

    @Test
    void acceptsSnapshotBalancesThatMatchFinalJournalValues() {
        List<EconomyJournal.Entry> entries = List.of(
                deposit("a1", ACCOUNT_A, "0.00", "10.00"),
                deposit("a2", ACCOUNT_A, "10.00", "12.50"));

        assertDoesNotThrow(() -> EconomyJournalReconciliation.validateFinalBalances(
                entries, id -> id.equals(ACCOUNT_A) ? money("12.5") : BigDecimal.ZERO));
    }

    @Test
    void rejectsSnapshotThatContainsOnlyAnEarlierJournalBalance() {
        List<EconomyJournal.Entry> entries = List.of(
                deposit("a1", ACCOUNT_A, "0.00", "10.00"),
                deposit("a2", ACCOUNT_A, "10.00", "12.50"));

        assertThrows(IOException.class, () -> EconomyJournalReconciliation.validateFinalBalances(
                entries, id -> money("10.00")));
    }

    @Test
    void validatesEveryAccountInAnAtomicTransfer() {
        List<EconomyJournal.Entry> entries = List.of(
                EconomyJournal.Entry.transfer("t1", money("5.00"), List.of(
                        new EconomyJournal.AccountChange(ACCOUNT_A, money("10.00"), money("5.00")),
                        new EconomyJournal.AccountChange(ACCOUNT_B, money("1.00"), money("5.00")))));

        assertThrows(IOException.class, () -> EconomyJournalReconciliation.validateFinalBalances(
                entries, id -> id.equals(ACCOUNT_A) ? money("5.00") : money("4.99")));
    }

    @Test
    void rejectsMissingSnapshotBalanceForJournalTouchedAccount() {
        List<EconomyJournal.Entry> entries = List.of(deposit("a1", ACCOUNT_A, "0.00", "1.00"));

        assertThrows(IOException.class, () -> EconomyJournalReconciliation.validateFinalBalances(
                entries, id -> BigDecimal.ZERO));
    }

    @Test
    void emptyJournalRequiresNoBalanceLookups() {
        assertDoesNotThrow(() -> EconomyJournalReconciliation.validateFinalBalances(
                List.of(), id -> fail("No account should be queried for an empty journal.")));
    }

    private static EconomyJournal.Entry deposit(String id, UUID account, String before, String after) {
        BigDecimal start = money(before);
        BigDecimal finish = money(after);
        return new EconomyJournal.Entry(id, account, finish.subtract(start), true, start, finish);
    }

    private static BigDecimal money(String value) {
        return new BigDecimal(value);
    }

    @Test
    void rejectsNonContiguousTransitionsEvenWhenTheFinalBalanceCouldMatch() {
        List<EconomyJournal.Entry> entries = List.of(
                deposit("first", ACCOUNT_A, "0.00", "1.00"),
                deposit("second", ACCOUNT_A, "0.00", "1.00"));

        assertThrows(IOException.class,
                () -> EconomyJournalReconciliation.validateTransitionChain(entries));
    }

    @Test
    void validatesContinuousTransitionsAcrossAllAccountsInTransfers() {
        List<EconomyJournal.Entry> entries = List.of(
                deposit("a1", ACCOUNT_A, "0.00", "10.00"),
                EconomyJournal.Entry.transfer("t1", money("4.00"), List.of(
                        new EconomyJournal.AccountChange(ACCOUNT_A, money("10.00"), money("6.00")),
                        new EconomyJournal.AccountChange(ACCOUNT_B, money("0.00"), money("3.00")),
                        new EconomyJournal.AccountChange(ACCOUNT_FEE, money("0.00"), money("1.00")))),
                deposit("b2", ACCOUNT_B, "3.00", "8.00"));

        assertDoesNotThrow(() -> EconomyJournalReconciliation.validateTransitionChain(entries));
    }


    @Test
    void acceptsNonZeroOpeningBalanceForFirstObservedJournalTransition() {
        List<EconomyJournal.Entry> entries = List.of(
                deposit("legacy-opening", ACCOUNT_A, "42.00", "43.00"),
                deposit("next", ACCOUNT_A, "43.00", "44.00"));

        assertDoesNotThrow(() -> EconomyJournalReconciliation.validateTransitionChain(entries));
    }

}
