package com.platinum.core.transaction;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Typed idempotency key shared by reward, economy, profile and marketplace
 * workflows. Deterministic IDs must be derived from stable event identity,
 * never from a retry timestamp or random value.
 */
public record TransactionId(String namespace, String value) {

    private static final Pattern NAMESPACE = Pattern.compile("[a-z0-9][a-z0-9._-]{0,30}");
    private static final Pattern VALUE = Pattern.compile("[a-z0-9][a-z0-9._-]{0,95}");

    public TransactionId {
        namespace = canonical(namespace, NAMESPACE, "transaction namespace");
        value = canonical(value, VALUE, "transaction value");
    }

    public static TransactionId random(String namespace) {
        return new TransactionId(namespace, UUID.randomUUID().toString());
    }

    public static TransactionId deterministic(String namespace, String stableSeed) {
        String canonicalNamespace = canonical(namespace, NAMESPACE, "transaction namespace");
        Objects.requireNonNull(stableSeed, "stableSeed");
        if (stableSeed.isBlank() || stableSeed.length() > 2048) {
            throw new IllegalArgumentException("Stable transaction seed must contain 1-2048 characters.");
        }
        String seed = canonicalNamespace.length() + ":" + canonicalNamespace + ":" + stableSeed;
        String value = UUID.nameUUIDFromBytes(seed.getBytes(StandardCharsets.UTF_8)).toString();
        return new TransactionId(canonicalNamespace, value);
    }

    public static TransactionId parse(String encoded) {
        Objects.requireNonNull(encoded, "encoded");
        int separator = encoded.indexOf(':');
        if (separator <= 0 || separator != encoded.lastIndexOf(':') || separator == encoded.length() - 1) {
            throw new IllegalArgumentException("Transaction ID must use namespace:value format.");
        }
        return new TransactionId(encoded.substring(0, separator), encoded.substring(separator + 1));
    }

    /** A profile-statistic-safe claim marker for profile-local one-time rewards. */
    public String profileClaimKey() {
        return "tx." + namespace + "." + value;
    }

    @Override
    public String toString() {
        return namespace + ":" + value;
    }

    private static String canonical(String raw, Pattern pattern, String label) {
        if (raw == null) throw new IllegalArgumentException(label + " cannot be null.");
        String value = raw.trim().toLowerCase(Locale.ROOT);
        if (!pattern.matcher(value).matches()) {
            throw new IllegalArgumentException("Invalid " + label + ": " + raw);
        }
        return value;
    }
}
