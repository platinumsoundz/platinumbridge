package com.platinum.core.survival;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class EventDirectorStoreTest {
    private static final long MINUTE = 60_000L;
    @TempDir Path temporary;

    private EventDirectorService.Plan plan(UUID id) {
        return new EventDirectorService.Plan(id, EventDirectorService.Kind.SUPPLY_DROP,
                new EventDirectorService.Region(UUID.randomUUID(), 0, 60, 0, 15, 75, 15),
                2, 10L * MINUTE, MINUTE, 5L * MINUTE, MINUTE);
    }


    @Test
    void rejectsSymlinkedPrimaryAndBackupPaths() throws Exception {
        EventDirectorService original = new EventDirectorService();
        UUID eventId = UUID.randomUUID();
        original.schedule(plan(eventId));
        EventDirectorStore store = new EventDirectorStore(temporary);
        store.save(original);
        original.cancel(eventId);
        store.save(original);

        Path directory = temporary.resolve("events");
        Path primary = directory.resolve("director.yml");
        Path backup = directory.resolve("director.yml.bak");
        Path outside = temporary.resolve("outside-director.yml");
        Files.copy(primary, outside);

        try {
            Files.delete(primary);
            Files.createSymbolicLink(primary, outside);
        } catch (UnsupportedOperationException | SecurityException | java.io.IOException unsupported) {
            Assumptions.assumeTrue(false, "Symbolic links are not supported in this test environment.");
            return;
        }

        EventDirectorService recovered = new EventDirectorService();
        assertTrue(store.loadInto(recovered));
        assertEquals(EventDirectorService.Status.SCHEDULED, recovered.get(eventId).status());

        Files.delete(primary);
        Files.delete(backup);
        Files.createSymbolicLink(backup, outside);
        assertThrows(java.io.IOException.class, () -> store.loadInto(new EventDirectorService()));
    }

    @Test
    void rejectsSymlinkedEventDirectory() throws Exception {
        Path real = temporary.resolve("real-events");
        Files.createDirectory(real);
        Path linked = temporary.resolve("events");
        try {
            Files.createSymbolicLink(linked, real.getFileName());
        } catch (UnsupportedOperationException | SecurityException | java.io.IOException unsupported) {
            Assumptions.assumeTrue(false, "Symbolic links are not supported in this test environment.");
            return;
        }
        assertThrows(java.io.IOException.class, () -> new EventDirectorStore(temporary)
                .loadInto(new EventDirectorService()));
        assertFalse(Files.exists(real.resolve("director.yml")));
    }

    @Test
    void rejectsSymlinkedBackupTemporaryPathWithoutTouchingOutsideTarget() throws Exception {
        EventDirectorService original = new EventDirectorService();
        original.schedule(plan(UUID.randomUUID()));
        EventDirectorStore store = new EventDirectorStore(temporary);
        store.save(original);

        Path backupTemporary = temporary.resolve("events").resolve("director.yml.bak.tmp");
        Path outside = temporary.resolve("outside-event-backup.yml");
        Files.writeString(outside, "outside data must remain unchanged");
        try {
            Files.createSymbolicLink(backupTemporary, outside);
        } catch (UnsupportedOperationException | SecurityException | java.io.IOException unsupported) {
            Assumptions.assumeTrue(false, "Symbolic links are not supported in this test environment.");
            return;
        }

        assertThrows(java.io.IOException.class, () -> store.save(original));
        assertEquals("outside data must remain unchanged", Files.readString(outside));
        assertTrue(Files.exists(temporary.resolve("events").resolve("director.yml")));
    }

    @Test
    void roundTripsPausedEventAndContributionHistory() throws Exception {
        EventDirectorService original = new EventDirectorService();
        UUID eventId = UUID.randomUUID();
        UUID playerId = UUID.randomUUID();
        original.schedule(plan(eventId));
        original.startNow(eventId, 10L * MINUTE);
        original.tick(11L * MINUTE);
        assertTrue(original.recordContribution(eventId, playerId, "supply.secure", 15.0D, 12L * MINUTE));
        assertTrue(original.pause(eventId, 13L * MINUTE));
        EventDirectorStore store = new EventDirectorStore(temporary);
        store.save(original);

        EventDirectorService restored = new EventDirectorService();
        assertTrue(store.loadInto(restored));
        EventDirectorService.Snapshot snapshot = restored.get(eventId);
        assertEquals(EventDirectorService.Status.PAUSED, snapshot.status());
        assertEquals(15.0D, snapshot.totalContribution(), 0.000001D);
        assertEquals(1, snapshot.participants());
        assertTrue(restored.resume(eventId, 20L * MINUTE));
        assertEquals(EventDirectorService.Status.ACTIVE, restored.get(eventId).status());
    }

    @Test
    void invalidPrimaryRecoversLastValidatedBackup() throws Exception {
        EventDirectorService original = new EventDirectorService();
        UUID eventId = UUID.randomUUID();
        original.schedule(plan(eventId));
        EventDirectorStore store = new EventDirectorStore(temporary);
        store.save(original);
        original.cancel(eventId);
        store.save(original);
        Path primary = temporary.resolve("events").resolve("director.yml");
        Files.writeString(primary, "schema: [broken");

        EventDirectorService restored = new EventDirectorService();
        assertTrue(store.loadInto(restored));
        assertEquals(EventDirectorService.Status.SCHEDULED, restored.get(eventId).status());
        store.save(restored);
        try (var files = Files.list(primary.getParent())) {
            assertTrue(files.anyMatch(path -> path.getFileName().toString()
                    .startsWith("director.yml.corrupt-")));
        }
    }

    @Test
    void emptyStoreDoesNotCreatePhantomEvents() throws Exception {
        EventDirectorService restored = new EventDirectorService();
        EventDirectorStore store = new EventDirectorStore(temporary);
        assertFalse(store.loadInto(restored));
        assertTrue(restored.snapshots().isEmpty());
    }
}
