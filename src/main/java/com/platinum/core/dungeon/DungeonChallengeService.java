package com.platinum.core.dungeon;

import com.platinum.Platinum;
import com.platinum.core.encounter.EncounterDirector;
import com.platinum.core.quest.QuestService;
import com.platinum.core.quest.ProfileRewardTransaction;
import com.platinum.core.profile.PlayerProfile;
import java.io.IOException;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityCombustEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Safe first-party wave challenge adapter. It uses already-loaded terrain,
 * the shared party roster, the shared Encounter Director and the shared quest
 * reward path. It never generates a dungeon, changes blocks or force-loads chunks.
 */
public final class DungeonChallengeService implements Listener, AutoCloseable {
    private static final int MAXIMUM_ACTIVE_RUNS = 8;
    private static final int MAXIMUM_SPAWNED_MOBS = 48;
    private static final long RUN_TIMEOUT_MILLIS = 900_000L;
    private static final int SPAWN_RADIUS = 8;
    private static final Set<String> BLOCKED_INSTANCE_COMMANDS = Set.of(
            "back", "home", "sethome", "delhome", "spawn", "warp", "setwarp", "delwarp",
            "tpa", "tpahere", "tpaccept", "tpdeny", "tp", "teleport", "rtp", "randomtp",
            "wild", "wildtp", "world", "mv", "mvtp", "mvm", "claim", "unclaim", "trust",
            "untrust", "lands", "town", "towny", "f", "factions", "res", "residence",
            "plot", "plots", "is", "island", "islands", "guild", "g");

    private static final String LEGACY_RED = "§c";
    private static final String LEGACY_YELLOW = "§e";
    private static final String LEGACY_GOLD = "§6";
    private static final String LEGACY_GREEN = "§a";

    private final Platinum plugin;
    private final DungeonRunCoordinator runs;
    private final QuestService quests;
    private final EncounterDirector encounters;
    private final NamespacedKey runKey;
    private final NamespacedKey waveKey;
    private final Map<String, Set<UUID>> waveEntities = new LinkedHashMap<>();
    private final DungeonObjectiveTracker objectives = new DungeonObjectiveTracker();
    private final DungeonRunStore runStore;
    private final DungeonInstanceReturnStore instanceReturnStore;
    private final Map<UUID, DungeonInstanceReturnStore.ReturnPoint> instanceReturnRecords = new LinkedHashMap<>();
    private final Map<UUID, String> pendingRevives = new LinkedHashMap<>();
    private final Map<UUID, Location> pendingReviveAnchors = new LinkedHashMap<>();
    private final Set<String> usedRevives = new LinkedHashSet<>();
    private final Map<UUID, Long> disconnectedParticipants = new LinkedHashMap<>();
    private final Map<String, com.platinum.core.dungeon.DungeonInstanceLeaseRules.Lease> instanceLeases = new LinkedHashMap<>();
    private final Map<UUID, Location> instanceReturnLocations = new LinkedHashMap<>();
    private final Map<UUID, String> instanceReturnRuns = new LinkedHashMap<>();
    private boolean closed;
    private int trustedDungeonSpawnDepth;

    public DungeonChallengeService(Platinum plugin, DungeonRunCoordinator runs, QuestService quests) {
        this(plugin, runs, quests, null, null);
    }

    public DungeonChallengeService(Platinum plugin, DungeonRunCoordinator runs,
                                   QuestService quests, DungeonRunStore runStore) {
        this(plugin, runs, quests, runStore, null);
    }

    public DungeonChallengeService(Platinum plugin, DungeonRunCoordinator runs,
                                   QuestService quests, DungeonRunStore runStore,
                                   DungeonInstanceReturnStore instanceReturnStore) {
        this.plugin = plugin;
        this.runs = runs;
        this.quests = quests;
        this.runStore = runStore;
        this.instanceReturnStore = instanceReturnStore;
        this.encounters = plugin.getCombatModule().encounters();
        this.runKey = com.platinum.core.persistence.PersistentDataKeys.key("dungeon_run_id");
        this.waveKey = com.platinum.core.persistence.PersistentDataKeys.key("dungeon_wave");
        if (instanceReturnStore != null) {
            for (var point : instanceReturnStore.snapshots()) {
                instanceReturnRecords.put(point.playerId(), point);
                instanceReturnRuns.put(point.playerId(), point.runId());
                Location location = resolveReturnLocation(point);
                if (location != null) instanceReturnLocations.put(point.playerId(), location);
            }
        }
    }

    /** Creates a visible lobby without spawning entities or changing the world. */
    public synchronized DungeonRunCoordinator.Snapshot createLobby(
            Player leader, String dungeonId, DungeonRunCoordinator.Access access) {
        if (!canCreateLobby(leader, dungeonId) || access == null) return null;
        if (runs.activeCount() >= MAXIMUM_ACTIVE_RUNS) {
            leader.sendMessage(LEGACY_RED + "The dungeon lobby limit has been reached. Try again shortly.");
            return null;
        }
        String id = dungeonId.trim().toLowerCase(java.util.Locale.ROOT);
        UUID partyLeader = plugin.getCommunityModule().service().partyLeader(leader.getUniqueId());
        if (partyLeader != null && !partyLeader.equals(leader.getUniqueId())) {
            leader.sendMessage(LEGACY_YELLOW + "Only your party leader can create a dungeon lobby.");
            return null;
        }
        boolean alreadyRunning = runs.activeRuns().stream()
                .anyMatch(active -> active.participants().contains(leader.getUniqueId()));
        if (alreadyRunning) {
            leader.sendMessage(LEGACY_YELLOW + "You already have an active dungeon lobby or run.");
            return null;
        }
        String runId = "dungeon-" + UUID.randomUUID().toString().replace("-", "");
        var lobby = runs.create(runId, id, leader.getUniqueId(), 3,
                System.currentTimeMillis(), RUN_TIMEOUT_MILLIS, access);
        if (lobby == null) {
            leader.sendMessage(LEGACY_RED + "A new dungeon lobby could not be created.");
            return null;
        }
        if (!persistRunState()) return null;
        leader.sendMessage(LEGACY_GOLD + "Dungeon lobby created: " + lobby.id()
                + " • " + (access == DungeonRunCoordinator.Access.PRIVATE ? "Private" : "Public")
                + ". Start it when your group is ready.");
        return lobby;
    }

    /** Public lobbies are discoverable; private lobbies remain invitation-only. */
    public synchronized List<DungeonRunCoordinator.Snapshot> availableLobbies() {
        return runs.activeRuns().stream()
                .filter(run -> run.state() == DungeonRunCoordinator.State.LOBBY)
                .filter(run -> run.access() == DungeonRunCoordinator.Access.PUBLIC)
                .toList();
    }

    public synchronized boolean joinLobby(Player player, String runId) {
        if (closed || player == null || !player.isOnline()) return false;
        var lobby = runs.snapshot(runId);
        Player leader = lobby == null ? null : Bukkit.getPlayer(lobby.leader());
        if (lobby == null || lobby.state() != DungeonRunCoordinator.State.LOBBY
                || leader == null || !leader.isOnline()
                || !leader.getWorld().equals(player.getWorld())
                || leader.getLocation().distanceSquared(player.getLocation()) > 32.0D * 32.0D) {
            player.sendMessage(LEGACY_YELLOW + "That lobby is unavailable or too far away.");
            return false;
        }
        boolean alreadyInRun = runs.activeRuns().stream()
                .anyMatch(active -> active.participants().contains(player.getUniqueId()));
        if (alreadyInRun) {
            player.sendMessage(LEGACY_YELLOW + "You already belong to an active dungeon lobby or run.");
            return false;
        }
        if (!runs.join(runId, player.getUniqueId(), System.currentTimeMillis())) {
            player.sendMessage(LEGACY_RED + "You cannot join that lobby. It may be private, full or closed.");
            return false;
        }
        if (!persistRunState()) return false;
        notifyParticipants(runs.snapshot(runId), LEGACY_GREEN + player.getName() + " joined the dungeon lobby.");
        return true;
    }

    public synchronized boolean inviteLobby(Player leader, String runId, Player target) {
        if (closed || leader == null || target == null || !leader.isOnline() || !target.isOnline()
                || leader.getUniqueId().equals(target.getUniqueId())
                || !leader.getWorld().equals(target.getWorld())
                || leader.getLocation().distanceSquared(target.getLocation()) > 32.0D * 32.0D
                || runs.activeRuns().stream().anyMatch(active -> active.participants().contains(target.getUniqueId()))
                || !runs.invite(runId, leader.getUniqueId(), target.getUniqueId(), System.currentTimeMillis())) {
            if (leader != null) leader.sendMessage(LEGACY_RED + "That invitation could not be sent.");
            return false;
        }
        var lobby = runs.snapshot(runId);
        if (lobby == null || lobby.state() != DungeonRunCoordinator.State.LOBBY) return false;
        target.sendMessage(LEGACY_GOLD + "You have been invited to a private dungeon lobby: " + lobby.id()
                + ". Join through the Activity Board while near its leader.");
        leader.sendMessage(LEGACY_GREEN + "Dungeon invitation sent to " + target.getName() + ".");
        return true;
    }

    public synchronized boolean startLobby(Player leader, String runId) {
        if (closed || leader == null || !leader.isOnline()) return false;
        var lobby = runs.snapshot(runId);
        if (lobby == null || lobby.state() != DungeonRunCoordinator.State.LOBBY
                || !leader.getUniqueId().equals(lobby.leader())) return false;
        UUID currentPartyLeader = plugin.getCommunityModule().service().partyLeader(leader.getUniqueId());
        if (currentPartyLeader != null && !currentPartyLeader.equals(leader.getUniqueId())) {
            leader.sendMessage(LEGACY_YELLOW + "Party leadership changed. Only your current party leader can start this run.");
            return false;
        }
        for (UUID participantId : lobby.participants()) {
            Player participant = Bukkit.getPlayer(participantId);
            if (participant == null || !participant.isOnline()
                    || !participant.getWorld().equals(leader.getWorld())
                    || participant.getLocation().distanceSquared(leader.getLocation()) > 32.0D * 32.0D) {
                leader.sendMessage(LEGACY_YELLOW + "Every lobby member must be online, in the same world and within 32 blocks.");
                return false;
            }
        }
        if (!canCreateLobby(leader, lobby.dungeonId())
                || activeMobCount() >= MAXIMUM_SPAWNED_MOBS) return false;
        if (!runs.start(runId, leader.getUniqueId(), System.currentTimeMillis())) return false;
        if (!persistRunState()) return false;
        var active = runs.snapshot(runId);
        List<Player> lobbyPlayers = active.participants().stream().map(Bukkit::getPlayer)
                .filter(java.util.Objects::nonNull).filter(Player::isOnline).toList();
        if (!prepareDungeonInstance(active, lobbyPlayers)) {
            runs.fail(runId, System.currentTimeMillis());
            cleanupRun(runId);
            notifyParticipants(active, LEGACY_RED + "A private dungeon instance could not be prepared. No shared-world fallback was used.");
            return false;
        }
        notifyParticipants(active, LEGACY_GOLD + "Dungeon started: "
                + (active.dungeonId().equals("crypt") ? "The Forgotten Crypt" : "Arena Trial") + " • 3 waves.");
        boolean spawned;
        try { spawned = spawnWave(active); }
        catch (RuntimeException failure) {
            plugin.getLogger().warning("Dungeon lobby start failed: " + failure.getMessage());
            spawned = false;
        }
        if (!spawned) {
            runs.fail(runId, System.currentTimeMillis());
            cleanupRun(runId);
            notifyParticipants(active, LEGACY_RED + "No safe, already-loaded area was available. No world changes were made.");
            return false;
        }
        return true;
    }

    public synchronized boolean cancelLobby(Player leader, String runId) {
        var lobby = runs.snapshot(runId);
        if (lobby == null || lobby.state() != DungeonRunCoordinator.State.LOBBY
                || !runs.leave(runId, leader == null ? null : leader.getUniqueId(), System.currentTimeMillis())) return false;
        boolean saved = persistRunState();
        notifyParticipants(lobby, LEGACY_YELLOW + "The dungeon lobby was cancelled by its leader.");
        return saved;
    }

    /**
     * Persist run transitions before rewards or continued activity. If storage fails,
     * all active runs are interrupted and their loaded dungeon mobs are removed.
     */
    private synchronized boolean persistRunState() {
        if (runStore == null) return true;
        try {
            runStore.save(runs.allRuns());
            return true;
        } catch (IOException | RuntimeException failure) {
            plugin.getLogger().severe("[Dungeons] Run state could not be committed; interrupting active runs: "
                    + failure.getMessage());
            long now = System.currentTimeMillis();
            List<DungeonRunCoordinator.Snapshot> active = runs.activeRuns();
            runs.interruptAll(now);
            objectives.interruptAll(now);
            for (var run : active) {
                clearReviveState(run.id());
                try { encounters.complete(run.id() + ":wave:" + (run.wave() + 1),
                        EncounterDirector.State.CANCELLED); }
                catch (RuntimeException ignored) { }
                Set<UUID> ids = waveEntities.remove(run.id());
                if (ids != null) removeEntities(ids);
                notifyParticipants(run, LEGACY_RED + "Dungeon storage failed. This run was safely interrupted without a reward.");
            }
            try { runStore.save(runs.allRuns()); }
            catch (IOException | RuntimeException recoveryFailure) {
                plugin.getLogger().severe("[Dungeons] Interrupted run state could not be saved: "
                        + recoveryFailure.getMessage());
            }
            return false;
        }
    }

    private boolean canCreateLobby(Player leader, String dungeonId) {
        if (closed || leader == null || !leader.isOnline() || dungeonId == null) return false;
        String id = dungeonId.trim().toLowerCase(java.util.Locale.ROOT);
        if (!id.equals("crypt") && !id.equals("arena")) return false;
        if (!featureEnabled("dungeons.core")
                || (id.equals("arena") && !featureEnabled("dungeons.arena"))
                || !plugin.getConfig().getBoolean("core.quests.enabled", true) || !encounters.available()) {
            leader.sendMessage(LEGACY_RED + "This dungeon activity is disabled or its encounter service is unavailable.");
            return false;
        }
        if (activeMobCount() >= MAXIMUM_SPAWNED_MOBS) {
            leader.sendMessage(LEGACY_RED + "The dungeon activity limit has been reached. Try again shortly.");
            return false;
        }
        if (insideSpawnVillage(leader.getLocation())) {
            leader.sendMessage(LEGACY_YELLOW + "Dungeon activities cannot be started inside the protected spawn village.");
            return false;
        }
        return true;
    }

    public synchronized boolean start(Player leader, String dungeonId) {
        if (closed || leader == null || !leader.isOnline()) return false;
        String id = dungeonId == null ? "" : dungeonId.trim().toLowerCase(java.util.Locale.ROOT);
        if (!id.equals("crypt") && !id.equals("arena")) {
            leader.sendMessage(LEGACY_RED + "That activity is not available.");
            return false;
        }
        if (!featureEnabled("dungeons.core")
                || (id.equals("arena") && !featureEnabled("dungeons.arena"))
                || !plugin.getConfig().getBoolean("core.quests.enabled", true) || !encounters.available()) {
            leader.sendMessage(LEGACY_RED + "This dungeon activity is disabled or its encounter service is unavailable.");
            return false;
        }
        if (runs.activeCount() >= MAXIMUM_ACTIVE_RUNS || activeMobCount() >= MAXIMUM_SPAWNED_MOBS) {
            leader.sendMessage(LEGACY_RED + "The dungeon activity limit has been reached. Try again shortly.");
            return false;
        }
        if (insideSpawnVillage(leader.getLocation())) {
            leader.sendMessage(LEGACY_YELLOW + "Dungeon waves cannot be started inside the protected spawn village.");
            return false;
        }
        UUID partyLeader = plugin.getCommunityModule().service().partyLeader(leader.getUniqueId());
        if (partyLeader != null && !partyLeader.equals(leader.getUniqueId())) {
            leader.sendMessage(LEGACY_YELLOW + "Only your party leader can start a dungeon run.");
            return false;
        }
        UUID owner = partyLeader == null ? leader.getUniqueId() : partyLeader;
        List<Player> participants = new ArrayList<>();
        participants.add(leader);
        Bukkit.getOnlinePlayers().stream()
                .filter(candidate -> !candidate.getUniqueId().equals(leader.getUniqueId()))
                .filter(candidate -> candidate.getWorld().equals(leader.getWorld()))
                .filter(candidate -> candidate.getLocation().distanceSquared(leader.getLocation()) <= 32.0D * 32.0D)
                .filter(candidate -> owner.equals(plugin.getCommunityModule().service().partyLeader(candidate.getUniqueId())))
                .limit(DungeonRunCoordinator.MAXIMUM_PARTICIPANTS - 1L)
                .forEach(participants::add);
        Set<UUID> participantIds = participants.stream().map(Player::getUniqueId)
                .collect(java.util.stream.Collectors.toSet());
        boolean alreadyRunning = runs.activeRuns().stream()
                .anyMatch(active -> active.participants().stream().anyMatch(participantIds::contains));
        if (alreadyRunning) {
            leader.sendMessage(LEGACY_YELLOW + "You or a nearby party member already has an active dungeon run.");
            return false;
        }
        String runId = "dungeon-" + UUID.randomUUID().toString().replace("-", "");
        var run = runs.create(runId, id, owner, 3, System.currentTimeMillis(), RUN_TIMEOUT_MILLIS);
        if (run == null) {
            leader.sendMessage(LEGACY_RED + "A new dungeon lobby could not be created.");
            return false;
        }
        for (Player participant : participants) {
            if (!participant.getUniqueId().equals(owner)) runs.join(runId, participant.getUniqueId(), System.currentTimeMillis());
        }
        if (!runs.start(runId, owner, System.currentTimeMillis())) {
            runs.leave(runId, owner, System.currentTimeMillis());
            persistRunState();
            leader.sendMessage(LEGACY_RED + "The dungeon run could not start.");
            return false;
        }
        if (!persistRunState()) return false;
        var activeRun = runs.snapshot(runId);
        if (!prepareDungeonInstance(activeRun, participants)) {
            runs.fail(runId, System.currentTimeMillis());
            cleanupRun(runId);
            leader.sendMessage(LEGACY_RED + "A private dungeon instance could not be prepared. No shared-world fallback was used.");
            return false;
        }
        participants.forEach(player -> player.sendMessage(LEGACY_GOLD + "Dungeon started: "
                + (id.equals("crypt") ? "The Forgotten Crypt" : "Arena Trial") + " • 3 waves."));
        boolean waveSpawned;
        try { waveSpawned = spawnWave(runs.snapshot(runId)); }
        catch (RuntimeException failure) {
            plugin.getLogger().warning("Dungeon wave could not be prepared: " + failure.getMessage());
            waveSpawned = false;
        }
        if (!waveSpawned) {
            runs.fail(runId, System.currentTimeMillis());
            cleanupRun(runId);
            leader.sendMessage(LEGACY_RED + "No safe, already-loaded area was available. No world changes were made.");
            return false;
        }
        return true;
    }

    private boolean spawnWave(DungeonRunCoordinator.Snapshot run) {
        if (run == null || run.state() != DungeonRunCoordinator.State.ACTIVE) return false;
        Player anchor = Bukkit.getPlayer(run.leader());
        if (anchor == null || !anchor.isOnline()) return false;
        int wave = run.wave() + 1;
        int count = wave + 2;
        if (wave == 1) {
            var objectiveRun = objectives.create(run.id(), run.participants(), List.of(
                    new DungeonObjectiveTracker.Definition("wave-1", DungeonObjectiveTracker.Type.DEFEAT_ENEMIES, 3),
                    new DungeonObjectiveTracker.Definition("wave-2", DungeonObjectiveTracker.Type.DEFEAT_ENEMIES, 4),
                    new DungeonObjectiveTracker.Definition("wave-3", DungeonObjectiveTracker.Type.DEFEAT_ENEMIES, 5),
                    new DungeonObjectiveTracker.Definition("boss-3", DungeonObjectiveTracker.Type.DEFEAT_BOSS, 1)),
                    System.currentTimeMillis());
            if (objectiveRun == null) return false;
        } else {
            var objectiveRun = objectives.snapshot(run.id());
            if (objectiveRun == null || objectiveRun.state() != DungeonObjectiveTracker.State.ACTIVE) return false;
        }
        List<EntityType> types = run.dungeonId().equals("arena")
                ? List.of(EntityType.ZOMBIE, EntityType.SKELETON, EntityType.HUSK)
                : List.of(EntityType.ZOMBIE, EntityType.SPIDER, EntityType.SKELETON);
        String encounterId = run.id() + ":wave:" + wave;
        Set<UUID> spawned = new LinkedHashSet<>();
        boolean encounterStarted = false;
        for (int index = 0; index < count; index++) {
            Location location = safeSpawn(anchor.getLocation());
            if (location == null) {
                removeEntities(spawned);
                return false;
            }
            Entity entity;
            EntityType spawnType = wave == 3 && index == count - 1
                    ? EntityType.RAVAGER : types.get((wave + index) % types.size());
            try {
                if (isManagedDungeonWorld(location.getWorld())) trustedDungeonSpawnDepth++;
                try {
                    entity = location.getWorld().spawnEntity(location, spawnType);
                } finally {
                    if (isManagedDungeonWorld(location.getWorld())) trustedDungeonSpawnDepth--;
                }
            } catch (RuntimeException failure) {
                removeEntities(spawned);
                return false;
            }
            if (!(entity instanceof Monster monster)) {
                entity.remove();
                removeEntities(spawned);
                return false;
            }
            monster.getPersistentDataContainer().set(runKey, PersistentDataType.STRING, run.id());
            monster.getPersistentDataContainer().set(waveKey, PersistentDataType.INTEGER, wave);
            if (spawnType == EntityType.RAVAGER) {
                var maxHealth = monster.getAttribute(Attribute.MAX_HEALTH);
                if (maxHealth != null) {
                    maxHealth.setBaseValue(120.0D);
                    monster.setHealth(120.0D);
                }
                monster.customName(net.kyori.adventure.text.Component.text(
                        run.dungeonId().equals("arena") ? "Arena Champion" : "Crypt Warden"));
                monster.setCustomNameVisible(true);
            }
            boolean encounterSaved;
            try { encounterSaved = encounters.begin(encounterId, monster, EncounterDirector.Type.DUNGEON); }
            catch (RuntimeException failure) { encounterSaved = false; }
            if (!encounterSaved) {
                monster.remove();
                removeEntities(spawned);
                if (encounterStarted) {
                    try { encounters.complete(encounterId, EncounterDirector.State.CANCELLED); }
                    catch (RuntimeException ignored) { }
                }
                return false;
            }
            encounterStarted = true;
            spawned.add(monster.getUniqueId());
        }
        waveEntities.put(run.id(), spawned);
        return true;
    }

    private Location safeSpawn(Location centre) {
        World world = centre.getWorld();
        if (world == null) return null;
        for (int attempt = 0; attempt < 24; attempt++) {
            int x = centre.getBlockX() + ThreadLocalRandom.current().nextInt(-SPAWN_RADIUS, SPAWN_RADIUS + 1);
            int z = centre.getBlockZ() + ThreadLocalRandom.current().nextInt(-SPAWN_RADIUS, SPAWN_RADIUS + 1);
            if (!world.isChunkLoaded(x >> 4, z >> 4)) continue;
            int y = world.getHighestBlockYAt(x, z) + 1;
            if (y <= world.getMinHeight() || y + 1 >= world.getMaxHeight()) continue;
            Block floor = world.getBlockAt(x, y - 1, z);
            Block feet = world.getBlockAt(x, y, z);
            Block head = world.getBlockAt(x, y + 1, z);
            Location candidate = new Location(world, x + 0.5D, y, z + 0.5D);
            if (!floor.getType().isSolid() || floor.isLiquid()
                    || !feet.isPassable() || !head.isPassable()
                    || feet.isLiquid() || head.isLiquid()
                    || hazardous(floor.getType()) || hazardous(feet.getType()) || hazardous(head.getType())
                    || insideClaim(candidate) || insideConfiguredSafeZone(candidate) || insideSpawnVillage(candidate)) continue;
            return candidate;
        }
        return null;
    }

    private boolean insideClaim(Location location) {
        try {
            return plugin.getPropertyModule().service().claimAt(location) != null;
        } catch (RuntimeException unavailable) {
            // Do not spawn hostile entities when property-protection state cannot be checked.
            return true;
        }
    }

    private boolean insideSpawnVillage(Location location) {
        try {
            var bounds = plugin.getSpawnVillageModule().service().bounds();
            return bounds != null && bounds.contains(location);
        } catch (RuntimeException unavailable) {
            // Spawn protection must be readable before hostile waves are allowed.
            return true;
        }
    }

    private boolean insideConfiguredSafeZone(Location location) {
        if (!plugin.getConfig().getBoolean("core.combat.safe-zones.enabled", true)
                || location == null || location.getWorld() == null) return false;
        for (Map<?, ?> region : plugin.getConfig().getMapList("core.combat.safe-zones.regions")) {
            if (!location.getWorld().getName().equals(region.get("world"))) continue;
            try {
                double minX = ((Number) region.get("min-x")).doubleValue();
                double minY = ((Number) region.get("min-y")).doubleValue();
                double minZ = ((Number) region.get("min-z")).doubleValue();
                double maxX = ((Number) region.get("max-x")).doubleValue();
                double maxY = ((Number) region.get("max-y")).doubleValue();
                double maxZ = ((Number) region.get("max-z")).doubleValue();
                if (location.getX() >= Math.min(minX, maxX) && location.getX() <= Math.max(minX, maxX)
                        && location.getY() >= Math.min(minY, maxY) && location.getY() <= Math.max(minY, maxY)
                        && location.getZ() >= Math.min(minZ, maxZ) && location.getZ() <= Math.max(minZ, maxZ)) return true;
            } catch (RuntimeException malformedRegion) {
                // An unreadable region for this world is treated as protected.
                return true;
            }
        }
        return false;
    }

    private static boolean hazardous(Material material) {
        return material == Material.FIRE || material == Material.SOUL_FIRE
                || material == Material.MAGMA_BLOCK || material == Material.CAMPFIRE
                || material == Material.SOUL_CAMPFIRE || material == Material.CACTUS
                || material == Material.SWEET_BERRY_BUSH || material == Material.POWDER_SNOW
                || material == Material.WITHER_ROSE;
    }

    private boolean awardParticipant(Player player, String runId) {
        try {
            var profiles = plugin.getPlayerProfileModule().profiles();
            PlayerProfile profile = profiles.getOrLoad(player.getUniqueId());
            String claimKey = "dungeons.rewards." + runId;
            var result = ProfileRewardTransaction.commit(profile, claimKey, 50L,
                    plugin.getProgressionService(), () -> Boolean.TRUE, ignored -> { }, () -> {
                        try {
                            profiles.save(player.getUniqueId());
                            return true;
                        } catch (IOException | RuntimeException failure) {
                            plugin.getLogger().warning("Dungeon reward save failed: " + failure.getMessage());
                            return false;
                        }
                    });
            return result.committed();
        } catch (IOException | RuntimeException failure) {
            plugin.getLogger().warning("Dungeon reward could not load the participant profile: " + failure.getMessage());
            return false;
        }
    }

    @EventHandler(ignoreCancelled = true)
    public synchronized void onDungeonInstanceTeleport(
            org.bukkit.event.player.PlayerTeleportEvent event) {
        Player player = event.getPlayer();
        if (player.hasPermission("platinum.dungeons.instance.bypass")) return;
        World fromWorld = event.getFrom().getWorld();
        World toWorld = event.getTo() == null ? null : event.getTo().getWorld();
        boolean fromInstance = fromWorld != null && fromWorld.getName().startsWith("pb-dungeon-");
        boolean toInstance = toWorld != null && toWorld.getName().startsWith("pb-dungeon-");
        if (!fromInstance && !toInstance) return;
        if (fromInstance && toInstance && !fromWorld.equals(toWorld)) {
            event.setCancelled(true);
            return;
        }

        var lease = instanceLeases.values().stream()
                .filter(item -> (fromInstance && item.worldName().equals(fromWorld.getName()))
                        || (toInstance && item.worldName().equals(toWorld.getName())))
                .findFirst().orElse(null);
        if (lease == null) {
            // Permit evacuation from a restart orphan, but never entry into an unregistered instance.
            if (fromInstance && !toInstance) return;
            event.setCancelled(true);
            return;
        }
        var run = runs.snapshot(lease.runId());
        if (run == null || !run.participants().contains(player.getUniqueId())) {
            event.setCancelled(true);
            return;
        }
        if (toInstance && !fromInstance) {
            if (run.state() != DungeonRunCoordinator.State.ACTIVE) event.setCancelled(true);
            return;
        }
        if (fromInstance && !toInstance) {
            Location expected = instanceReturnLocations.get(player.getUniqueId());
            if (expected == null) {
                var point = instanceReturnRecords.get(player.getUniqueId());
                if (point != null) expected = safeReturnLocation(point);
            }
            if (expected == null || event.getTo() == null || expected.getWorld() == null
                    || !expected.getWorld().equals(toWorld)
                    || expected.distanceSquared(event.getTo()) > 4.0D) {
                event.setCancelled(true);
            }
        }
    }

    private boolean isManagedDungeonWorld(World world) {
        return world != null && world.getName().startsWith("pb-dungeon-");
    }

    @EventHandler(ignoreCancelled = true)
    public synchronized void onDungeonInstanceCommand(
            org.bukkit.event.player.PlayerCommandPreprocessEvent event) {
        Player player = event.getPlayer();
        if (player.hasPermission("platinum.dungeons.instance.bypass")
                || !isManagedDungeonWorld(player.getWorld())) return;
        String message = event.getMessage();
        if (message == null || message.isBlank()) return;
        String root = message.trim().split("\\s+", 2)[0];
        if (root.startsWith("/")) root = root.substring(1);
        int namespace = root.lastIndexOf(':');
        if (namespace >= 0) root = root.substring(namespace + 1);
        root = root.toLowerCase(java.util.Locale.ROOT);
        if (BLOCKED_INSTANCE_COMMANDS.contains(root)) {
            event.setCancelled(true);
            player.sendMessage(LEGACY_YELLOW
                    + "That travel, claim or world-management command is unavailable inside a managed dungeon instance.");
        }
    }

    @EventHandler(ignoreCancelled = true)
    public synchronized void onDungeonInstanceEntityPortal(
            org.bukkit.event.entity.EntityPortalEvent event) {
        if (isManagedDungeonWorld(event.getEntity().getWorld())) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public synchronized void onDungeonInstanceHangingPlace(
            org.bukkit.event.hanging.HangingPlaceEvent event) {
        if (isManagedDungeonWorld(event.getEntity().getWorld())) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public synchronized void onDungeonInstanceHangingBreak(
            org.bukkit.event.hanging.HangingBreakEvent event) {
        if (isManagedDungeonWorld(event.getEntity().getWorld())) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public synchronized void onDungeonInstanceArmorStandManipulate(
            org.bukkit.event.player.PlayerArmorStandManipulateEvent event) {
        if (isManagedDungeonWorld(event.getRightClicked().getWorld())) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public synchronized void onDungeonInstanceUnownedEntityDamage(
            org.bukkit.event.entity.EntityDamageEvent event) {
        Entity entity = event.getEntity();
        if (!isManagedDungeonWorld(entity.getWorld()) || entity instanceof Player
                || entity.getPersistentDataContainer().has(runKey, PersistentDataType.STRING)) return;
        event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public synchronized void onDungeonInstanceBlockBreak(org.bukkit.event.block.BlockBreakEvent event) {
        if (isManagedDungeonWorld(event.getBlock().getWorld())) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public synchronized void onDungeonInstanceBlockPlace(org.bukkit.event.block.BlockPlaceEvent event) {
        if (isManagedDungeonWorld(event.getBlock().getWorld())) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public synchronized void onDungeonInstanceBucketEmpty(org.bukkit.event.player.PlayerBucketEmptyEvent event) {
        if (isManagedDungeonWorld(event.getBlock().getWorld())) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public synchronized void onDungeonInstanceBucketFill(org.bukkit.event.player.PlayerBucketFillEvent event) {
        if (isManagedDungeonWorld(event.getBlock().getWorld())) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public synchronized void onDungeonInstanceBlockExplosion(org.bukkit.event.block.BlockExplodeEvent event) {
        if (isManagedDungeonWorld(event.getBlock().getWorld())) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public synchronized void onDungeonInstanceEntityExplosion(org.bukkit.event.entity.EntityExplodeEvent event) {
        if (isManagedDungeonWorld(event.getLocation().getWorld())) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public synchronized void onDungeonInstanceEntityBlockChange(org.bukkit.event.entity.EntityChangeBlockEvent event) {
        if (isManagedDungeonWorld(event.getBlock().getWorld())) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public synchronized void onDungeonInstanceBlockBurn(org.bukkit.event.block.BlockBurnEvent event) {
        if (isManagedDungeonWorld(event.getBlock().getWorld())) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public synchronized void onDungeonInstanceBlockIgnite(org.bukkit.event.block.BlockIgniteEvent event) {
        if (isManagedDungeonWorld(event.getBlock().getWorld())) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public synchronized void onDungeonInstanceNaturalSpawn(org.bukkit.event.entity.CreatureSpawnEvent event) {
        if (!isManagedDungeonWorld(event.getLocation().getWorld())) return;
        boolean trustedEncounterSpawn = event.getSpawnReason()
                == org.bukkit.event.entity.CreatureSpawnEvent.SpawnReason.CUSTOM
                && trustedDungeonSpawnDepth > 0;
        if (!trustedEncounterSpawn) event.setCancelled(true);
    }

    // Cover common vanilla block mutations that are not represented by explosions or entity block changes.
    @EventHandler(ignoreCancelled = true)
    public synchronized void onDungeonInstanceBlockSpread(org.bukkit.event.block.BlockSpreadEvent event) {
        if (isManagedDungeonWorld(event.getBlock().getWorld())) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public synchronized void onDungeonInstanceFluidFlow(org.bukkit.event.block.BlockFromToEvent event) {
        if (isManagedDungeonWorld(event.getBlock().getWorld())) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public synchronized void onDungeonInstancePistonExtend(org.bukkit.event.block.BlockPistonExtendEvent event) {
        if (isManagedDungeonWorld(event.getBlock().getWorld())) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public synchronized void onDungeonInstancePistonRetract(org.bukkit.event.block.BlockPistonRetractEvent event) {
        if (isManagedDungeonWorld(event.getBlock().getWorld())) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public synchronized void onDungeonInstanceLeavesDecay(org.bukkit.event.block.LeavesDecayEvent event) {
        if (isManagedDungeonWorld(event.getBlock().getWorld())) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public synchronized void onDungeonInstanceBlockForm(org.bukkit.event.block.BlockFormEvent event) {
        if (isManagedDungeonWorld(event.getBlock().getWorld())) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public synchronized void onDungeonInstanceEntityBlockForm(org.bukkit.event.block.EntityBlockFormEvent event) {
        if (isManagedDungeonWorld(event.getBlock().getWorld())) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public synchronized void onDungeonInstanceBlockFertilize(org.bukkit.event.block.BlockFertilizeEvent event) {
        if (isManagedDungeonWorld(event.getBlock().getWorld())) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public synchronized void onDungeonInstanceStructureGrow(org.bukkit.event.world.StructureGrowEvent event) {
        if (isManagedDungeonWorld(event.getLocation().getWorld())) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public synchronized void onDungeonMobCombust(EntityCombustEvent event) {
        if (event.getEntity().getPersistentDataContainer().has(runKey, PersistentDataType.STRING)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public synchronized void onDungeonTarget(org.bukkit.event.entity.EntityTargetLivingEntityEvent event) {
        String runId = event.getEntity().getPersistentDataContainer().get(runKey, PersistentDataType.STRING);
        if (runId == null) return;
        var run = runs.snapshot(runId);
        if (!(event.getTarget() instanceof Player target) || run == null
                || !run.participants().contains(target.getUniqueId())) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public synchronized void onDungeonMobDamage(org.bukkit.event.entity.EntityDamageByEntityEvent event) {
        Entity source = event.getDamager();
        if (source instanceof org.bukkit.entity.Projectile projectile
                && projectile.getShooter() instanceof Entity shooter) source = shooter;
        String targetRunId = event.getEntity() instanceof Player
                ? source.getPersistentDataContainer().get(runKey, PersistentDataType.STRING) : null;
        if (targetRunId != null) {
            var targetRun = runs.snapshot(targetRunId);
            if (targetRun == null || !targetRun.participants().contains(((Player) event.getEntity()).getUniqueId())) {
                event.setCancelled(true);
            }
            return;
        }
        String runId = event.getEntity().getPersistentDataContainer().get(runKey, PersistentDataType.STRING);
        if (runId == null) return;
        Entity attacker = event.getDamager();
        if (attacker instanceof org.bukkit.entity.Projectile projectile
                && projectile.getShooter() instanceof Entity shooter) attacker = shooter;
        var run = runs.snapshot(runId);
        if (!(attacker instanceof Player player) || run == null
                || !run.participants().contains(player.getUniqueId())) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public synchronized void onMobDeath(EntityDeathEvent event) {
        Entity entity = event.getEntity();
        String runId = entity.getPersistentDataContainer().get(runKey, PersistentDataType.STRING);
        Integer wave = entity.getPersistentDataContainer().get(waveKey, PersistentDataType.INTEGER);
        if (runId == null || wave == null) return;
        Set<UUID> remaining = waveEntities.get(runId);
        if (remaining == null || !remaining.remove(entity.getUniqueId())) return;
        Player killer = entity instanceof LivingEntity living ? living.getKiller() : null;
        var snapshot = runs.snapshot(runId);
        if (killer == null || snapshot == null || !snapshot.participants().contains(killer.getUniqueId())) {
            runs.fail(runId, System.currentTimeMillis());
            cleanupRun(runId);
            notifyParticipants(snapshot, LEGACY_RED + "A dungeon enemy was defeated by someone outside the expedition. The run was cancelled.");
            return;
        }
        boolean contributionSaved;
        try { contributionSaved = encounters.contribute(runId + ":wave:" + wave, killer.getUniqueId(), 1.0D); }
        catch (RuntimeException failure) { contributionSaved = false; }
        if (!contributionSaved) {
            runs.fail(runId, System.currentTimeMillis());
            cleanupRun(runId);
            notifyParticipants(snapshot, LEGACY_RED + "Encounter records could not be saved. The run ended without a reward.");
            return;
        }
        long objectiveTime = System.currentTimeMillis();
        boolean objectiveProgress = objectives.contribute(
                runId, "wave-" + wave, killer.getUniqueId(), 1, objectiveTime);
        if (objectiveProgress && wave == 3 && entity.getType() == EntityType.RAVAGER) {
            objectiveProgress = objectives.contribute(
                    runId, "boss-3", killer.getUniqueId(), 1, objectiveTime);
        }
        if (!objectiveProgress) {
            runs.fail(runId, objectiveTime);
            cleanupRun(runId);
            notifyParticipants(snapshot, LEGACY_RED + "Dungeon objective progress could not be saved. The run ended without a reward.");
            return;
        }
        if (!remaining.isEmpty()) return;
        boolean encounterCompleted;
        try { encounterCompleted = encounters.complete(runId + ":wave:" + wave, EncounterDirector.State.COMPLETED); }
        catch (RuntimeException failure) { encounterCompleted = false; }
        if (!encounterCompleted) {
            runs.fail(runId, System.currentTimeMillis());
            cleanupRun(runId);
            notifyParticipants(snapshot, LEGACY_RED + "Encounter completion could not be saved. The run ended without a reward.");
            return;
        }
        if (!objectives.recordCheckpoint(runId, "wave-" + wave, "wave-" + wave,
                killer.getUniqueId(), System.currentTimeMillis())) {
            runs.fail(runId, System.currentTimeMillis());
            cleanupRun(runId);
            notifyParticipants(snapshot, LEGACY_RED + "Dungeon checkpoint could not be recorded. The run ended without a reward.");
            return;
        }
        notifyParticipants(snapshot, LEGACY_GREEN + "Dungeon checkpoint secured: wave " + wave + " cleared.");
        if (!runs.advanceWave(runId, 0L, System.currentTimeMillis())) {
            runs.fail(runId, System.currentTimeMillis());
            cleanupRun(runId);
            notifyParticipants(snapshot, LEGACY_RED + "The next encounter transition could not be saved. The run ended without a reward.");
            return;
        }
        var updated = runs.snapshot(runId);
        if (updated.state() == DungeonRunCoordinator.State.COMPLETED) waveEntities.remove(runId);
        if (!persistRunState()) {
            objectives.fail(runId, System.currentTimeMillis());
            notifyParticipants(updated, LEGACY_RED + "Dungeon completion could not be committed. No reward was issued.");
            return;
        }
        if (updated.state() == DungeonRunCoordinator.State.COMPLETED) {
            clearReviveState(runId);
            if (!objectives.complete(runId, System.currentTimeMillis())) {
                waveEntities.remove(runId);
                notifyParticipants(updated, LEGACY_RED + "Dungeon objectives did not reach a complete state. No reward was issued.");
                return;
            }
            waveEntities.remove(runId);
            for (UUID participantId : updated.participants()) {
                Player participant = Bukkit.getPlayer(participantId);
                if (participant != null && participant.isOnline() && awardParticipant(participant, runId)) {
                    quests.recordActivity(participant, "complete_dungeon");
                    participant.sendMessage(LEGACY_GREEN + "Dungeon cleared! +50 Platinum XP and quest progress awarded.");
                } else if (participant != null && participant.isOnline()) {
                    participant.sendMessage(LEGACY_RED + "The dungeon reward could not be saved. Please contact staff; no duplicate reward was issued.");
                }
            }
            releaseDungeonInstance(runId, updated);
        } else if (!spawnWave(updated)) {
            runs.fail(runId, System.currentTimeMillis());
            cleanupRun(runId);
            notifyParticipants(updated, LEGACY_RED + "The next wave could not be safely prepared. The run has ended without a reward.");
        }
    }

    @EventHandler
    public synchronized void onPlayerDeath(PlayerDeathEvent event) {
        UUID playerId = event.getEntity().getUniqueId();
        for (var run : runs.activeRuns()) {
            if (!run.participants().contains(playerId)) continue;
            if (run.state() == DungeonRunCoordinator.State.LOBBY) {
                if (run.leader().equals(playerId)) {
                    runs.leave(run.id(), playerId, System.currentTimeMillis());
                    cleanupRun(run.id());
                    notifyParticipants(run, LEGACY_YELLOW + "The dungeon lobby was cancelled after its leader was defeated.");
                } else {
                    runs.leave(run.id(), playerId, System.currentTimeMillis());
                    persistRunState();
                    notifyParticipants(run, LEGACY_YELLOW + "A defeated player was removed from the dungeon lobby.");
                }
                continue;
            }
            var objectiveState = objectives.snapshot(run.id());
            String reviveKey = run.id() + ":" + playerId;
            if (objectiveState != null
                    && DungeonRevivalRules.mayRevive(objectiveState.checkpointId(), usedRevives.contains(reviveKey))
                    && usedRevives.add(reviveKey)) {
                pendingRevives.put(playerId, run.id());
                Player leader = Bukkit.getPlayer(run.leader());
                Location anchor = leader == null ? event.getEntity().getLocation() : leader.getLocation();
                pendingReviveAnchors.put(playerId, anchor.clone());
                notifyParticipants(run, LEGACY_YELLOW + event.getEntity().getName()
                        + " was defeated. One checkpoint revival is available.");
                continue;
            }
            runs.fail(run.id(), System.currentTimeMillis());
            cleanupRun(run.id());
            notifyParticipants(run, LEGACY_RED + "The dungeon run failed after a participant was defeated.");
        }
    }

    @EventHandler
    public synchronized void onDungeonPlayerRespawn(PlayerRespawnEvent event) {
        UUID playerId = event.getPlayer().getUniqueId();
        String runId = pendingRevives.remove(playerId);
        Location anchor = pendingReviveAnchors.remove(playerId);
        if (runId == null) {
            routeInstanceRespawn(event, playerId);
            return;
        }
        var run = runs.snapshot(runId);
        if (run == null || run.state() != DungeonRunCoordinator.State.ACTIVE || anchor == null) {
            if (run != null && run.state() == DungeonRunCoordinator.State.ACTIVE) {
                runs.fail(runId, System.currentTimeMillis());
                cleanupRun(runId);
                notifyParticipants(run, LEGACY_RED + "The checkpoint revival location was unavailable. The run ended without a reward.");
            }
            routeInstanceRespawn(event, playerId);
            return;
        }
        Location checkpoint = safeSpawn(anchor);
        if (checkpoint == null) {
            runs.fail(runId, System.currentTimeMillis());
            cleanupRun(runId);
            notifyParticipants(run, LEGACY_RED + "No safe checkpoint respawn location was available. The run ended without a reward.");
            routeInstanceRespawn(event, playerId);
            return;
        }
        event.setRespawnLocation(checkpoint);
        event.getPlayer().sendMessage(LEGACY_GREEN + "Checkpoint revival used. Return to the group and finish the expedition.");
    }

    private void routeInstanceRespawn(PlayerRespawnEvent event, UUID playerId) {
        var point = instanceReturnRecords.get(playerId);
        if (point == null && instanceReturnStore != null) point = instanceReturnStore.get(playerId);
        if (point == null) return;
        Location returnLocation = safeReturnLocation(point);
        if (returnLocation == null) {
            plugin.getLogger().warning("[Dungeon Instances] No safe return world is loaded for participant " + playerId + "; durable return point retained.");
            return;
        }
        event.setRespawnLocation(returnLocation);
        String returnRunId = point.runId();
        Bukkit.getScheduler().runTask(plugin, () -> {
            Player player = Bukkit.getPlayer(playerId);
            if (player != null && player.isOnline() && !isManagedDungeonWorld(player.getWorld())) {
                clearInstanceReturn(playerId);
                var returnRun = runs.snapshot(returnRunId);
                if (returnRun != null) releaseDungeonInstance(returnRunId, returnRun);
            }
        });
    }

    private void clearReviveState(String runId) {
        var run = runs.snapshot(runId);
        if (run != null) run.participants().forEach(disconnectedParticipants::remove);
        Set<UUID> pending = pendingRevives.entrySet().stream()
                .filter(entry -> entry.getValue().equals(runId)).map(Map.Entry::getKey)
                .collect(java.util.stream.Collectors.toSet());
        pending.forEach(pendingReviveAnchors::remove);
        pendingRevives.entrySet().removeIf(entry -> entry.getValue().equals(runId));
        usedRevives.removeIf(key -> key.startsWith(runId + ":"));
    }

    @EventHandler
    public synchronized void onDungeonParticipantJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        restoreInstanceReturn(player);
        if (player.getWorld().getName().startsWith("pb-dungeon-")
                && instanceLeases.values().stream().noneMatch(lease ->
                lease.worldName().equals(player.getWorld().getName()))) {
            Location fallback = Bukkit.getWorlds().stream()
                    .filter(world -> !isManagedDungeonWorld(world))
                    .map(this::safeNonManagedWorldSpawn)
                    .filter(java.util.Objects::nonNull)
                    .findFirst().orElse(null);
            if (fallback != null && player.teleport(fallback)) {
                player.sendMessage(LEGACY_YELLOW
                        + "Your previous dungeon instance needs staff recovery. You were moved to a safe, already-loaded world spawn.");
            } else {
                plugin.getLogger().warning("[Dungeon Instances] No safe, already-loaded fallback spawn is available for participant "
                        + player.getUniqueId() + "; they remain in place pending recovery.");
            }
        }
        for (var run : runs.activeRuns()) {
            if (!run.participants().contains(player.getUniqueId())) continue;
            Player leader = Bukkit.getPlayer(run.leader());
            Long disconnectedAt = disconnectedParticipants.remove(player.getUniqueId());
            if (disconnectedAt != null && DungeonReconnectRules.graceExpired(
                    disconnectedAt, System.currentTimeMillis())) {
                runs.leave(run.id(), player.getUniqueId(), System.currentTimeMillis());
                persistRunState();
                restoreInstanceReturn(player);
                player.sendMessage(LEGACY_YELLOW + "Your 120-second dungeon reconnect period expired; you have been removed from that run.");
                continue;
            }
            if (disconnectedAt != null) {
                player.sendMessage(LEGACY_GREEN + "You rejoined within the dungeon reconnect grace period. Return to your group.");
            } else if (leader != null && leader.isOnline()
                    && leader.getWorld().equals(player.getWorld())
                    && leader.getLocation().distanceSquared(player.getLocation()) <= 32.0D * 32.0D) {
                player.sendMessage(LEGACY_GREEN + "You have rejoined your dungeon group. Stay near the leader.");
            } else {
                player.sendMessage(LEGACY_YELLOW + "Your dungeon group is still active. Return to its leader to rejoin before the session expires.");
            }
        }
    }

    @EventHandler
    public synchronized void onQuit(PlayerQuitEvent event) {
        UUID playerId = event.getPlayer().getUniqueId();
        for (var run : runs.activeRuns()) {
            if (!run.participants().contains(playerId)) continue;
            if (!run.leader().equals(playerId)) {
                disconnectedParticipants.put(playerId, System.currentTimeMillis());
                notifyParticipants(run, LEGACY_YELLOW + event.getPlayer().getName()
                        + " disconnected and has 120 seconds to rejoin this dungeon.");
                continue;
            }
            runs.leave(run.id(), playerId, System.currentTimeMillis());
            cleanupRun(run.id());
            notifyParticipants(run, LEGACY_YELLOW + "The dungeon leader disconnected; the run was cancelled.");
        }
    }

    @EventHandler
    public synchronized void onChunkLoad(ChunkLoadEvent event) {
        for (Entity entity : event.getChunk().getEntities()) {
            String runId = entity.getPersistentDataContainer().get(runKey, PersistentDataType.STRING);
            if (runId != null && !isActive(runId)) entity.remove();
        }
    }

    public synchronized void tick() {
        if (closed) return;
        long now = System.currentTimeMillis();
        boolean participantChanges = false;
        var disconnected = new ArrayList<>(disconnectedParticipants.entrySet());
        for (var entry : disconnected) {
            if (!DungeonReconnectRules.graceExpired(entry.getValue(), now)) continue;
            String runId = runs.activeRuns().stream()
                    .filter(run -> run.participants().contains(entry.getKey()))
                    .map(DungeonRunCoordinator.Snapshot::id).findFirst().orElse(null);
            disconnectedParticipants.remove(entry.getKey());
            if (runId != null && runs.leave(runId, entry.getKey(), now)) {
                participantChanges = true;
                notifyParticipants(runs.snapshot(runId),
                        LEGACY_YELLOW + "A disconnected participant's 120-second reconnect period expired; they were removed from this run.");
            }
        }
        if (participantChanges) persistRunState();
        for (var expired : runs.expire(now)) {
            cleanupRun(expired.id());
            notifyParticipants(expired, LEGACY_YELLOW + "The dungeon session timed out and was safely closed.");
        }
        for (var run : runs.activeRuns()) {
            Set<UUID> tracked = waveEntities.get(run.id());
            if (tracked == null || tracked.isEmpty()) {
                runs.fail(run.id(), now);
                cleanupRun(run.id());
                continue;
            }
            for (UUID entityId : new ArrayList<>(tracked)) {
                Entity entity = Bukkit.getEntity(entityId);
                if (entity == null || !entity.isValid() || entity.isDead()) {
                    runs.fail(run.id(), now);
                    cleanupRun(run.id());
                    notifyParticipants(run, LEGACY_RED + "A dungeon encounter was interrupted; no reward was issued.");
                    break;
                }
            }
        }
    }

    private boolean isActive(String runId) {
        var run = runs.snapshot(runId);
        return run != null && run.state() == DungeonRunCoordinator.State.ACTIVE;
    }

    private int activeMobCount() {
        return waveEntities.values().stream().mapToInt(Set::size).sum();
    }

    private void notifyParticipants(DungeonRunCoordinator.Snapshot run, String message) {
        if (run == null) return;
        for (UUID participantId : run.participants()) {
            Player participant = Bukkit.getPlayer(participantId);
            if (participant != null) participant.sendMessage(message);
        }
    }

    private void cleanupRun(String runId) {
        clearReviveState(runId);
        var run = runs.snapshot(runId);
        if (run != null && run.state() != DungeonRunCoordinator.State.COMPLETED) {
            objectives.fail(runId, System.currentTimeMillis());
            try { encounters.complete(runId + ":wave:" + (run.wave() + 1), EncounterDirector.State.CANCELLED); }
            catch (RuntimeException failure) {
                plugin.getLogger().warning("Interrupted dungeon encounter could not be closed: " + failure.getMessage());
            }
        }
        Set<UUID> ids = waveEntities.remove(runId);
        if (ids != null) removeEntities(ids);
        releaseDungeonInstance(runId, run);
        persistRunState();
    }

    private void removeEntities(Set<UUID> ids) {
        for (UUID id : ids) {
            Entity entity = Bukkit.getEntity(id);
            if (entity != null) entity.remove();
        }
    }

    /** Removes only plugin-tagged dungeon mobs after restart, even when storage disables the feature. */
    public static void cleanupOrphanedEntities() {
        NamespacedKey key = com.platinum.core.persistence.PersistentDataKeys.key("dungeon_run_id");
        for (World world : Bukkit.getWorlds()) {
            for (Entity entity : world.getEntities()) {
                if (entity.getPersistentDataContainer().has(key, PersistentDataType.STRING)) entity.remove();
            }
        }
    }

    @Override
    public synchronized void close() {
        if (closed) return;
        closed = true;
        List<String> active = runs.activeRuns().stream().map(DungeonRunCoordinator.Snapshot::id).toList();
        runs.interruptAll(System.currentTimeMillis());
        active.forEach(this::cleanupRun);
        cleanupOrphanedEntities();
    }
    /**
     * Optional isolated-world route. It is deliberately fail-closed: when the
     * instance switch is on, a missing template/provider never falls back to shared terrain.
     */
    private boolean prepareDungeonInstance(DungeonRunCoordinator.Snapshot run, List<Player> participants) {
        if (!plugin.getConfig().getBoolean("core.dungeons.instances.enabled", false)) return true;
        if (run == null || participants == null || participants.isEmpty() || instanceReturnStore == null) {
            plugin.getLogger().warning("[Dungeon Instances] Durable participant return storage is unavailable; run refused.");
            return false;
        }
        com.platinum.core.dungeon.BukkitDungeonInstanceWorldProvider provider;
        com.platinum.core.dungeon.DungeonInstanceLeaseRegistry registry;
        try {
            provider = plugin.getDungeonInstanceWorldProvider();
            registry = plugin.getDungeonInstanceLeaseRegistry();
        } catch (RuntimeException unavailable) {
            plugin.getLogger().warning("[Dungeon Instances] Enabled but provider is unavailable; run refused.");
            return false;
        }
        String templateId = plugin.getConfig().getString(
                "core.dungeons.instances.template-" + run.dungeonId(), "").trim();
        if (templateId.isBlank()) {
            plugin.getLogger().warning("[Dungeon Instances] No template is configured for " + run.dungeonId() + ".");
            return false;
        }

        String leaseId = UUID.randomUUID().toString();
        com.platinum.core.dungeon.DungeonInstanceLeaseRules.Lease lease = null;
        List<Player> moved = new ArrayList<>();
        try {
            lease = registry.reserve(leaseId, run.id(), templateId,
                    Math.min(DungeonRunCoordinator.MAXIMUM_PARTICIPANTS, participants.size()),
                    System.currentTimeMillis(), com.platinum.core.dungeon.DungeonInstanceLeaseRules.MAX_LEASE_MILLIS);
            if (lease == null) return false;
            World world = provider.createAndLoad(lease, System.currentTimeMillis());
            if (world == null) return false;
            instanceLeases.put(run.id(), lease);
            Location spawn = safeInstanceSpawn(world);
            if (spawn == null) {
                releasePreparedInstance(provider, lease, world);
                return false;
            }
            for (int index = 0; index < participants.size(); index++) {
                Player participant = participants.get(index);
                Location destination = spawn.clone().add((index % 3) - 1, 0, index / 3);
                Location original = participant.getLocation().clone();
                if (!safeInstancePosition(destination)
                        || !persistInstanceReturn(participant, run.id(), leaseId, original)) {
                    rollbackInstanceEntry(provider, lease, world, moved);
                    return false;
                }
                if (!participant.teleport(destination,
                        org.bukkit.event.player.PlayerTeleportEvent.TeleportCause.PLUGIN)) {
                    clearInstanceReturn(participant.getUniqueId());
                    rollbackInstanceEntry(provider, lease, world, moved);
                    return false;
                }
                moved.add(participant);
            }
            if (!provider.markInUse(leaseId, System.currentTimeMillis())) {
                rollbackInstanceEntry(provider, lease, world, moved);
                return false;
            }
            var activeLease = registry.snapshots().stream()
                    .filter(item -> item.leaseId().equals(leaseId)).findFirst().orElse(null);
            if (activeLease == null) {
                rollbackInstanceEntry(provider, lease, world, moved);
                return false;
            }
            instanceLeases.put(run.id(), activeLease);
            return true;
        } catch (IOException | RuntimeException | LinkageError failure) {
            rollbackInstanceEntry(provider, lease, Bukkit.getWorld(
                    lease == null ? "" : lease.worldName()), moved);
            plugin.getLogger().warning("[Dungeon Instances] Instance preparation failed closed: "
                    + failure.getMessage());
            return false;
        }
    }

    private void rollbackInstanceEntry(
            com.platinum.core.dungeon.BukkitDungeonInstanceWorldProvider provider,
            com.platinum.core.dungeon.DungeonInstanceLeaseRules.Lease lease,
            World world, List<Player> moved) {
        for (Player participant : moved) {
            Location original = instanceReturnLocations.get(participant.getUniqueId());
            if (original != null && participant.isOnline() && participant.teleport(original)) {
                clearInstanceReturn(participant.getUniqueId());
            }
        }
        if (lease != null) releasePreparedInstance(provider, lease, world);
    }

    private void releasePreparedInstance(
            com.platinum.core.dungeon.BukkitDungeonInstanceWorldProvider provider,
            com.platinum.core.dungeon.DungeonInstanceLeaseRules.Lease lease, World world) {
        try {
            if (world != null) {
                if (!world.getPlayers().isEmpty()) return;
                for (Entity entity : new ArrayList<>(world.getEntities())) {
                    if (!(entity instanceof Player)) entity.remove();
                }
            }
            if (provider.release(lease)) {
                instanceLeases.entrySet().removeIf(entry -> entry.getValue().leaseId().equals(lease.leaseId()));
            }
        } catch (IOException | RuntimeException cleanupFailure) {
            plugin.getLogger().warning("[Dungeon Instances] Failed staging cleanup remains reserved for review: "
                    + cleanupFailure.getMessage());
        }
    }

    private boolean persistInstanceReturn(Player player, String runId, String leaseId, Location original) {
        if (instanceReturnStore == null || player == null || original == null || original.getWorld() == null) return false;
        World world = original.getWorld();
        if (isManagedDungeonWorld(world)) return false;
        var point = new DungeonInstanceReturnStore.ReturnPoint(player.getUniqueId(), runId, leaseId,
                world.getUID(), world.getName(), original.getX(), original.getY(), original.getZ(),
                original.getYaw(), original.getPitch());
        try {
            instanceReturnStore.put(point);
            instanceReturnRecords.put(player.getUniqueId(), point);
            instanceReturnRuns.put(player.getUniqueId(), runId);
            instanceReturnLocations.put(player.getUniqueId(), original.clone());
            return true;
        } catch (IOException | RuntimeException failure) {
            plugin.getLogger().warning("[Dungeon Instances] Could not persist a participant return point; entry refused: "
                    + failure.getMessage());
            return false;
        }
    }

    private Location resolveReturnLocation(DungeonInstanceReturnStore.ReturnPoint point) {
        if (point == null) return null;
        World world = Bukkit.getWorld(point.worldId());
        if (world == null) world = Bukkit.getWorld(point.worldName());
        if (world == null || isManagedDungeonWorld(world) || !world.getUID().equals(point.worldId())) return null;
        return new Location(world, point.x(), point.y(), point.z(), point.yaw(), point.pitch());
    }

    private Location safeReturnLocation(DungeonInstanceReturnStore.ReturnPoint point) {
        Location original = resolveReturnLocation(point);
        if (original != null) return original;
        return Bukkit.getWorlds().stream()
                .filter(world -> !isManagedDungeonWorld(world))
                .map(this::safeNonManagedWorldSpawn)
                .filter(java.util.Objects::nonNull)
                .findFirst().orElse(null);
    }

    /**
     * Resolve a fallback only inside an already-loaded chunk. Never force-load
     * a chunk during recovery, and reject liquid, hazardous or obstructed feet/head space.
     */
    private Location safeNonManagedWorldSpawn(World world) {
        if (world == null || isManagedDungeonWorld(world)) return null;
        Location spawn = world.getSpawnLocation();
        int x = spawn.getBlockX();
        int z = spawn.getBlockZ();
        if (!world.isChunkLoaded(x >> 4, z >> 4)) return null;
        int y = Math.max(world.getHighestBlockYAt(x, z) + 1, spawn.getBlockY());
        Location candidate = new Location(world, x + 0.5D, y, z + 0.5D,
                spawn.getYaw(), spawn.getPitch());
        return safeInstancePosition(candidate) ? candidate : null;
    }

    private void clearInstanceReturn(UUID playerId) {
        if (playerId == null) return;
        try {
            if (instanceReturnStore != null) instanceReturnStore.remove(playerId);
            instanceReturnRecords.remove(playerId);
            instanceReturnRuns.remove(playerId);
            instanceReturnLocations.remove(playerId);
        } catch (IOException | RuntimeException failure) {
            plugin.getLogger().severe("[Dungeon Instances] Participant was returned, but its durable return record could not be cleared; it will be reconciled on next join: "
                    + failure.getMessage());
        }
    }

    private Location safeInstanceSpawn(World world) {
        if (world == null) return null;
        Location spawn = world.getSpawnLocation();
        int x = spawn.getBlockX(), z = spawn.getBlockZ();
        // Do not trigger an implicit chunk load while resolving an instance spawn.
        if (!world.isChunkLoaded(x >> 4, z >> 4)) return null;
        int y = Math.max(world.getHighestBlockYAt(x, z) + 1, spawn.getBlockY());
        Location candidate = new Location(world, x + 0.5D, y, z + 0.5D, spawn.getYaw(), spawn.getPitch());
        return safeInstancePosition(candidate) ? candidate : null;
    }

    private boolean safeInstancePosition(Location location) {
        if (location == null || location.getWorld() == null) return false;
        World world = location.getWorld();
        int x = location.getBlockX(), y = location.getBlockY(), z = location.getBlockZ();
        if (!world.isChunkLoaded(x >> 4, z >> 4) || y <= world.getMinHeight() || y + 1 >= world.getMaxHeight()) return false;
        Block floor = world.getBlockAt(x, y - 1, z);
        Block feet = world.getBlockAt(x, y, z);
        Block head = world.getBlockAt(x, y + 1, z);
        return floor.getType().isSolid() && !floor.isLiquid() && feet.isPassable()
                && head.isPassable() && !feet.isLiquid() && !head.isLiquid()
                && !hazardous(floor.getType()) && !hazardous(feet.getType()) && !hazardous(head.getType());
    }

    private void restoreInstanceReturn(Player player) {
        if (!player.isOnline()) return;
        UUID playerId = player.getUniqueId();
        var point = instanceReturnRecords.get(playerId);
        if (point == null && instanceReturnStore != null) point = instanceReturnStore.get(playerId);
        if (point == null) return;
        String runId = point.runId();
        Location original = safeReturnLocation(point);
        if (original == null) {
            plugin.getLogger().warning("[Dungeon Instances] No safe return world is loaded for participant " + playerId + "; durable return point retained.");
            return;
        }
        var run = runs.snapshot(runId);
        if (run != null && run.state() == DungeonRunCoordinator.State.ACTIVE
                && run.participants().contains(player.getUniqueId())) {
            var lease = instanceLeases.get(runId);
            World instanceWorld = lease == null ? null : Bukkit.getWorld(lease.worldName());
            if (instanceWorld != null && !player.getWorld().equals(instanceWorld)) {
                player.teleport(instanceWorld.getSpawnLocation());
            }
            return;
        }
        if (!player.teleport(original)) return;
        clearInstanceReturn(playerId);
        if (run != null) releaseDungeonInstance(runId, run);
    }

    private void releaseDungeonInstance(String runId, DungeonRunCoordinator.Snapshot run) {
        var lease = instanceLeases.get(runId);
        if (lease == null || run == null) return;
        for (UUID participantId : run.participants()) {
            Player participant = Bukkit.getPlayer(participantId);
            var point = instanceReturnRecords.get(participantId);
            if (point == null && instanceReturnStore != null) point = instanceReturnStore.get(participantId);
            if (point != null && (participant == null || !participant.isOnline())) {
                // Keep the world reserved until the offline participant can be returned.
                return;
            }
            if (participant != null && participant.isOnline() && participant.isDead()) return;
            if (participant != null && participant.isOnline() && point != null) {
                if (participant.getWorld().getName().equals(lease.worldName())) {
                    Location original = safeReturnLocation(point);
                    if (original == null || !participant.teleport(original)) return;
                } else if (isManagedDungeonWorld(participant.getWorld())) {
                    return;
                }
                clearInstanceReturn(participantId);
            }
        }
        World world = Bukkit.getWorld(lease.worldName());
        if (world != null && !world.getPlayers().isEmpty()) return;
        try {
            // Remove remaining non-player entities from this disposable instance only.
            if (world != null) for (Entity entity : new ArrayList<>(world.getEntities())) {
                if (!(entity instanceof Player)) entity.remove();
            }
            var current = plugin.getDungeonInstanceLeaseRegistry().snapshots().stream()
                    .filter(item -> item.leaseId().equals(lease.leaseId())).findFirst().orElse(null);
            if (current != null && plugin.getDungeonInstanceWorldProvider().release(current)) {
                instanceLeases.remove(runId);
            }
        } catch (IOException | RuntimeException failure) {
            plugin.getLogger().warning("[Dungeon Instances] Release remains safely pending for " + runId
                    + ": " + failure.getMessage());
        }
    }

    private boolean featureEnabled(String featureId) {
        var registry = plugin.getModuleRegistry();
        return registry != null && registry.isFeatureEnabled(featureId);
    }

}
