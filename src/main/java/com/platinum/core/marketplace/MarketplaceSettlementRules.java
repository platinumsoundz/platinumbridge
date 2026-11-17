package com.platinum.core.marketplace;

/** Fail-closed decisions for marketplace settlements whose payment outcome must survive restart. */
public final class MarketplaceSettlementRules {
    public enum RecoveryDecision { PAYMENT_COMMITTED, PAYMENT_NOT_COMMITTED, MANUAL_REVIEW }

    private MarketplaceSettlementRules() { }

    public static boolean mayStartSettlement(boolean durableTransferReceipts) {
        return durableTransferReceipts;
    }

    public static RecoveryDecision recoveryDecision(boolean durableTransferReceipts,
                                                     boolean exactPaymentReceiptFound) {
        if (!durableTransferReceipts) return RecoveryDecision.MANUAL_REVIEW;
        return exactPaymentReceiptFound
                ? RecoveryDecision.PAYMENT_COMMITTED
                : RecoveryDecision.PAYMENT_NOT_COMMITTED;
    }
}
