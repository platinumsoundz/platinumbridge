package com.platinum.core.adventure;

import java.util.Objects;

/** Pure validation for non-capture companion acquisition and in-game purchases. */
public final class CompanionAcquisitionRules {
    public enum Decision {
        ALLOW,
        SOURCE_NOT_ALLOWED,
        ALREADY_OWNED,
        ROSTER_FULL,
        MARKETPLACE_PRICE_UNSET,
        INSUFFICIENT_FUNDS,
        PAYMENT_NOT_CONFIRMED,
        INVALID_PAYMENT_STATE
    }

    private CompanionAcquisitionRules() { }

    public static Decision evaluate(CompanionCatalogueEntry entry,
                                    CompanionAcquisitionSource source,
                                    int ownedCount,
                                    boolean alreadyOwned,
                                    int maximumOwned,
                                    long availableCurrency,
                                    boolean paymentCommitted) {
        Objects.requireNonNull(entry, "entry");
        Objects.requireNonNull(source, "source");
        if (!entry.acquisitionSources().contains(source)) return Decision.SOURCE_NOT_ALLOWED;
        if (alreadyOwned) return Decision.ALREADY_OWNED;
        int safeLimit = Math.max(1, Math.min(CompanionRosterRules.MAX_OWNED, maximumOwned));
        if (ownedCount < 0 || ownedCount >= safeLimit) return Decision.ROSTER_FULL;
        if (source != CompanionAcquisitionSource.MARKETPLACE) {
            return paymentCommitted ? Decision.INVALID_PAYMENT_STATE : Decision.ALLOW;
        }
        if (!entry.marketplaceEnabled()) return Decision.MARKETPLACE_PRICE_UNSET;
        if (availableCurrency < entry.marketplacePrice()) return Decision.INSUFFICIENT_FUNDS;
        return paymentCommitted ? Decision.ALLOW : Decision.PAYMENT_NOT_CONFIRMED;
    }

    /** Wild creature capture/taming is not an approved companion acquisition source. */
    public static boolean mayAcquireByCreatureCapture() {
        return false;
    }
}
