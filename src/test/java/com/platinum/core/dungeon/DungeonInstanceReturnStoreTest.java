package com.platinum.core.dungeon;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class DungeonInstanceReturnStoreTest {
    @TempDir Path temporary;

    private DungeonInstanceReturnStore.ReturnPoint point(UUID player) {
        return new DungeonInstanceReturnStore.ReturnPoint(player,
                "dungeon-0123456789abcdef0123456789abcdef", "lease-12345678",
                UUID.fromString("aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee"),
                "world", 12.5D, 64.0D, -42.25D, 90.0F, 12.0F);
    }

    @Test
    void roundTripsPreciseReturnPointAndSurvivesStoreReopen() throws IOException {
        UUID player = UUID.randomUUID();
        var first = new DungeonInstanceReturnStore(temporary);
        first.put(point(player));

        var reopened = new DungeonInstanceReturnStore(temporary);
        var loaded = reopened.load();
        assertEquals(1, loaded.size());
        assertEquals(point(player), loaded.get(0));
    }

    @Test
    void removeIsIdempotentAndPersists() throws IOException {
        UUID player = UUID.randomUUID();
        var store = new DungeonInstanceReturnStore(temporary);
        store.put(point(player));
        assertTrue(store.remove(player));
        assertFalse(store.remove(player));
        assertTrue(new DungeonInstanceReturnStore(temporary).load().isEmpty());
    }

    @Test
    void rejectsManagedWorldsInvalidCoordinatesAndMalformedRunIds() {
        var store = new DungeonInstanceReturnStore(temporary);
        var valid = point(UUID.randomUUID());
        var managed = new DungeonInstanceReturnStore.ReturnPoint(valid.playerId(), valid.runId(),
                valid.leaseId(), valid.worldId(), "pb-dungeon-owned", valid.x(), valid.y(),
                valid.z(), valid.yaw(), valid.pitch());
        assertThrows(IOException.class, () -> store.put(managed));
        var managedUppercase = new DungeonInstanceReturnStore.ReturnPoint(valid.playerId(), valid.runId(),
                valid.leaseId(), valid.worldId(), "PB-DUNGEON-owned", valid.x(), valid.y(),
                valid.z(), valid.yaw(), valid.pitch());
        assertThrows(IOException.class, () -> store.put(managedUppercase));
        var invalidCoordinates = new DungeonInstanceReturnStore.ReturnPoint(valid.playerId(),
                valid.runId(), valid.leaseId(), valid.worldId(), valid.worldName(),
                Double.NaN, valid.y(), valid.z(), valid.yaw(), valid.pitch());
        assertThrows(IOException.class, () -> store.put(invalidCoordinates));
        var invalidRun = new DungeonInstanceReturnStore.ReturnPoint(valid.playerId(),
                "dungeon-invalid", valid.leaseId(), valid.worldId(), valid.worldName(),
                valid.x(), valid.y(), valid.z(), valid.yaw(), valid.pitch());
        assertThrows(IOException.class, () -> store.put(invalidRun));
    }

    @Test
    void corruptPrimaryRecoversFromVerifiedBackup() throws IOException {
        UUID firstPlayer = UUID.randomUUID();
        UUID secondPlayer = UUID.randomUUID();
        var store = new DungeonInstanceReturnStore(temporary);
        store.put(point(firstPlayer));
        store.put(point(secondPlayer));
        Path primary = temporary.resolve("dungeons").resolve("return-points.yml");
        Path backup = temporary.resolve("dungeons").resolve("return-points.yml.bak");
        String verifiedBackup = Files.readString(backup);
        Files.writeString(primary, "schema: [broken");
        var recovered = new DungeonInstanceReturnStore(temporary).load();
        assertEquals(1, recovered.size());
        assertEquals(firstPlayer, recovered.get(0).playerId());
        assertEquals(verifiedBackup, Files.readString(primary));
        assertEquals(verifiedBackup, Files.readString(backup));
        try (var files = Files.list(primary.getParent())) {
            assertTrue(files.anyMatch(path -> path.getFileName().toString()
                    .startsWith("return-points.yml.corrupt-")));
        }
        assertEquals(1, new DungeonInstanceReturnStore(temporary).load().size(),
                "the verified backup should repair the primary store for subsequent boots");
    }


    @Test
    void refusesBackupOnlySaveUntilLoadRepairsPrimary() throws Exception {
        UUID firstPlayer = UUID.randomUUID();
        UUID secondPlayer = UUID.randomUUID();
        var writer = new DungeonInstanceReturnStore(temporary);
        writer.put(point(firstPlayer));
        writer.put(point(UUID.randomUUID()));
        Path primary = temporary.resolve("dungeons/return-points.yml");
        Path backup = temporary.resolve("dungeons/return-points.yml.bak");
        String originalBackup = Files.readString(backup);
        Files.delete(primary);

        var recovery = new DungeonInstanceReturnStore(temporary);
        assertThrows(IOException.class, () -> recovery.put(point(secondPlayer)));
        assertEquals(originalBackup, Files.readString(backup));
        assertFalse(Files.exists(primary));

        assertEquals(1, recovery.load().size());
        recovery.put(point(secondPlayer));
        assertEquals(2, new DungeonInstanceReturnStore(temporary).load().size());
    }

    @Test
    void refusesRecordsBeyondBoundedCapacity() throws IOException {
        var store = new DungeonInstanceReturnStore(temporary);
        for (int index = 0; index < DungeonInstanceReturnStore.MAXIMUM_RECORDS; index++) {
            store.put(point(UUID.randomUUID()));
        }
        assertThrows(IOException.class, () -> store.put(point(UUID.randomUUID())));
        assertEquals(DungeonInstanceReturnStore.MAXIMUM_RECORDS, store.snapshots().size());
    }
}
