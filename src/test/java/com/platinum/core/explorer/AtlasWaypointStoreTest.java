package com.platinum.core.explorer;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.Instant;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class AtlasWaypointStoreTest {
    @TempDir Path temporary;

    @Test
    void refusesUnexpectedYamlStructureWithoutOverwritingIt() throws Exception {
        Path directory = temporary.resolve("atlas");
        java.nio.file.Files.createDirectories(directory);
        Path file = directory.resolve("waypoints.yml");
        String original = "other-root: preserve-me\n";
        java.nio.file.Files.writeString(file, original);
        AtlasWaypointStore store = new AtlasWaypointStore(temporary, Logger.getLogger("AtlasWaypointStoreTest"));

        assertThrows(java.io.IOException.class, store::load);
        assertEquals(original, java.nio.file.Files.readString(file));
    }

    @Test
    void invalidWaypointLoadDoesNotExposePartialRecordsOrOverwriteSource() throws Exception {
        Path directory = temporary.resolve("atlas");
        java.nio.file.Files.createDirectories(directory);
        Path file = directory.resolve("waypoints.yml");
        String original = """
                waypoints:
                  000000:
                    world: world
                    profile: platinum
                    player: 00000000-0000-0000-0000-000000000001
                    name: valid
                    x: 1.0
                    y: 64.0
                    z: 2.0
                    yaw: 0.0
                    pitch: 0.0
                    created-at: 1970-01-01T00:00:00Z
                  000001:
                    world: world
                    profile: platinum
                    player: 00000000-0000-0000-0000-000000000002
                    name: missing-coordinate
                    y: 64.0
                    z: 2.0
                    yaw: 0.0
                    pitch: 0.0
                    created-at: 1970-01-01T00:00:00Z
                """;
        java.nio.file.Files.writeString(file, original);
        AtlasWaypointStore store = new AtlasWaypointStore(temporary, Logger.getLogger("AtlasWaypointStoreTest"));

        assertThrows(java.io.IOException.class, store::load);
        assertTrue(store.list("world", "platinum", UUID.fromString(
                "00000000-0000-0000-0000-000000000001")).isEmpty());
        assertEquals(original, java.nio.file.Files.readString(file));
    }


    @Test
    void rejectsOversizedWaypointHistoryWithoutSilentlyDroppingRecords() throws Exception {
        Path directory = temporary.resolve("atlas");
        java.nio.file.Files.createDirectories(directory);
        Path file = directory.resolve("waypoints.yml");
        org.bukkit.configuration.file.YamlConfiguration yaml =
                new org.bukkit.configuration.file.YamlConfiguration();
        for (int i = 0; i <= AtlasWaypointStore.MAXIMUM_TOTAL; i++) {
            yaml.set(String.format(java.util.Locale.ROOT, "waypoints.%06d", i), "overflow-marker");
        }
        yaml.save(file.toFile());
        String original = java.nio.file.Files.readString(file);
        AtlasWaypointStore store = new AtlasWaypointStore(temporary, Logger.getLogger("AtlasWaypointStoreTest"));

        assertThrows(java.io.IOException.class, store::load);
        assertEquals(original, java.nio.file.Files.readString(file));
        assertTrue(store.list("world", "platinum", UUID.randomUUID()).isEmpty());
    }


    @Test
    void recoversSemanticallyInvalidWaypointPrimaryFromValidatedBackup() throws Exception {
        UUID player = UUID.randomUUID();
        AtlasWaypointStore store = new AtlasWaypointStore(temporary, Logger.getLogger("AtlasWaypointStoreTest"));
        store.add(new AtlasWaypoint("world", "platinum", player, "first",
                1, 64, 2, 0, 0, Instant.EPOCH));
        store.add(new AtlasWaypoint("world", "platinum", player, "second",
                3, 64, 4, 0, 0, Instant.EPOCH));
        Path file = temporary.resolve("atlas/waypoints.yml");
        String damaged = """
                waypoints:
                  000000:
                    world: world
                    profile: platinum
                    player: %s
                    name: broken
                    x: not-a-number
                    y: 64.0
                    z: 2.0
                    yaw: 0.0
                    pitch: 0.0
                    created-at: 1970-01-01T00:00:00Z
                """.formatted(player);
        java.nio.file.Files.writeString(file, damaged);

        store.load();

        assertEquals(1, store.list("world", "platinum", player).size());
        assertEquals("first", store.list("world", "platinum", player).getFirst().name());
        store.add(new AtlasWaypoint("world", "platinum", player, "third",
                5, 64, 6, 0, 0, Instant.EPOCH));
        try (var files = java.nio.file.Files.list(file.getParent())) {
            Path archive = files.filter(candidate -> candidate.getFileName().toString()
                    .startsWith("waypoints.yml.corrupt-")).findFirst().orElseThrow();
            assertEquals(damaged, java.nio.file.Files.readString(archive));
        }
    }


    @Test
    void refusesToSaveOverBackupOnlyHistoryUntilItHasBeenLoaded() throws Exception {
        UUID player = UUID.randomUUID();
        AtlasWaypointStore first = new AtlasWaypointStore(temporary, Logger.getLogger("AtlasWaypointStoreTest"));
        first.add(new AtlasWaypoint("world", "platinum", player, "first",
                1, 64, 2, 0, 0, Instant.EPOCH));
        first.add(new AtlasWaypoint("world", "platinum", player, "second",
                3, 64, 4, 0, 0, Instant.EPOCH));
        Path primary = temporary.resolve("atlas/waypoints.yml");
        Path backup = temporary.resolve("atlas/waypoints.yml.bak");
        String originalBackup = java.nio.file.Files.readString(backup);
        java.nio.file.Files.delete(primary);

        AtlasWaypointStore notLoaded = new AtlasWaypointStore(temporary, Logger.getLogger("AtlasWaypointStoreTest"));
        assertThrows(java.io.IOException.class, () -> notLoaded.add(
                new AtlasWaypoint("world", "platinum", player, "third",
                        5, 64, 6, 0, 0, Instant.EPOCH)));
        assertEquals(originalBackup, java.nio.file.Files.readString(backup));
        assertFalse(java.nio.file.Files.exists(primary));
    }

    @Test
    void keepsWaypointsSeparateAcrossWorldsAndProfiles() throws Exception {
        UUID player = UUID.randomUUID();
        AtlasWaypointStore store = new AtlasWaypointStore(temporary, Logger.getLogger("AtlasWaypointStoreTest"));
        store.add(new AtlasWaypoint("platinum", "platinum", player, "home",
                1, 64, 2, 0, 0, Instant.EPOCH));

        assertEquals(1, store.list("platinum", "platinum", player).size());
        assertTrue(store.list("legacy", "legacy", player).isEmpty());
        assertTrue(store.list("platinum", "legacy", player).isEmpty());
    }

    @Test
    void persistsAndRemovesWaypoints() throws Exception {
        UUID player = UUID.randomUUID();
        AtlasWaypointStore first = new AtlasWaypointStore(temporary, Logger.getLogger("AtlasWaypointStoreTest"));
        first.add(new AtlasWaypoint("world", "platinum", player, "village",
                10, 70, -4, 90, 0, Instant.EPOCH));

        AtlasWaypointStore restarted = new AtlasWaypointStore(temporary, Logger.getLogger("AtlasWaypointStoreTest"));
        restarted.load();
        assertEquals("village", restarted.list("world", "platinum", player).get(0).name());
        assertTrue(restarted.remove("world", "platinum", player, "VILLAGE"));
        assertTrue(restarted.list("world", "platinum", player).isEmpty());
    }

    @Test
    void waypointLookupIsPlayerScopedAndCaseInsensitive() throws Exception {
        UUID owner = UUID.randomUUID();
        UUID other = UUID.randomUUID();
        AtlasWaypointStore store = new AtlasWaypointStore(temporary, Logger.getLogger("AtlasWaypointStoreTest"));
        store.add(new AtlasWaypoint("world", "platinum", owner, "home",
                1, 64, 2, 0, 0, Instant.EPOCH));

        assertTrue(store.find("WORLD", "PLATINUM", owner, "HOME").isPresent());
        assertTrue(store.find("world", "platinum", other, "home").isEmpty());
    }

    @Test
    void rejectsUnsafeNamesAndNonFiniteCoordinates() {
        assertThrows(IllegalArgumentException.class, () ->
                AtlasWaypoint.normalizeName("My Home"));
        assertThrows(IllegalArgumentException.class, () ->
                new AtlasWaypoint("world", "profile", UUID.randomUUID(), "home",
                        Double.NaN, 64, 0, 0, 0, Instant.EPOCH));
    }

    @Test
    void enforcesPerPlayerWorldLimit() throws Exception {
        UUID player = UUID.randomUUID();
        AtlasWaypointStore store = new AtlasWaypointStore(temporary, Logger.getLogger("AtlasWaypointStoreTest"));
        for (int i = 0; i < AtlasWaypointStore.MAXIMUM_PER_PLAYER_SCOPE; i++) {
            store.add(new AtlasWaypoint("world", "profile", player, "p" + i,
                    i, 64, 0, 0, 0, Instant.EPOCH));
        }
        assertThrows(IllegalStateException.class, () ->
                store.add(new AtlasWaypoint("world", "profile", player, "extra",
                        0, 64, 0, 0, 0, Instant.EPOCH)));
    }
    @Test
    void testScopeKeepsWaypointsOutOfLiveAndOtherTestSessions() throws Exception {
        UUID player = UUID.randomUUID();
        UUID sessionId = UUID.randomUUID();
        AtlasWaypointStore test = new AtlasWaypointStore(temporary,
                com.platinum.core.setup.TestModeStorageScope.test(sessionId),
                Logger.getLogger("AtlasWaypointStoreTest"));
        AtlasWaypointStore live = new AtlasWaypointStore(temporary,
                Logger.getLogger("AtlasWaypointStoreTest"));
        AtlasWaypointStore otherTest = new AtlasWaypointStore(temporary,
                com.platinum.core.setup.TestModeStorageScope.test(UUID.randomUUID()),
                Logger.getLogger("AtlasWaypointStoreTest"));

        test.add(new AtlasWaypoint("world", "profile", player, "test-home",
                1, 64, 2, 0, 0, Instant.EPOCH));

        assertEquals(1, test.list("world", "profile", player).size());
        assertTrue(live.list("world", "profile", player).isEmpty());
        assertTrue(otherTest.list("world", "profile", player).isEmpty());
        assertTrue(java.nio.file.Files.exists(temporary.resolve("test-" + sessionId)
                .resolve("atlas").resolve("waypoints.yml")));
    }
}
