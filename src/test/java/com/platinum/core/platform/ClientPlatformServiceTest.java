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
        service.registerProvider(provider("test-provider", ClientPlatform.BEDROCK));

        assertEquals(ClientPlatform.BEDROCK, service.resolve(UUID.randomUUID()));
    }

    @Test
    void isolatesRuntimeFailingProvider() {
        ClientPlatformService service = new ClientPlatformService();
        service.registerProvider(new PlatformIdentityProvider() {
            @Override
            public String providerId() { return "broken"; }

            @Override
            public Optional<ClientPlatform> resolve(UUID playerId) {
                throw new IllegalStateException("provider unavailable");
            }
        });

        assertEquals(ClientPlatform.UNKNOWN, service.resolve(UUID.randomUUID()));
    }

    @Test
    void isolatesLinkageFailingProviderAndContinuesToNextProvider() {
        ClientPlatformService service = new ClientPlatformService();
        service.registerProvider(new PlatformIdentityProvider() {
            @Override
            public String providerId() { return "missing-api"; }

            @Override
            public Optional<ClientPlatform> resolve(UUID playerId) {
                throw new NoClassDefFoundError("optional API is unavailable");
            }
        });
        service.registerProvider(provider("working", ClientPlatform.JAVA));

        assertEquals(ClientPlatform.JAVA, service.resolve(UUID.randomUUID()));
    }

    @Test
    void unknownAnswerDoesNotPreventLaterProviderFromIdentifyingPlayer() {
        ClientPlatformService service = new ClientPlatformService();
        service.registerProvider(provider("first", ClientPlatform.UNKNOWN));
        service.registerProvider(provider("second", ClientPlatform.BEDROCK));

        assertEquals(ClientPlatform.BEDROCK, service.resolve(UUID.randomUUID()));
    }

    @Test
    void providerIdsAreValidatedAndDuplicateChecksIgnoreCase() {
        ClientPlatformService service = new ClientPlatformService();
        service.registerProvider(provider("Geyser", ClientPlatform.BEDROCK));

        assertEquals(java.util.List.of("Geyser"), service.providerIds());
        assertThrows(IllegalArgumentException.class,
                () -> service.registerProvider(provider("GEYSER", ClientPlatform.BEDROCK)));
        assertThrows(IllegalArgumentException.class,
                () -> service.registerProvider(provider("bad provider", ClientPlatform.BEDROCK)));
    }

    private static PlatformIdentityProvider provider(String id, ClientPlatform platform) {
        return new PlatformIdentityProvider() {
            @Override
            public String providerId() { return id; }

            @Override
            public Optional<ClientPlatform> resolve(UUID playerId) {
                return Optional.of(platform);
            }
        };
    }
}
