package com.platinum.core.trade.escrow;

/**
 * Lifecycle of one durable player-trade escrow.
 *
 * <p>Standalone PlatinumBridge model: pure Java, no Bukkit/Paper types and
 * no 5 Sleeves coupling. Trading stays disabled for public use until this
 * escrow plus restart recovery pass acceptance in the full tree.
 */
public enum TradeEscrowState {
    /** Escrow persisted, offers may change, nobody has been delivered to. */
    OPEN,
    /** Commit intent journalled; delivery to either side may have happened. */
    COMMITTING,
    /** Both deliveries recorded. Terminal. */
    COMMITTED,
    /** Return intent journalled; return to either owner may have happened. */
    RETURNING,
    /** Both returns recorded. Terminal. */
    RETURNED,
    /**
     * Ambiguous crash outcome. Terminal for automation: a human reviews it.
     * Automatic replay or blind return from here could duplicate items.
     */
    REVIEW_REQUIRED
}
