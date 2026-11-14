package com.platinum.core.population;

/** Per-tick work budget shared by NPC spawn, movement, combat and gathering loops. */
public final class PopulationTickBudget {
    private volatile int maximumOperations;
    private long tick = Long.MIN_VALUE;
    private int remaining;

    public PopulationTickBudget(int maximumOperations) {
        if (maximumOperations < 1 || maximumOperations > 1_000) {
            throw new IllegalArgumentException("Population tick budget must be 1..1000.");
        }
        this.maximumOperations = maximumOperations;
        this.remaining = maximumOperations;
    }

    /** Starts a new server tick; repeated calls for the same tick do not refill the budget. */
    public synchronized void beginTick(long currentTick) {
        if (currentTick < 0L || (tick != Long.MIN_VALUE && currentTick < tick)) {
            throw new IllegalArgumentException("Tick cannot move backwards.");
        }
        if (currentTick != tick) {
            tick = currentTick;
            remaining = maximumOperations;
        }
    }

    public synchronized boolean tryAcquire(long currentTick) {
        beginTick(currentTick);
        if (remaining <= 0) return false;
        remaining--;
        return true;
    }

    public synchronized int remaining(long currentTick) {
        if (currentTick < 0L || (tick != Long.MIN_VALUE && currentTick < tick)) {
            throw new IllegalArgumentException("Tick cannot move backwards.");
        }
        return currentTick == tick ? remaining : maximumOperations;
    }

    public synchronized void setMaximumOperations(int maximumOperations) {
        if (maximumOperations < 1 || maximumOperations > 1_000) {
            throw new IllegalArgumentException("Population tick budget must be 1..1000.");
        }
        this.maximumOperations = maximumOperations;
        remaining = Math.min(remaining, maximumOperations);
    }

    public int maximumOperations() { return maximumOperations; }
}
