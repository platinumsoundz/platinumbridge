package com.platinum.core.population;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class PopulationNpcLifeRepositoryTest {
    @TempDir Path directory;

    @Test
    void persistsAndReloadsPendingAndReviewStates() throws Exception {
        PopulationNpcLifeRepository repository = new PopulationNpcLifeRepository(
                directory, Logger.getLogger("population-life-test"));
        UUID pendingId = UUID.randomUUID();
        UUID reviewId = UUID.randomUUID();
        long now = 1_800_000_000_000L;
        PopulationNpcLifeState pending = PopulationNpcLifeState.defeated(pendingId, now, 60_000L,
                "minecraft:overworld", 1, 64, 2, "Killed by Zombie");
        PopulationNpcLifeState review = PopulationNpcLifeState.defeated(reviewId, now, 60_000L,
                "minecraft:overworld", 3, 64, 4, "Unknown").requireReview(now + 120_000L);

        repository.saveAll(java.util.List.of(pending, review));
        Map<UUID, PopulationNpcLifeState> restored = repository.loadAll();

        assertEquals(pending, restored.get(pendingId));
        assertEquals(review, restored.get(reviewId));
    }
}
