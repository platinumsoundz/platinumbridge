package com.platinum.core.death;

import java.util.List;
import java.util.UUID;

/** Validation rules for durable tombstone claim intents. */
final class TombstoneClaimState {
    private TombstoneClaimState() { }

    static boolean isValid(boolean claimPending, UUID pendingActor, List<?> pendingItems, int maximumItems) {
        if (pendingItems == null || maximumItems < 1 || pendingItems.size() > maximumItems) return false;
        if (claimPending) return pendingActor != null && !pendingItems.isEmpty();
        return pendingActor == null && pendingItems.isEmpty();
    }
}
