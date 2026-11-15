package com.platinum.core.profile;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class OwnerIdentityServiceTest {
    @TempDir Path temporaryDirectory;

    private OwnerIdentityService service() {
        return new OwnerIdentityService(temporaryDirectory, Logger.getLogger("owner-test"));
    }

    private void profile(UUID id, long firstJoinedAt) throws Exception {
        Path directory = temporaryDirectory.resolve("profiles");
        Files.createDirectories(directory);
        Files.writeString(directory.resolve(id + ".yml"), """
                schema-version: 10
                player-uuid: %s
                lifecycle:
                  created-at: %d
                  first-joined-at: %d
                  last-joined-at: %d
                """.formatted(id, firstJoinedAt, firstJoinedAt, firstJoinedAt));
    }

    @Test
    void discoversEarliestValidatedFirstJoinAndPersistsIt() throws Exception {
        UUID later = UUID.fromString("ffffffff-ffff-4fff-8fff-ffffffffffff");
        UUID earlier = UUID.fromString("aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa");
        profile(later, 2000L);
        profile(earlier, 1000L);

        assertEquals(earlier, service().resolve("").orElseThrow());
        assertEquals(earlier, service().resolve(null).orElseThrow());
        assertTrue(Files.isRegularFile(temporaryDirectory.resolve("owner-identity.yml")));
    }

    @Test
    void explicitConfiguredUuidOverridesDiscoveryAndPersistence() throws Exception {
        UUID discovered = UUID.randomUUID();
        UUID configured = UUID.randomUUID();
        profile(discovered, 1000L);

        assertEquals(configured, service().resolve(configured.toString()).orElseThrow());
        assertEquals(configured, service().resolve("").orElseThrow());
    }

    @Test
    void missingOrInvalidHistoryDoesNotClaimTheFirstJoiningPlayer() throws Exception {
        UUID noTimestamp = UUID.randomUUID();
        profile(noTimestamp, 0L);
        assertTrue(service().resolve("").isEmpty());
        assertFalse(Files.exists(temporaryDirectory.resolve("owner-identity.yml")));
    }

    @Test
    void equalTimestampsUseStableUuidOrdering() throws Exception {
        UUID second = UUID.fromString("bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb");
        UUID first = UUID.fromString("aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa");
        profile(second, 1000L);
        profile(first, 1000L);
        assertEquals(first, service().resolve("").orElseThrow());
    }

    @Test
    void mismatchedProfileUuidIsIgnored() throws Exception {
        Path directory = temporaryDirectory.resolve("profiles");
        Files.createDirectories(directory);
        UUID filenameId = UUID.randomUUID();
        Files.writeString(directory.resolve(filenameId + ".yml"), """
                schema-version: 10
                player-uuid: %s
                lifecycle:
                  created-at: 1000
                  first-joined-at: 1000
                  last-joined-at: 1000
                """.formatted(UUID.randomUUID()));
        assertTrue(service().resolve("").isEmpty());
    }

    @Test
    void firstSavedProfileCanBeDiscoveredAfterAnEmptyStartupCheck() throws Exception {
        assertTrue(service().resolve("").isEmpty());

        UUID firstSavedPlayer = UUID.fromString("12345678-1234-4234-8234-123456789abc");
        profile(firstSavedPlayer, 3000L);

        assertEquals(firstSavedPlayer, service().resolve("").orElseThrow());
        assertEquals(firstSavedPlayer, service().resolve(null).orElseThrow());
    }

    @Test
    void symlinkedPersistedOwnerIdentityFailsClosedWithoutTouchingItsTarget() throws Exception {
        Path outside = temporaryDirectory.resolve("outside.yml");
        Path identity = temporaryDirectory.resolve("owner-identity.yml");
        String original = "owner-uuid: 00000000-0000-4000-8000-000000000001\\n";
        Files.writeString(outside, original);
        try {
            Files.createSymbolicLink(identity, outside.getFileName());
        } catch (UnsupportedOperationException | SecurityException | java.io.IOException unsupported) {
            org.junit.jupiter.api.Assumptions.assumeTrue(false,
                    "Symbolic links are not supported in this test environment.");
            return;
        }

        assertThrows(java.io.IOException.class, () -> service().resolve(""));
        assertEquals(original, Files.readString(outside));
    }

}
