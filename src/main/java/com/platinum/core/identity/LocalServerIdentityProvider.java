package com.platinum.core.identity;

import java.util.Objects;

/** Standalone fallback: a stable configured server ID with no proxy transport. */
public final class LocalServerIdentityProvider implements ServerIdentityProvider {
    private final IdentityKey serverIdentity;

    public LocalServerIdentityProvider(String serverId) {
        this.serverIdentity = IdentityKey.server(Objects.requireNonNull(serverId, "serverId"));
    }

    @Override public IdentityKey serverIdentity() { return serverIdentity; }
    @Override public boolean proxyConnected() { return false; }
}
