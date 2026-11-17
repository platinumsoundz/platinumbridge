package com.platinum.core.population;

import org.bukkit.Chunk;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Mannequin;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.event.world.ChunkUnloadEvent;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Indexes only loaded population Mannequins. Initial indexing is incremental;
 * chunk load/unload and death events maintain the index without world scans or
 * force-loading chunks.
 */
public final class PopulationLoadedEntityIndex implements Listener {
    private final MannequinPopulationEntityAdapter adapter;
    private final int maximumPerWorld;
    private final int maximumPerChunk;
    private final Map<UUID, Mannequin> entities = new HashMap<>();
    private final Map<ChunkKey, Set<UUID>> byChunk = new HashMap<>();
    private final Map<UUID, ChunkKey> entityChunks = new HashMap<>();
    private final Map<UUID, UUID> entityWorlds = new HashMap<>();
    private final Map<UUID, Integer> countsByWorld = new HashMap<>();
    private final ArrayDeque<Chunk> initialChunks = new ArrayDeque<>();
    private final Set<ChunkKey> queuedChunkKeys = new HashSet<>();

    public PopulationLoadedEntityIndex(MannequinPopulationEntityAdapter adapter, int maximumPerWorld) {
        this(adapter, maximumPerWorld, 16);
    }

    public PopulationLoadedEntityIndex(MannequinPopulationEntityAdapter adapter,
                                       int maximumPerWorld, int maximumPerChunk) {
        this.adapter = Objects.requireNonNull(adapter, "adapter");
        if (maximumPerWorld < 1 || maximumPerWorld > PopulationNpcRepository.MAX_NPCS
                || maximumPerChunk < 1 || maximumPerChunk > 16) {
            throw new IllegalArgumentException("Loaded population index cap is invalid.");
        }
        this.maximumPerWorld = maximumPerWorld;
        this.maximumPerChunk = maximumPerChunk;
    }

    /** Queues only chunks which are already loaded; indexing itself is tick-bounded. */
    public void queueAlreadyLoadedChunks(Collection<World> worlds) {
        Objects.requireNonNull(worlds, "worlds");
        initialChunks.clear();
        queuedChunkKeys.clear();
        for (World world : worlds) {
            if (world == null) continue;
            for (Chunk chunk : world.getLoadedChunks()) queueChunk(chunk);
        }
    }

    public int indexQueuedChunks(int maximumChunks) {
        if (maximumChunks < 1 || maximumChunks > 64) {
            throw new IllegalArgumentException("Chunk indexing budget must be 1..64.");
        }
        int inspected = 0;
        while (inspected < maximumChunks && !initialChunks.isEmpty()) {
            Chunk chunk = initialChunks.removeFirst();
            queuedChunkKeys.remove(key(chunk.getWorld(), chunk.getX(), chunk.getZ()));
            inspected++;
            if (chunk.isLoaded()) indexChunk(chunk);
        }
        return inspected;
    }

    @EventHandler
    public void onChunkLoad(ChunkLoadEvent event) {
        queueChunk(event.getChunk());
    }

    @EventHandler
    public void onChunkUnload(ChunkUnloadEvent event) {
        Chunk chunk = event.getChunk();
        if (chunk != null) {
            ChunkKey key = key(chunk.getWorld(), chunk.getX(), chunk.getZ());
            queuedChunkKeys.remove(key);
            initialChunks.removeIf(queued -> key(queued.getWorld(), queued.getX(), queued.getZ()).equals(key));
        }
        removeChunk(chunk);
    }

    @EventHandler
    public void onEntityDeath(EntityDeathEvent event) {
        remove(event.getEntity().getUniqueId());
    }

    public void registerSpawned(Mannequin mannequin) {
        add(mannequin);
    }

    public void remove(UUID entityId) {
        if (entityId == null) return;
        Mannequin removed = entities.remove(entityId);
        if (removed == null) return;
        UUID worldId = entityWorlds.remove(entityId);
        if (worldId != null) countsByWorld.computeIfPresent(worldId,
                (ignored, count) -> count <= 1 ? null : count - 1);
        ChunkKey key = entityChunks.remove(entityId);
        Set<UUID> members = byChunk.get(key);
        if (members != null) {
            members.remove(entityId);
            if (members.isEmpty()) byChunk.remove(key);
        }
    }

    public List<Mannequin> snapshot() {
        List<Mannequin> result = new ArrayList<>(entities.size());
        var iterator = entities.entrySet().iterator();
        while (iterator.hasNext()) {
            var entry = iterator.next();
            Mannequin mannequin = entry.getValue();
            if (mannequin == null || !mannequin.isValid() || mannequin.isDead()
                    || !adapter.isPopulationNpc(mannequin)) {
                UUID worldId = entityWorlds.remove(entry.getKey());
                if (worldId != null) {
                    countsByWorld.computeIfPresent(worldId, (ignored, count) -> count <= 1 ? null : count - 1);
                    ChunkKey chunk = entityChunks.remove(entry.getKey());
                    Set<UUID> members = byChunk.get(chunk);
                    if (members != null) {
                        members.remove(entry.getKey());
                        if (members.isEmpty()) byChunk.remove(chunk);
                    }
                }
                iterator.remove();
                continue;
            }
            UUID currentWorld = mannequin.getWorld().getUID();
            UUID previousWorld = entityWorlds.put(entry.getKey(), currentWorld);
            if (previousWorld != null && !previousWorld.equals(currentWorld)) {
                countsByWorld.computeIfPresent(previousWorld,
                        (ignored, count) -> count <= 1 ? null : count - 1);
                countsByWorld.merge(currentWorld, 1, Integer::sum);
            }
            ChunkKey currentChunk = key(mannequin.getWorld(), mannequin.getLocation().getBlockX() >> 4,
                    mannequin.getLocation().getBlockZ() >> 4);
            ChunkKey previousChunk = entityChunks.get(entry.getKey());
            if (!currentChunk.equals(previousChunk)) {
                Set<UUID> destinationMembers = byChunk.get(currentChunk);
                if (destinationMembers != null && destinationMembers.size() >= maximumPerChunk) {
                    iterator.remove();
                    removeIndexedMetadata(entry.getKey());
                    continue;
                }
                entityChunks.put(entry.getKey(), currentChunk);
                if (previousChunk != null) {
                    Set<UUID> previousMembers = byChunk.get(previousChunk);
                    if (previousMembers != null) {
                        previousMembers.remove(entry.getKey());
                        if (previousMembers.isEmpty()) byChunk.remove(previousChunk);
                    }
                }
                byChunk.computeIfAbsent(currentChunk, ignored -> new HashSet<>()).add(entry.getKey());
            }
            result.add(mannequin);
        }
        return List.copyOf(result);
    }

    public int size() { return entities.size(); }
    public int queuedChunkCount() { return initialChunks.size(); }

    public boolean containsIdentity(UUID npcId) {
        return !entitiesForIdentity(npcId).isEmpty();
    }

    public List<Mannequin> entitiesForIdentity(UUID npcId) {
        if (npcId == null) return List.of();
        List<Mannequin> matches = new ArrayList<>();
        for (Mannequin mannequin : entities.values()) {
            if (adapter.identityId(mannequin).filter(npcId::equals).isPresent()) matches.add(mannequin);
        }
        return List.copyOf(matches);
    }

    /** True only when both the world and destination chunk remain below their configured caps. */
    public boolean hasCapacity(org.bukkit.Location location) {
        if (location == null || location.getWorld() == null
                || !location.getWorld().isChunkLoaded(location.getBlockX() >> 4,
                location.getBlockZ() >> 4)) return false;
        UUID worldId = location.getWorld().getUID();
        if (countsByWorld.getOrDefault(worldId, 0) >= maximumPerWorld) return false;
        ChunkKey key = key(location.getWorld(), location.getBlockX() >> 4,
                location.getBlockZ() >> 4);
        Set<UUID> members = byChunk.get(key);
        return members == null || members.size() < maximumPerChunk;
    }

    public void clear() {
        entities.clear();
        byChunk.clear();
        entityChunks.clear();
        entityWorlds.clear();
        countsByWorld.clear();
        initialChunks.clear();
        queuedChunkKeys.clear();
    }

    private void queueChunk(Chunk chunk) {
        if (chunk == null || !chunk.isLoaded()) return;
        ChunkKey key = key(chunk.getWorld(), chunk.getX(), chunk.getZ());
        if (queuedChunkKeys.add(key)) initialChunks.addLast(chunk);
    }

    private void indexChunk(Chunk chunk) {
        if (chunk == null || !chunk.isLoaded()) return;
        ChunkKey chunkKey = key(chunk.getWorld(), chunk.getX(), chunk.getZ());
        for (Entity entity : chunk.getEntities()) {
            if (countsByWorld.getOrDefault(chunk.getWorld().getUID(), 0) >= maximumPerWorld) break;
            Set<UUID> indexed = byChunk.get(chunkKey);
            if (indexed != null && indexed.size() >= maximumPerChunk) break;
            if (entity instanceof Mannequin mannequin) add(mannequin);
        }
    }

    private void add(Mannequin mannequin) {
        if (mannequin == null || !mannequin.isValid() || !adapter.isPopulationNpc(mannequin)) return;
        UUID id = mannequin.getUniqueId();
        Mannequin previous = entities.get(id);
        if (previous != null) {
            entities.put(id, mannequin);
            return;
        }
        UUID worldId = mannequin.getWorld().getUID();
        int count = countsByWorld.getOrDefault(worldId, 0);
        if (count >= maximumPerWorld) return;
        ChunkKey key = key(mannequin.getWorld(), mannequin.getLocation().getBlockX() >> 4,
                mannequin.getLocation().getBlockZ() >> 4);
        Set<UUID> chunkMembers = byChunk.get(key);
        if (chunkMembers != null && chunkMembers.size() >= maximumPerChunk) return;
        entities.put(id, mannequin);
        entityWorlds.put(id, worldId);
        countsByWorld.put(worldId, count + 1);
        entityChunks.put(id, key);
        byChunk.computeIfAbsent(key, ignored -> new HashSet<>()).add(id);
    }

    private void removeIndexedMetadata(UUID entityId) {
        UUID worldId = entityWorlds.remove(entityId);
        if (worldId != null) countsByWorld.computeIfPresent(worldId,
                (ignored, count) -> count <= 1 ? null : count - 1);
        ChunkKey key = entityChunks.remove(entityId);
        Set<UUID> members = byChunk.get(key);
        if (members != null) {
            members.remove(entityId);
            if (members.isEmpty()) byChunk.remove(key);
        }
    }

    private void removeChunk(Chunk chunk) {
        if (chunk == null) return;
        ChunkKey key = key(chunk.getWorld(), chunk.getX(), chunk.getZ());
        Set<UUID> ids = byChunk.remove(key);
        if (ids == null) return;
        for (UUID id : List.copyOf(ids)) {
            Mannequin current = entities.get(id);
            if (current != null && current.isValid()) {
                int x = current.getLocation().getBlockX() >> 4;
                int z = current.getLocation().getBlockZ() >> 4;
                ChunkKey currentKey = key(current.getWorld(), x, z);
                if (!currentKey.equals(key)) {
                    if (current.getWorld().isChunkLoaded(x, z)) {
                        entityChunks.put(id, currentKey);
                        byChunk.computeIfAbsent(currentKey, ignored -> new HashSet<>()).add(id);
                        continue;
                    }
                }
            }
            entities.remove(id);
            entityChunks.remove(id);
            UUID worldId = entityWorlds.remove(id);
            if (worldId != null) countsByWorld.computeIfPresent(worldId,
                    (ignored, count) -> count <= 1 ? null : count - 1);
        }
    }

    private static ChunkKey key(World world, int x, int z) {
        return new ChunkKey(world.getUID(), x, z);
    }

    private record ChunkKey(UUID worldId, int x, int z) { }
}
