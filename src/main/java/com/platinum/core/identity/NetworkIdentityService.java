package com.platinum.core.identity;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Canonical local/network identity facade; it does not imply shared storage or proxy support. */
public final class NetworkIdentityService {
    private final ServerIdentityProvider provider;

    public NetworkIdentityService(ServerIdentityProvider provider) {
        this.provider = Objects.requireNonNull(provider, "provider");
        if (provider.serverIdentity() == null
                || provider.serverIdentity().kind() != IdentityKey.Kind.SERVER) {
            throw new IllegalArgumentException("Server identity provider must return a SERVER identity.");
        }
    }

    public IdentityKey serverIdentity() { return provider.serverIdentity(); }

    public IdentityKey playerIdentity(UUID playerId) {
        return IdentityKey.networkPlayer(serverIdentity().value(), Objects.requireNonNull(playerId, "playerId"));
    }

    public boolean proxyConnected() { return provider.proxyConnected(); }

    public Optional<NetworkStateTransport> stateTransport() {
        NetworkStateTransport transport=provider.stateTransport();
        return transport!=null&&transport.isReady()?Optional.of(transport):Optional.empty();
    }

    public Optional<NetworkTransactionAuthority> transactionAuthority() {
        NetworkTransactionAuthority authority=provider.transactionAuthority();
        return authority!=null&&authority.isAvailable()?Optional.of(authority):Optional.empty();
    }

    public boolean crossServerTransportAvailable() {
        return provider.durableTransportAvailable()&&stateTransport().isPresent();
    }

    public boolean crossServerTransactionsAvailable() {
        return crossServerTransportAvailable()&&transactionAuthority().isPresent();
    }
}
