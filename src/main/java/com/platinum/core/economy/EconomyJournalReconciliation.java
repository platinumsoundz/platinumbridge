package com.platinum.core.economy;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;

/**
 * Verifies that journal transitions form one continuous balance history per
 * account and that the persisted snapshot agrees with each account's final
 * durable journal balance.
 */
final class EconomyJournalReconciliation {
    private EconomyJournalReconciliation() { }

    static Map<UUID, BigDecimal> expectedFinalBalances(List<EconomyJournal.Entry> entries) {
        Objects.requireNonNull(entries, "entries");
        Map<UUID, BigDecimal> expected = new LinkedHashMap<>();
        for (EconomyJournal.Entry entry : entries) {
            if (entry.changes().isEmpty()) {
                expected.put(entry.accountId(), entry.balanceAfter());
            } else {
                for (EconomyJournal.AccountChange change : entry.changes()) {
                    expected.put(change.accountId(), change.balanceAfter());
                }
            }
        }
        return Map.copyOf(expected);
    }

    static void validateTransitionChain(List<EconomyJournal.Entry> entries) throws IOException {
        Objects.requireNonNull(entries, "entries");
        Map<UUID, BigDecimal> previousBalances = new LinkedHashMap<>();
        for (EconomyJournal.Entry entry : entries) {
            if (entry.changes().isEmpty()) {
                validateTransition(previousBalances, entry.accountId(),
                        entry.balanceBefore(), entry.balanceAfter());
            } else {
                for (EconomyJournal.AccountChange change : entry.changes()) {
                    validateTransition(previousBalances, change.accountId(),
                            change.balanceBefore(), change.balanceAfter());
                }
            }
        }
    }

    private static void validateTransition(Map<UUID, BigDecimal> previousBalances, UUID accountId,
                                           BigDecimal before, BigDecimal after) throws IOException {
        BigDecimal previous = previousBalances.get(accountId);
        if (previous != null && previous.compareTo(before) != 0) {
            throw new IOException("Economy journal balance transitions are not contiguous for account "
                    + accountId + "; refusing to replay an ambiguous history.");
        }
        previousBalances.put(accountId, after);
    }

    static void validateFinalBalances(List<EconomyJournal.Entry> entries,
                                      Function<UUID, BigDecimal> balanceLookup) throws IOException {
        Objects.requireNonNull(balanceLookup, "balanceLookup");
        for (Map.Entry<UUID, BigDecimal> expected : expectedFinalBalances(entries).entrySet()) {
            BigDecimal actual;
            try {
                actual = Objects.requireNonNull(balanceLookup.apply(expected.getKey()), "snapshot balance");
            } catch (RuntimeException invalid) {
                throw new IOException("Could not read snapshot balance for journal account "
                        + expected.getKey() + ".", invalid);
            }
            if (actual.compareTo(expected.getValue()) != 0) {
                throw new IOException("Economy snapshot balance conflicts with the final journal balance for account "
                        + expected.getKey() + "; refusing to guess a balance.");
            }
        }
    }
}
