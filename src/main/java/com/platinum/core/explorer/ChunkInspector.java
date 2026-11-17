package com.platinum.core.explorer;

/** Performs bounded, read-only inspection of one already-loaded chunk. */
@FunctionalInterface
public interface ChunkInspector<T> {
    void inspect(T chunk);
}
