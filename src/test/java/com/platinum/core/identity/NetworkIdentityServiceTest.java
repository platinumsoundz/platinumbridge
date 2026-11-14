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
    void proxyAndReadyDurableAdaptersAreRequiredBeforeSyncIsReportedAvailable() {
        NetworkStateTransport transport=new NetworkStateTransport() {
            @Override public boolean isReady(){return true;}
            @Override public boolean publish(NetworkStateEnvelope envelope){return true;}
            @Override public java.util.List<NetworkStateEnvelope> receive(int maximumMessages){return java.util.List.of();}
            @Override public boolean acknowledge(String messageId){return true;}
        };
        NetworkTransactionAuthority authority=new NetworkTransactionAuthority() {
            @Override public boolean isAvailable(){return true;}
            @Override public Reservation reserve(String id,String type,String payload){return new Reservation(Status.RESERVED,"authority");}
            @Override public boolean commit(String id){return true;}
            @Override public boolean abort(String id){return true;}
        };
        ServerIdentityProvider provider=new ServerIdentityProvider() {
            @Override public IdentityKey serverIdentity(){return IdentityKey.server("guild-east");}
            @Override public boolean proxyConnected(){return true;}
            @Override public boolean durableTransportAvailable(){return true;}
            @Override public NetworkStateTransport stateTransport(){return transport;}
            @Override public NetworkTransactionAuthority transactionAuthority(){return authority;}
        };
        var service=new NetworkIdentityService(provider);
        assertTrue(service.crossServerTransportAvailable());
        assertTrue(service.crossServerTransactionsAvailable());
        assertTrue(service.stateTransport().isPresent());
        assertTrue(service.transactionAuthority().isPresent());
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
