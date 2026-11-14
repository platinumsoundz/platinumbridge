package com.platinum.core.identity;

/** Supplies a canonical server identity and reports whether a proxy route is active. */
public interface ServerIdentityProvider {
    IdentityKey serverIdentity();
    boolean proxyConnected();
}
