package com.platinum.core.world;

import com.platinum.Platinum;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Shared, restart-persistent provenance for placed or naturally formed resource blocks.
 *
 * Markers live in the owning chunk's persistent data, so all progression,
 * profession and quest listeners consult the same source of truth. A bounded
 * per-chunk catalogue fails closed when full or malformed rather than evicting
 * old markers and accidentally allowing farmed blocks to pay out.
 */
public final class ResourceBlockProvenanceService {
    static final int MAX_MARKERS_PER_CHUNK = 2_048;
    private static final int MIN_PACKABLE_Y = -2_048;
    private static final int MAX_PACKABLE_Y = 2_047;

    private final Platinum plugin;
    private final NamespacedKey markersKey;
    private final NamespacedKey overflowKey;
    private final Set<String> pendingConsumptions = new java.util.HashSet<>();
    private boolean schedulingFailureLogged;

    public ResourceBlockProvenanceService(Platinum plugin) {
        this.plugin = java.util.Objects.requireNonNull(plugin, "plugin");
        this.markersKey = new NamespacedKey(plugin, "resource_block_provenance_v1");
        this.overflowKey = new NamespacedKey(plugin, "resource_block_provenance_overflow_v1");
    }

    /** Marks a block; returns false only when its chunk has reached fail-closed capacity. */
    public boolean mark(Block block) {
        if (block == null) return false;
        int packed = pack(block.getX() & 15, block.getY(), block.getZ() & 15);
        if (packed < 0) {
            setOverflow(block.getChunk().getPersistentDataContainer());
            return false;
        }
        PersistentDataContainer data = block.getChunk().getPersistentDataContainer();
        if (isOverflowed(data)) return false;
        String raw = data.get(markersKey, PersistentDataType.STRING);
        Set<Integer> markers = decode(raw);
        if (markers == null) {
            setOverflow(data);
            return false;
        }
        if (markers.contains(packed)) return true;
        if (markers.size() >= MAX_MARKERS_PER_CHUNK) {
            setOverflow(data);
            return false;
        }
        markers.add(packed);
        data.set(markersKey, PersistentDataType.STRING, encode(markers));
        return true;
    }

    /** Reads without consuming, allowing every listener handling the same break event to agree. */
    public boolean isMarked(Block block) {
        if (block == null) return false;
        PersistentDataContainer data = block.getChunk().getPersistentDataContainer();
        if (isOverflowed(data)) return true;
        String raw = data.get(markersKey, PersistentDataType.STRING);
        Set<Integer> markers = decode(raw);
        if (markers == null) {
            setOverflow(data);
            return true;
        }
        int packed = pack(block.getX() & 15, block.getY(), block.getZ() & 15);
        return packed < 0 || markers.contains(packed);
    }

    /**
     * Removes a marker on the next server tick, after all MONITOR listeners for
     * the current BlockBreakEvent have read the shared marker.
     */
    public void consumeNextTick(Block block) {
        if (block == null) return;
        Chunk chunk = block.getChunk();
        int packed = pack(block.getX() & 15, block.getY(), block.getZ() & 15);
        if (packed < 0) return;
        String pendingKey = chunk.getWorld().getUID() + ":" + chunk.getX() + ":" + chunk.getZ() + ":" + packed;
        if (!pendingConsumptions.add(pendingKey)) return;
        try {
            Bukkit.getScheduler().runTask(plugin, () -> {
                try {
                    // A replacement block may have been placed at this coordinate
                    // before cleanup runs. Retain provenance rather than clearing the
                    // new block's marker and opening a farming bypass.
                    if (!shouldConsumeMarker(block.getType().isAir())) return;
                    PersistentDataContainer data = chunk.getPersistentDataContainer();
                    if (isOverflowed(data)) return;
                    String raw = data.get(markersKey, PersistentDataType.STRING);
                    Set<Integer> markers = decode(raw);
                    if (markers == null) {
                        setOverflow(data);
                        return;
                    }
                    if (markers.remove(packed)) {
                        if (markers.isEmpty()) data.remove(markersKey);
                        else data.set(markersKey, PersistentDataType.STRING, encode(markers));
                    }
                } finally {
                    pendingConsumptions.remove(pendingKey);
                }
            });
        } catch (RuntimeException | LinkageError failure) {
            pendingConsumptions.remove(pendingKey);
            if (!schedulingFailureLogged) {
                schedulingFailureLogged = true;
                plugin.getLogger().warning("[Resource Provenance] Could not schedule marker cleanup; the marker is retained to keep rewards fail-closed: "
                        + failure.getMessage());
            }
        }
    }

    private boolean isOverflowed(PersistentDataContainer data) {
        return data.getOrDefault(overflowKey, PersistentDataType.BYTE, (byte) 0) != 0;
    }

    private void setOverflow(PersistentDataContainer data) {
        data.set(overflowKey, PersistentDataType.BYTE, (byte) 1);
    }

    static boolean shouldConsumeMarker(boolean blockIsAir) {
        return blockIsAir;
    }

    static int pack(int localX, int y, int localZ) {
        if (localX < 0 || localX > 15 || localZ < 0 || localZ > 15
                || y < MIN_PACKABLE_Y || y > MAX_PACKABLE_Y) return -1;
        return ((y - MIN_PACKABLE_Y) << 8) | (localX << 4) | localZ;
    }

    static String encode(Set<Integer> markers) {
        if (markers == null || markers.isEmpty()) return "";
        StringBuilder result = new StringBuilder(markers.size() * 6);
        for (int marker : markers) {
            if (result.length() > 0) result.append(',');
            result.append(Integer.toString(marker, 36));
        }
        return result.toString();
    }

    /** Returns null for malformed data so callers can fail closed. */
    static Set<Integer> decode(String raw) {
        if (raw == null || raw.isBlank()) return new LinkedHashSet<>();
        String[] tokens = raw.split(",", -1);
        if (tokens.length > MAX_MARKERS_PER_CHUNK) return null;
        Set<Integer> result = new LinkedHashSet<>();
        try {
            for (String token : tokens) {
                if (token.isBlank()) return null;
                int value = Integer.parseInt(token, 36);
                if (value < 0 || value > 0xFFFFF || !result.add(value)) return null;
            }
        } catch (NumberFormatException malformed) {
            return null;
        }
        return result;
    }
}
