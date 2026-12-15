package com.platinum.core.tombstone;

import org.bukkit.NamespacedKey;
import org.bukkit.block.BlockState;
import org.bukkit.block.TileState;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Persistent identity marker for physical tombstone chest and sign blocks. */
public final class TombstoneBlockMarker {
    public enum Part { CHEST, SIGN }

    private final NamespacedKey tombstoneKey;
    private final NamespacedKey partKey;

    public TombstoneBlockMarker(JavaPlugin plugin) {
        Objects.requireNonNull(plugin, "plugin");
        tombstoneKey = new NamespacedKey(plugin, "tombstone_id");
        partKey = new NamespacedKey(plugin, "tombstone_part");
    }

    public void mark(TileState state, UUID tombstoneId, Part part) {
        Objects.requireNonNull(state, "state");
        state.getPersistentDataContainer().set(tombstoneKey, PersistentDataType.STRING,
                Objects.requireNonNull(tombstoneId, "tombstoneId").toString());
        state.getPersistentDataContainer().set(partKey, PersistentDataType.STRING,
                Objects.requireNonNull(part, "part").name());
    }

    public Optional<UUID> tombstoneId(BlockState state) {
        if (!(state instanceof TileState tile)) return Optional.empty();
        String raw = tile.getPersistentDataContainer().get(tombstoneKey, PersistentDataType.STRING);
        if (raw == null) return Optional.empty();
        try { return Optional.of(UUID.fromString(raw)); }
        catch (IllegalArgumentException malformed) { return Optional.empty(); }
    }

    public boolean isProtected(BlockState state) {
        if (!(state instanceof TileState tile)) return false;
        // A malformed marker is still protected: corruption must never make a
        // tombstone block destructible or available to hopper extraction.
        return tile.getPersistentDataContainer().has(tombstoneKey, PersistentDataType.STRING);
    }
}
