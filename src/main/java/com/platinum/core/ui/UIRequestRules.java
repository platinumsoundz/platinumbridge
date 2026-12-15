package com.platinum.core.ui;

import java.util.Collection;
import java.util.Comparator;
import java.util.Optional;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.List;

/** Pure selection rules for owner-scoped transient UI requests. */
public final class UIRequestRules {

    private UIRequestRules() { }

    public record Request(String ownerId, String text, String subtitle,
                          int priority, long expiresAtNanos, long createdAtNanos) { }

    /** Mutable owner-indexed request store used by the UI coordinator. */
    public static final class Registry {
        private final Map<String, Request> requests = new LinkedHashMap<>();

        public boolean put(Request request, int maxOwners) {
            if (request == null || request.ownerId() == null || request.ownerId().isBlank()
                    || maxOwners < 1) return false;
            if (!requests.containsKey(request.ownerId()) && requests.size() >= maxOwners) return false;
            requests.put(request.ownerId(), request);
            return true;
        }

        public boolean remove(String ownerId) {
            return ownerId != null && requests.remove(ownerId) != null;
        }

        public int removeExpired(long nowNanos) {
            int before = requests.size();
            requests.values().removeIf(request -> request.expiresAtNanos() <= nowNanos);
            return before - requests.size();
        }

        public Optional<Request> selected(long nowNanos) {
            return UIRequestRules.select(requests.values(), nowNanos);
        }

        public boolean isEmpty() { return requests.isEmpty(); }
        public int size() { return requests.size(); }
        public List<Request> snapshot() { return List.copyOf(requests.values()); }
    }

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
