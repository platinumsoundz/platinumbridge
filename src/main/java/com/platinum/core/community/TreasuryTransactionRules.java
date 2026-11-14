package com.platinum.core.community;

import com.platinum.core.economy.EconomyTransferResult;

/** Pure classification for durable settlement treasury transfer outcomes. */
public final class TreasuryTransactionRules {
    public enum Outcome { COMMITTED, FAILED, REVIEW_REQUIRED }

    private TreasuryTransactionRules() { }

    public static Outcome classify(EconomyTransferResult result) {
        if (result == null) return Outcome.REVIEW_REQUIRED;
        return switch (result.status()) {
            case SUCCESS -> Outcome.COMMITTED;
            case DUPLICATE_TRANSACTION -> Outcome.REVIEW_REQUIRED;
            case INVALID_AMOUNT, INVALID_ACCOUNT, INSUFFICIENT_FUNDS -> Outcome.FAILED;
            case NO_PROVIDER, PROVIDER_ERROR -> Outcome.REVIEW_REQUIRED;
        };
    }
}
