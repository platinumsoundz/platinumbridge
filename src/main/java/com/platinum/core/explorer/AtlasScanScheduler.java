package com.platinum.core.explorer;

import java.util.ArrayDeque;
import java.util.List;
import java.util.Objects;
import java.util.Queue;
import java.util.function.LongSupplier;
import java.util.logging.Logger;

/**
 * Incremental, fail-closed scan coordinator. It consumes only snapshots supplied
 * by a loaded-chunk source and never asks the server to load or generate chunks.
 * Scheduling is deliberately opt-in; callers own the repeating task lifecycle.
 */
public final class AtlasScanScheduler<T> {
    private final LoadedChunkSource<T> source;
    private final DiscoveryProtection<T> protection;
    private final ChunkInspector<T> inspector;
    private final AtlasScanBudget budget;
    private final LongSupplier nanoClock;
    private final Logger logger;
    private final Queue<T> pending = new ArrayDeque<>();
    private int processedThisRun;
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

    /** Processes at most the configured per-tick amount. */
    public synchronized int tick() {
        if (paused) return 0;
        if (pending.isEmpty()) {
            pending.addAll(List.copyOf(source.snapshotLoadedChunks()));
            processedThisRun = 0;
        }
        if (pending.isEmpty()) return 0;

        long started = nanoClock.getAsLong();
        int processedThisTick = 0;
        while (!pending.isEmpty()) {
            long elapsedMillis = Math.max(0L, (nanoClock.getAsLong() - started) / 1_000_000L);
            if (!budget.mayProcess(processedThisRun, processedThisTick, elapsedMillis)) break;
            T chunk = pending.remove();
            processedThisTick++;
            processedThisRun++;
            try {
                if (protection.mayInspect(chunk)) {
                    inspector.inspect(chunk);
                }
            } catch (RuntimeException | LinkageError failure) {
                logger.warning("[Atlas] Skipped one chunk after isolated inspection failure: "
                        + failure.getClass().getSimpleName());
            }
        }
        if (pending.isEmpty() || processedThisRun >= budget.maximumChunksPerRun()) {
            pending.clear();
            processedThisRun = 0;
        }
        return processedThisTick;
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

    public synchronized int pendingChunks() {
        return pending.size();
    }
}
