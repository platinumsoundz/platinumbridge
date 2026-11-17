package com.platinum.core.explorer;

import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.World;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;

/** Bukkit source that snapshots already-loaded chunks only; it never calls a chunk-loading API. */
public final class BukkitLoadedChunkSource implements LoadedChunkSource<Chunk> {
    private final Predicate<World> worldAllowed;

    public BukkitLoadedChunkSource(Predicate<World> worldAllowed) {
        this.worldAllowed = Objects.requireNonNull(worldAllowed, "worldAllowed");
    }

    @Override
    public List<Chunk> snapshotLoadedChunks() {
        List<Chunk> loaded = new ArrayList<>();
        for (World world : Bukkit.getWorlds()) {
            if (!worldAllowed.test(world)) continue;
            java.util.Collections.addAll(loaded, world.getLoadedChunks());
        }
        return List.copyOf(loaded);
    }
}
