package com.platinum.core.explorer;

/**
 * Explicit limits for a future incremental Atlas scan.
 * A zero force-load allowance is intentional: Atlas must never generate chunks.
 */
public record AtlasScanBudget(int maximumChunksPerRun, int maximumChunksPerTick,
                              long maximumMillisPerRun, int maximumForceLoads) {
    public AtlasScanBudget {
        if (maximumChunksPerRun < 1 || maximumChunksPerTick < 1
                || maximumMillisPerRun < 1 || maximumForceLoads != 0) {
            throw new IllegalArgumentException(
                    "Atlas budgets must be positive and force-load allowance must remain zero.");
        }
        if (maximumChunksPerTick > maximumChunksPerRun) {
            throw new IllegalArgumentException("Per-tick chunk budget cannot exceed total run budget.");
        }
    }

    public static AtlasScanBudget conservativeDefaults() {
        return new AtlasScanBudget(32, 2, 250L, 0);
    }

    public boolean mayProcess(int processedThisRun, int processedThisTick, long elapsedMillis) {
        return processedThisRun >= 0 && processedThisTick >= 0 && elapsedMillis >= 0
                && processedThisRun < maximumChunksPerRun
                && processedThisTick < maximumChunksPerTick
                && elapsedMillis < maximumMillisPerRun;
    }
}
