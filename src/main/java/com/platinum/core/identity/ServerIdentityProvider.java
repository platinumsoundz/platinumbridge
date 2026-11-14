package com.platinum.core.identity;

/** Supplies a canonical server identity and reports whether a proxy route is active. */
public interface ServerIdentityProvider {
    IdentityKey serverIdentity();
    boolean proxyConnected();

    /** True only when a durable cross-server transport is configured and ready. */
    default boolean durableTransportAvailable() { return false; }
}
