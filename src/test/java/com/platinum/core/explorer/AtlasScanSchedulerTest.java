package com.platinum.core.explorer;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import java.util.logging.Logger;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

class AtlasScanSchedulerTest {
    private final Logger logger = Logger.getLogger("atlas-scheduler-test");

    @Test
    void processesOnlyLoadedSnapshotWithinPerTickAndRunBudgets() {
        List<Integer> inspected = new ArrayList<>();
        AtlasScanScheduler<Integer> scheduler = new AtlasScanScheduler<>(
                () -> IntStream.range(0, 10).boxed().toList(),
                chunk -> true,
                inspected::add,
                new AtlasScanBudget(4, 2, 250, 0),
                () -> 0L, logger);

        assertEquals(2, scheduler.tick());
        assertEquals(2, scheduler.processedThisRun());
        assertEquals(2, scheduler.tick());
        assertEquals(List.of(0, 1, 2, 3), inspected);
        assertEquals(0, scheduler.processedThisRun());
    }

    @Test
    void roundRobinCursorEventuallyVisitsBeyondFirstRunBudget() {
        List<Integer> inspected = new ArrayList<>();
        AtlasScanScheduler<Integer> scheduler = new AtlasScanScheduler<>(
                () -> IntStream.range(0, 10).boxed().toList(),
                chunk -> true, inspected::add,
                new AtlasScanBudget(4, 2, 250, 0), () -> 0L, logger);

        for (int tick = 0; tick < 5; tick++) scheduler.tick();

        assertEquals(IntStream.range(0, 10).boxed().toList(), inspected);
    }

    @Test
    void protectionFailureSkipsChunkAndDoesNotInspectIt() {
        List<Integer> inspected = new ArrayList<>();
        AtlasScanScheduler<Integer> scheduler = new AtlasScanScheduler<>(
                () -> List.of(1, 2, 3),
                chunk -> chunk != 2,
                inspected::add,
                new AtlasScanBudget(10, 10, 250, 0),
                () -> 0L, logger);

        scheduler.tick();
        assertEquals(List.of(1, 3), inspected);
    }

    @Test
    void pausesWithoutConsumingLoadedChunks() {
        List<Integer> inspected = new ArrayList<>();
        AtlasScanScheduler<Integer> scheduler = new AtlasScanScheduler<>(
                () -> List.of(1, 2),
                chunk -> true, inspected::add,
                new AtlasScanBudget(10, 2, 250, 0), () -> 0L, logger);
        scheduler.pause();
        assertEquals(0, scheduler.tick());
        assertTrue(inspected.isEmpty());
        scheduler.resume();
        assertEquals(2, scheduler.tick());
        assertEquals(List.of(1, 2), inspected);
    }

    @Test
    void isolatesInspectorFailureAndContinues() {
        List<Integer> inspected = new ArrayList<>();
        AtlasScanScheduler<Integer> scheduler = new AtlasScanScheduler<>(
                () -> List.of(1, 2, 3), chunk -> true,
                chunk -> { if (chunk == 2) throw new IllegalStateException(); inspected.add(chunk); },
                new AtlasScanBudget(10, 3, 250, 0), () -> 0L, logger);
        assertEquals(3, scheduler.tick());
        assertEquals(List.of(1, 3), inspected);
    }

    @Test
    void timeBudgetEndsRunAndAllowsCursorToContinueNextTick() {
        List<Integer> inspected = new ArrayList<>();
        AtomicLong clock = new AtomicLong();
        AtlasScanScheduler<Integer> scheduler = new AtlasScanScheduler<>(
                () -> List.of(1, 2, 3, 4), chunk -> true,
                chunk -> { inspected.add(chunk); clock.addAndGet(100_000_000L); },
                new AtlasScanBudget(10, 2, 150, 0), clock::get, logger);

        scheduler.tick();
        scheduler.tick();

        assertTrue(inspected.size() >= 2);
        assertNotEquals(inspected.get(0), inspected.get(inspected.size() - 1));
    }
}
