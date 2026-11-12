package com.platinum.core.ui;

import java.util.Collection;
import java.util.Comparator;
import java.util.Optional;

/** Pure selection rules for owner-scoped transient UI requests. */
public final class UIRequestRules {

    private UIRequestRules() { }

    public record Request(String ownerId, String text, String subtitle,
                          int priority, long expiresAtNanos, long createdAtNanos) { }

    /**
     * Selects the highest-priority live request. Newer requests win equal
     * priorities; owner ID is a stable final tie-break when timestamps match.
     */
    public static Optional<Request> select(Collection<Request> requests, long nowNanos) {
        if (requests == null || requests.isEmpty()) return Optional.empty();
        return requests.stream()
                .filter(request -> request != null && request.expiresAtNanos() > nowNanos)
                .max(Comparator.comparingInt(Request::priority)
                        .thenComparingLong(Request::createdAtNanos)
                        .thenComparing(Request::ownerId));
    }
}
