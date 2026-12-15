package com.platinum.core.setup;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ServerSetupOwnerIdentityTest {
    private static final UUID OWNER = UUID.fromString("8d5c8f7a-3b4e-4a2f-9c1d-6e7f8a9b0c1d");

    @Test
    void exactConfiguredUuidMatches() {
        assertTrue(ServerSetupOwnerIdentity.matchesConfiguredOwner(OWNER, OWNER.toString()));
        assertTrue(ServerSetupOwnerIdentity.matchesConfiguredOwner(OWNER, "  " + OWNER + "  "));
    }

    @Test
    void differentPlayerDoesNotMatch() {
        assertFalse(ServerSetupOwnerIdentity.matchesConfiguredOwner(
                UUID.fromString("aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa"), OWNER.toString()));
    }

    @Test
    void missingOrMalformedOwnerConfigurationFailsClosed() {
        assertFalse(ServerSetupOwnerIdentity.matchesConfiguredOwner(OWNER, null));
        assertFalse(ServerSetupOwnerIdentity.matchesConfiguredOwner(OWNER, ""));
        assertFalse(ServerSetupOwnerIdentity.matchesConfiguredOwner(OWNER, "not-a-uuid"));
    }

    @Test
    void nullAuthenticatedIdentityIsRejected() {
        assertThrows(NullPointerException.class,
                () -> ServerSetupOwnerIdentity.matchesConfiguredOwner(null, OWNER.toString()));
    }
}
