package com.platinum.core.community;

/** Opt-in invitation expiry policy; zero expiry and legacy timestamps preserve current behaviour. */
public final class CommunityInviteExpiryRules {
    private CommunityInviteExpiryRules() { }

    public static boolean expired(long createdAtMillis, long nowMillis, long expirySeconds) {
        if (expirySeconds <= 0L || createdAtMillis <= 0L || nowMillis < createdAtMillis) return false;
        final long expiryMillis;
        try {
            expiryMillis = Math.multiplyExact(expirySeconds, 1_000L);
        } catch (ArithmeticException overflow) {
            return false;
        }
        return nowMillis - createdAtMillis >= expiryMillis;
    }
}
