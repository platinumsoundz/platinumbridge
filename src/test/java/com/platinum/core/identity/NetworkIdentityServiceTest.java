package com.platinum.core.identity;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class NetworkIdentityServiceTest {
    @Test
    void standaloneProviderCreatesStableServerScopedPlayerIdentities() {
        var service = new NetworkIdentityService(new LocalServerIdentityProvider("Guild-East"));
        UUID player = UUID.randomUUID();

        assertEquals("server:guild-east", service.serverIdentity().toString());
        assertEquals("network-player:guild-east/" + player,
                service.playerIdentity(player).toString());
        assertFalse(service.proxyConnected());
        assertFalse(service.crossServerTransportAvailable());
    }

    @Test
    void proxyPresenceAloneDoesNotClaimDurableCrossServerTransport() {
        ServerIdentityProvider proxyOnly = new ServerIdentityProvider() {
            @Override public IdentityKey serverIdentity() { return IdentityKey.server("proxy-lobby"); }
            @Override public boolean proxyConnected() { return true; }
        };
        var service = new NetworkIdentityService(proxyOnly);
        assertTrue(service.proxyConnected());
        assertFalse(service.crossServerTransportAvailable());
    }

    @Test
    void invalidServerIdsAndWrongIdentityKindsFailClosed() {
        assertThrows(IllegalArgumentException.class,
                () -> new LocalServerIdentityProvider("../proxy"));
        assertThrows(IllegalArgumentException.class,
                () -> new NetworkIdentityService(new ServerIdentityProvider() {
                    @Override public IdentityKey serverIdentity() { return IdentityKey.player(UUID.randomUUID()); }
                    @Override public boolean proxyConnected() { return true; }
                }));
    }
}
