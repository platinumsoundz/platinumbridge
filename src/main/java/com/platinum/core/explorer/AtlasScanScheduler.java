package com.platinum.core.explorer;

import java.util.List;
import java.util.Objects;
import java.util.function.LongSupplier;
import java.util.logging.Logger;

/**
 * Incremental, fail-closed scan coordinator. It consumes only snapshots supplied
 * by a loaded-chunk source and never asks the server to load or generate chunks.
 * A round-robin cursor prevents the first page of a large world being rescanned
 * forever when a per-run budget is reached.
 */
public final class AtlasScanScheduler<T> {
    private final LoadedChunkSource<T> source;
    private final DiscoveryProtection<T> protection;
    private final ChunkInspector<T> inspector;
    private final AtlasScanBudget budget;
    private final LongSupplier nanoClock;
    private final Logger logger;
    private int cursor;
    private int processedThisRun;
    private long runStartedNanos = -1L;
    private boolean paused;

    public AtlasScanScheduler(LoadedChunkSource<T> source,
                              DiscoveryProtection<T> protection,
                              ChunkInspector<T> inspector,
                              AtlasScanBudget budget,
                              LongSupplier nanoClock,
                              Logger logger) {
        this.source = Objects.requireNonNull(source, "source");
        this.protection = Objects.requireNonNull(protection, "protection");
        this.inspector = Objects.requireNonNull(inspector, "inspector");
        this.budget = Objects.requireNonNull(budget, "budget");
        this.nanoClock = Objects.requireNonNull(nanoClock, "nanoClock");
        this.logger = Objects.requireNonNull(logger, "logger");
    }

    /** Processes at most the configured per-tick amount from currently loaded chunks. */
    public synchronized int tick() {
        if (paused) return 0;
        List<T> loaded = List.copyOf(source.snapshotLoadedChunks());
        if (loaded.isEmpty()) {
            cursor = 0;
            return 0;
        }
        cursor = Math.floorMod(cursor, loaded.size());
        if (runStartedNanos < 0L) runStartedNanos = nanoClock.getAsLong();

        int processedThisTick = 0;
        int visitedThisTick = 0;
        while (processedThisTick < budget.maximumChunksPerTick()
                && visitedThisTick < loaded.size()) {
            long elapsedMillis = Math.max(0L,
                    (nanoClock.getAsLong() - runStartedNanos) / 1_000_000L);
            if (processedThisRun >= budget.maximumChunksPerRun()
                    || elapsedMillis >= budget.maximumMillisPerRun()) {
                finishRun();
                break;
            }

            T chunk = loaded.get(cursor);
            cursor = (cursor + 1) % loaded.size();
            visitedThisTick++;
            processedThisTick++;
            processedThisRun++;
            try {
                if (protection.mayInspect(chunk)) inspector.inspect(chunk);
            } catch (RuntimeException | LinkageError failure) {
                logger.warning("[Atlas] Skipped one chunk after isolated inspection failure: "
                        + failure.getClass().getSimpleName());
            }
        }

        if (runStartedNanos >= 0L) {
            long elapsedMillis = Math.max(0L,
                    (nanoClock.getAsLong() - runStartedNanos) / 1_000_000L);
            if (processedThisRun >= budget.maximumChunksPerRun()
                    || elapsedMillis >= budget.maximumMillisPerRun()) {
                finishRun();
            }
        }
        return processedThisTick;
    }

    private void finishRun() {
        processedThisRun = 0;
        runStartedNanos = -1L;
    }

    public synchronized void pause() {
        paused = true;
    }

    public synchronized void resume() {
        paused = false;
    }

    public synchronized boolean isPaused() {
        return paused;
    }

    public synchronized int cursor() {
        return cursor;
    }

    public synchronized int processedThisRun() {
        return processedThisRun;
    }
}
