package com.platinum.core.platform;

import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ClientPlatformServiceTest {

    @Test
    void unknownIsSafeDefaultWhenNoProviderExists() {
        ClientPlatformService service = new ClientPlatformService();
        assertEquals(ClientPlatform.UNKNOWN, service.resolve(UUID.randomUUID()));
    }

    @Test
    void resolvesPlatformThroughOptionalProvider() {
        ClientPlatformService service = new ClientPlatformService();
        service.registerProvider(new PlatformIdentityProvider() {
            @Override
            public String providerId() {
                return "test-provider";
            }

            @Override
            public Optional<ClientPlatform> resolve(UUID playerId) {
                return Optional.of(ClientPlatform.BEDROCK);
            }
        });

        assertEquals(ClientPlatform.BEDROCK, service.resolve(UUID.randomUUID()));
    }

    @Test
    void isolatesFailingProvider() {
        ClientPlatformService service = new ClientPlatformService();
        service.registerProvider(new PlatformIdentityProvider() {
            @Override
            public String providerId() {
                return "broken";
            }

            @Override
            public Optional<ClientPlatform> resolve(UUID playerId) {
                throw new IllegalStateException("provider unavailable");
            }
        });

        assertEquals(ClientPlatform.UNKNOWN, service.resolve(UUID.randomUUID()));
    }
}
