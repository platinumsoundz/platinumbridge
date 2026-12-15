package com.platinum.core.explorer;

import java.util.List;

/** Supplies only chunks already resident in memory; implementations must never load chunks. */
@FunctionalInterface
public interface LoadedChunkSource<T> {
    List<T> snapshotLoadedChunks();
}
