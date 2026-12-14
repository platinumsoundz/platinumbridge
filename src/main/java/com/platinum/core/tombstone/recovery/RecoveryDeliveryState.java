package com.platinum.core.tombstone.recovery;

/**
 * Lifecycle of one tombstone recovery-mailbox delivery.
 *
 * <p>Standalone PlatinumBridge (Platinum Survival) model: no Bukkit/Paper
 * types, no inventory mutation and no 5 Sleeves coupling. The mailbox is the
 * safety boundary that must exist before death capture or item transfer is
 * wired (see docs/V1_TOMBSTONE_BATCH_PROGRESS_2026-11-13.md, open item 3).
 */
public enum RecoveryDeliveryState {
    /** Receipt persisted; items not yet handed to the owner. Safe to retry. */
    PENDING,
    /** Hand-off confirmed by the delivery adapter; awaiting owner acknowledgement. */
    DELIVERED,
    /** Owner acknowledged receipt. Terminal; never replay. */
    ACKNOWLEDGED,
    /**
     * Outcome is ambiguous (for example a crash between hand-off and its
     * confirmation). Terminal for automation: a human reviews it. Automatic
     * replay from this state could duplicate items, so it is never allowed.
     */
    REVIEW_REQUIRED
}
