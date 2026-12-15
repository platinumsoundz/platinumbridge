package com.platinum.core.shop;

import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.UUID;

/** Stable idempotency identity for one Auto-Sell Chest contents snapshot. */
final class AutoSellSaleIdentity {
    private AutoSellSaleIdentity() { }

    static String transactionId(String location, long sequence, String contentsFingerprint) {
        Objects.requireNonNull(location, "location");
        Objects.requireNonNull(contentsFingerprint, "contentsFingerprint");
        if (location.isBlank() || sequence < 0 || contentsFingerprint.isBlank()) {
            throw new IllegalArgumentException("A location, non-negative sequence and contents fingerprint are required.");
        }
        String identity = location + "|" + sequence + "|" + contentsFingerprint;
        return "auto-sell:" + UUID.nameUUIDFromBytes(identity.getBytes(StandardCharsets.UTF_8));
    }
}
