package com.platinum.core.population;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class PopulationNpcDirectoryTest {
    @Test
    void requiresLoadBeforeReadsOrWrites() throws Exception {
        var directory = new PopulationNpcDirectory(repository(Files.createTempDirectory("population-directory")));
        assertFalse(directory.isLoaded());
        assertThrows(IllegalStateException.class, directory::size);
        assertThrows(IllegalStateException.class, () -> directory.register(identity()));
    }

    @Test
    void persistsBeforePublishingRegistrationAndUpdates() throws Exception {
        Path root = Files.createTempDirectory("population-directory");
        var directory = new PopulationNpcDirectory(repository(root));
        directory.load();
        var original = identity();
        directory.register(original);
        assertEquals(original, directory.find(original.npcId()).orElseThrow());

        var changed = new PopulationNpcIdentity(original.npcId(),
                PopulationNpcIdentity.Role.NEUTRAL, "travellers", "Wanderer",
                new PopulationNpcIdentity.Home("minecraft:overworld", 20, 65, 20));
        directory.update(changed);

        var reloaded = new PopulationNpcDirectory(repository(root));
        reloaded.load();
        assertEquals(changed, reloaded.find(original.npcId()).orElseThrow());
    }

    @Test
    void rejectsDuplicateIdentityAndRemovesPersistently() throws Exception {
        Path root = Files.createTempDirectory("population-directory");
        var directory = new PopulationNpcDirectory(repository(root));
        directory.load();
        var identity = identity();
        directory.register(identity);
        assertThrows(IllegalStateException.class, () -> directory.register(identity));
        assertTrue(directory.remove(identity.npcId()));
        assertFalse(directory.remove(identity.npcId()));

        var reloaded = new PopulationNpcDirectory(repository(root));
        reloaded.load();
        assertEquals(0, reloaded.size());
    }

    private static PopulationNpcRepository repository(Path root) {
        return new PopulationNpcRepository(root, Logger.getLogger("test"));
    }

    private static PopulationNpcIdentity identity() {
        return new PopulationNpcIdentity(UUID.randomUUID(), PopulationNpcIdentity.Role.FRIENDLY,
                "settlement/one", "Village Guide",
                new PopulationNpcIdentity.Home("minecraft:overworld", 0, 64, 0));
    }
}
