package com.platinum.core.spawn;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

import com.platinum.Platinum;
import com.platinum.core.setup.ServerSetupSnapshot;
import com.platinum.core.module.ModuleContext;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.block.BlockFace;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.NamespacedKey;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.TileState;
import org.bukkit.entity.Villager;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Projectile;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockCanBuildEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerBucketFillEvent;
import org.bukkit.event.block.BlockBurnEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.bukkit.event.block.BlockFromToEvent;
import org.bukkit.event.block.BlockSpreadEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityTargetLivingEntityEvent;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Versioned, air-only spawn-village blueprint manager.
 * The configured editing cuboid is protected from ordinary building; only
 * Platinum developers can enter edit mode. Applying a blueprint never
 * overwrites an existing non-air block or a tile entity.
 */
public final class SpawnVillageService implements Listener {
    public record Bounds(World world, int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
        public boolean contains(Location location) {
            return location != null && location.getWorld() != null
                    && world.getUID().equals(location.getWorld().getUID())
                    && location.getBlockX() >= minX && location.getBlockX() <= maxX
                    && location.getBlockY() >= minY && location.getBlockY() <= maxY
                    && location.getBlockZ() >= minZ && location.getBlockZ() <= maxZ;
        }
        /** The hub's protection footprint spans the full world height. */
        public boolean containsFootprint(Location location) {
            return location != null && location.getWorld() != null
                    && world.getUID().equals(location.getWorld().getUID())
                    && location.getBlockX() >= minX && location.getBlockX() <= maxX
                    && location.getBlockZ() >= minZ && location.getBlockZ() <= maxZ;
        }
        public boolean intersectsChunk(World targetWorld,int chunkX,int chunkZ){
            if(targetWorld==null||!world.getUID().equals(targetWorld.getUID()))return false;
            int chunkMinX=chunkX<<4,chunkMaxX=chunkMinX+15,chunkMinZ=chunkZ<<4,chunkMaxZ=chunkMinZ+15;
            return minX<=chunkMaxX&&maxX>=chunkMinX&&minZ<=chunkMaxZ&&maxZ>=chunkMinZ;
        }
        public long volume() {
            return SpawnVillageRegionRules.volume(minX,minY,minZ,maxX,maxY,maxZ);
        }
    }
    public record Result(boolean success, String message, int affected) { }
    private record Change(String world, int x, int y, int z, String before, String after) { }
    private static final int MAX_BLUEPRINT_BLOCKS = 32_768;
    private static final int MAX_HISTORY = 500;
    private static final int MAX_VERSIONS = 20;

    private final Platinum plugin;
    private final ModuleContext moduleContext;
    private final File blueprintFile;
    private final File backupFile;
    private final NamespacedKey npcRoleKey;
    private final NamespacedKey regionWandKey;
    private final Map<UUID,Location> cornerOne=new HashMap<>();
    private final Map<UUID,Location> cornerTwo=new HashMap<>();
    private final Set<UUID> editing = new HashSet<>();
    private final Map<UUID, Deque<Change>> undo = new HashMap<>();
    private final Map<UUID, Deque<Change>> redo = new HashMap<>();
    private final Map<UUID, List<Change>> sessionChanges = new HashMap<>();
    private final Map<UUID,Long> lastActivityNanos = new HashMap<>();
    private record Preview(int version,String regionSignature) { }
    private final Map<UUID,Preview> previewedVersion = new HashMap<>();
    private final Map<UUID,ApplyJob> applyJobs = new HashMap<>();
    private record ApplyPlacement(UUID player,UUID world,int x,int y,int z) { }
    private final Set<ApplyPlacement> applyingPlacements = new HashSet<>();
    private record AppliedBlock(World world,int x,int y,int z,String before,String after) { }
    private final class ApplyJob {
        private final Player actor; private final int version; private final Bounds region;
        private final List<Map<?,?>> blocks; private final List<AppliedBlock> applied=new ArrayList<>();
        private final int perTick; private int index; private int skipped; private BukkitTask task;
        private ApplyJob(Player actor,int version,Bounds region,List<Map<?,?>> blocks,int perTick){this.actor=actor;this.version=version;this.region=region;this.blocks=blocks;this.perTick=perTick;}
        private void tick(){
            if(!plugin.getCapabilityService().allows(actor,"developer.spawn.edit")){finish(false,new IllegalStateException("developer permission revoked"));return;}
            int processed=0;
            try{
                while(index<blocks.size()&&processed<perTick){
                    Map<?,?> row=blocks.get(index++);processed++;
                    int x=region.minX()+number(row.get("x")),y=region.minY()+number(row.get("y")),z=region.minZ()+number(row.get("z"));
                    if(x<region.minX()||x>region.maxX()||y<region.minY()||y>region.maxY()||z<region.minZ()||z>region.maxZ()){skipped++;continue;}
                    Object raw=row.get("data");if(!(raw instanceof String data)){skipped++;continue;}
                    if(!region.world().isChunkLoaded(x>>4,z>>4)){skipped++;continue;}
                    Location targetLocation=new Location(region.world(),x,y,z);
                    if(!region.world().getWorldBorder().isInside(targetLocation)){skipped++;continue;}
                    if(plugin.getConfig().getBoolean("core.modules.properties.enabled",true)&&featureEnabled("properties.core")){
                        try{if(plugin.getPropertyModule().service().claimAt(targetLocation)!=null){skipped++;continue;}}
                        catch(RuntimeException unavailable){throw new IllegalStateException("Property protection status is unavailable; refusing to modify the spawn region.",unavailable);}
                    }
                    Block block=region.world().getBlockAt(x,y,z);
                    if(!block.getType().isAir()||block.getState() instanceof TileState){skipped++;continue;}
                    org.bukkit.block.data.BlockData desired=Bukkit.createBlockData(data);
                    if(desired.getMaterial().isAir()){skipped++;continue;}
                    String before=block.getBlockData().getAsString();
                    int spawnRadius=Bukkit.getSpawnRadius();Location worldSpawn=region.world().getSpawnLocation();
                    boolean inVanillaSpawnProtection=spawnRadius>0&&!actor.isOp()
                            &&Math.abs(x-worldSpawn.getBlockX())<=spawnRadius
                            &&Math.abs(z-worldSpawn.getBlockZ())<=spawnRadius;
                    boolean vanillaCanBuild=!inVanillaSpawnProtection;
                    ApplyPlacement marker=new ApplyPlacement(actor.getUniqueId(),region.world().getUID(),x,y,z);
                    applyingPlacements.add(marker);
                    try{
                        BlockCanBuildEvent buildEvent=new BlockCanBuildEvent(block,actor,desired,vanillaCanBuild,EquipmentSlot.HAND);
                        Bukkit.getPluginManager().callEvent(buildEvent);
                        if(!buildEvent.isBuildable()){skipped++;continue;}
                        BlockPlaceEvent placeEvent=new BlockPlaceEvent(block,block.getState(),block.getRelative(BlockFace.DOWN),
                                new ItemStack(desired.getMaterial()),actor,buildEvent.isBuildable(),EquipmentSlot.HAND);
                        Bukkit.getPluginManager().callEvent(placeEvent);
                        if(placeEvent.isCancelled()||!placeEvent.canBuild()||!block.getType().isAir()){skipped++;continue;}
                        block.setBlockData(desired,false);
                        applied.add(new AppliedBlock(region.world(),x,y,z,before,desired.getAsString()));
                    }finally{applyingPlacements.remove(marker);}
                }
                if(index>=blocks.size())finish(true,null);
            }catch(RuntimeException|LinkageError failure){finish(false,failure);}
        }
        private void finish(boolean success,Throwable failure){
            if(task!=null){moduleContext.cancelTask(task);task=null;}applyJobs.remove(actor.getUniqueId());
            if(!success){int reverted=rollback(applied);audit(actor,"spawn_village.blueprint.apply","version:"+version,"FAILED",
                    "applied:"+applied.size()+"; reverted:"+reverted+"; cause:"+(failure==null?"unknown":failure.getClass().getSimpleName()));
                actor.sendMessage("§cVillage apply failed. Reverted "+reverted+" of "+applied.size()+" block changes; inspect diagnostics if any block could not be restored.");
            }else{audit(actor,"spawn_village.blueprint.apply","version:"+version,"SUCCESS","applied:"+applied.size()+"; skipped:"+skipped+"; air-only; per-tick:"+perTick);
                actor.sendMessage("§aVillage blueprint v"+version+" applied: "+applied.size()+" block(s); "+skipped+" occupied/invalid positions skipped.");}
        }
    }

    public SpawnVillageService(ModuleContext moduleContext) {
        this.moduleContext = java.util.Objects.requireNonNull(moduleContext, "moduleContext");
        this.plugin = (Platinum) moduleContext.plugin();
        File directory = new File(plugin.getDataFolder(), "spawn-village");
        this.blueprintFile = new File(directory, "blueprints.yml");
        this.backupFile = new File(directory, "blueprints.yml.bak");
        this.npcRoleKey = com.platinum.core.persistence.PersistentDataKeys.key("spawn_npc_role");
        this.regionWandKey = com.platinum.core.persistence.PersistentDataKeys.key("spawn_region_wand");
    }

    public boolean enabled() {
        return featureEnabled("spawn-village.core");
    }

    public Bounds bounds() {
        String worldName = plugin.getConfig().getString("core.spawn-village.region.world", "");
        World world = Bukkit.getWorld(worldName == null ? "" : worldName);
        if (world == null) return null;
        int minX = plugin.getConfig().getInt("core.spawn-village.region.min-x", 0);
        int minY = plugin.getConfig().getInt("core.spawn-village.region.min-y", 0);
        int minZ = plugin.getConfig().getInt("core.spawn-village.region.min-z", 0);
        int maxX = plugin.getConfig().getInt("core.spawn-village.region.max-x", -1);
        int maxY = plugin.getConfig().getInt("core.spawn-village.region.max-y", -1);
        int maxZ = plugin.getConfig().getInt("core.spawn-village.region.max-z", -1);
        if (maxX < minX || maxY < minY || maxZ < minZ
                || !SpawnVillageRegionRules.withinWorldHeight(minY,maxY,world.getMinHeight(),world.getMaxHeight())) return null;
        int configuredLimit = Math.max(64, Math.min(MAX_BLUEPRINT_BLOCKS,
                plugin.getConfig().getInt("core.spawn-village.maximum-blueprint-blocks", MAX_BLUEPRINT_BLOCKS)));
        if (!SpawnVillageRegionRules.withinLimit(minX,minY,minZ,maxX,maxY,maxZ,configuredLimit)) return null;
        Bounds bounds = new Bounds(world, minX, minY, minZ, maxX, maxY, maxZ);
        return bounds;
    }

    public boolean isEditing(UUID playerId) { return editing.contains(playerId); }
    private void touch(UUID playerId){lastActivityNanos.put(playerId,System.nanoTime());}
    public void expireIdleSessions(){
        long timeout=Math.max(30,Math.min(3600,plugin.getConfig().getInt("core.spawn-village.edit-idle-timeout-seconds",600)))*1_000_000_000L;
        long now=System.nanoTime();
        for(UUID id:new ArrayList<>(editing)){
            Player player=Bukkit.getPlayer(id);if(player==null)continue;
            if(!plugin.getCapabilityService().allows(player,"developer.spawn.edit")){endEditSession(player,"developer permission was revoked");continue;}
            if(now-lastActivityNanos.getOrDefault(id,now)>=timeout)endEditSession(player,"Edit Mode timed out after inactivity");
        }
    }
    private void endEditSession(Player player,String reason){
        UUID id=player.getUniqueId();List<Change> pending=sessionChanges.get(id);int reverted=0;
        if(pending!=null)for(int i=pending.size()-1;i>=0;i--)if(applyChange(pending.get(i),true))reverted++;
        audit(player,"spawn_village.edit.auto_end","edit-session","SUCCESS",reason+"; reverted:"+reverted);
        editing.remove(id);undo.remove(id);redo.remove(id);sessionChanges.remove(id);lastActivityNanos.remove(id);
        player.sendMessage("§e"+reason+". Unsaved edits were reverted ("+reverted+" block(s)).");
    }
    public int pendingChanges(UUID playerId) { return sessionChanges.getOrDefault(playerId,List.of()).size(); }
    public String regionSummary(){Bounds b=bounds();return b==null?"Not configured":b.world().getName()+" | X "+b.minX()+".."+b.maxX()+" | Y "+b.minY()+".."+b.maxY()+" | Z "+b.minZ()+".."+b.maxZ();}
    /**
     * Saves the server arrival point independently of the optional village-builder region.
     * The spawn must still be inside the world border, in an already-loaded chunk,
     * and have a safe floor plus two clear blocks above it.
     */
    public Result setServerSpawn(Player actor){
        if(!plugin.getCapabilityService().allows(actor,"developer.spawn.edit"))return new Result(false,"Developer permission is required.",0);
        Location l=actor.getLocation();if(!safeSpawnLocation(l))return new Result(false,"Choose a safe arrival point in a loaded chunk, with solid ground and two clear blocks above it.",0);
        String path="core.spawn-village.spawn-location.";
        Map<String,Object> previous=new HashMap<>();
        for(String key:List.of("world","x","y","z","yaw","pitch"))previous.put(key,plugin.getConfig().get(path+key));
        plugin.getConfig().set(path+"world",l.getWorld().getName());plugin.getConfig().set(path+"x",l.getX());
        plugin.getConfig().set(path+"y",l.getY());plugin.getConfig().set(path+"z",l.getZ());
        plugin.getConfig().set(path+"yaw",l.getYaw());plugin.getConfig().set(path+"pitch",l.getPitch());
        try{plugin.saveConfig();}
        catch(RuntimeException failure){previous.forEach((key,value)->plugin.getConfig().set(path+key,value));return new Result(false,"Server spawn could not be saved.",0);}
        audit(actor,"spawn_village.spawn.set","spawn","SUCCESS",l.toString());
        return new Result(true,"Server spawn saved at your current location.",0);
    }
    private SpawnMode configuredSpawnMode(){
        return SpawnMode.fromConfig(plugin.getConfig().getString("core.spawn-village.mode","WORLD_SPAWN"));
    }

    /**
     * Read-only live-world validation for a proposed setup snapshot. It never
     * loads chunks or changes the world; an unloaded, hazardous, obstructed or
     * out-of-border destination is rejected.
     */
    public boolean isConfiguredArrivalSafe(ServerSetupSnapshot snapshot) {
        if (snapshot == null || !enabled()) return false;
        try {
            String worldName = snapshot.valueOf("core.spawn-village.spawn-location.world");
            if (worldName == null || worldName.isBlank()) return false;
            World world = Bukkit.getWorld(worldName);
            if (world == null) return false;
            double x = Double.parseDouble(snapshot.valueOf("core.spawn-village.spawn-location.x"));
            double y = Double.parseDouble(snapshot.valueOf("core.spawn-village.spawn-location.y"));
            double z = Double.parseDouble(snapshot.valueOf("core.spawn-village.spawn-location.z"));
            float yaw = (float) Double.parseDouble(snapshot.valueOf("core.spawn-village.spawn-location.yaw"));
            float pitch = (float) Double.parseDouble(snapshot.valueOf("core.spawn-village.spawn-location.pitch"));
            if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z)
                    || !Float.isFinite(yaw) || !Float.isFinite(pitch)) return false;
            return safeSpawnLocation(new Location(world, x, y, z, yaw, pitch));
        } catch (RuntimeException invalid) {
            return false;
        }
    }

    private Location configuredArrival(Player player){
        if(player==null)return null;
        SpawnMode mode=configuredSpawnMode();
        if(!mode.usesConfiguredLocation())return null;
        String path="core.spawn-village.spawn-location.";
        String worldName=plugin.getConfig().getString(path+"world","");
        if(!SpawnVillageSafetyRules.hasConfiguredSpawn(worldName,plugin.getConfig().contains(path+"x")))return null;
        World world=Bukkit.getWorld(worldName);
        if(world==null)return null;
        Location target=new Location(world,plugin.getConfig().getDouble(path+"x"),plugin.getConfig().getDouble(path+"y"),
                plugin.getConfig().getDouble(path+"z"),(float)plugin.getConfig().getDouble(path+"yaw"),
                (float)plugin.getConfig().getDouble(path+"pitch"));
        return safeSpawnLocation(target)?target:null;
    }

    public boolean teleportToSpawn(Player player){
        if(player==null||!enabled())return false;
        SpawnMode mode=configuredSpawnMode();
        Location target=mode.usesConfiguredLocation()?configuredArrival(player):player.getWorld().getSpawnLocation();
        if(!safeSpawnLocation(target))return false;
        String message=mode==SpawnMode.VILLAGE_HUB
                ?"§aYou arrived at the Platinum Survival hub."
                :"§aYou arrived at the server spawn.";
        return plugin.getTeleportCountdownService().begin(player, target,
                message, () -> safeSpawnLocation(target), null);
    }

    /**
     * Explicit menu travel to the configured Kingdom Hub. This deliberately does
     * not change first-join or respawn routing: players choose when to visit.
     */
    public boolean teleportToHub(Player player){
        if(player==null||!enabled())return false;
        String path="core.spawn-village.spawn-location.";
        String worldName=plugin.getConfig().getString(path+"world","");
        if(!SpawnVillageSafetyRules.hasConfiguredSpawn(worldName,plugin.getConfig().contains(path+"x")))return false;
        World world=Bukkit.getWorld(worldName);
        if(world==null)return false;
        Location target=new Location(world,plugin.getConfig().getDouble(path+"x"),
                plugin.getConfig().getDouble(path+"y"),plugin.getConfig().getDouble(path+"z"),
                (float)plugin.getConfig().getDouble(path+"yaw"),(float)plugin.getConfig().getDouble(path+"pitch"));
        if(!safeSpawnLocation(target))return false;
        return plugin.getTeleportCountdownService().begin(player,target,
                "§aYou arrived at the Platinum Kingdom Hub.",
                ()->safeSpawnLocation(target),null);
    }

    @EventHandler(priority=EventPriority.MONITOR)
    public void onFirstJoin(PlayerJoinEvent event){
        Player player=event.getPlayer();
        if(!configuredSpawnMode().shouldRouteFirstJoin(player.hasPlayedBefore()))return;
        moduleContext.runTaskLater(()->{
            if(!player.isOnline())return;
            Location target=configuredArrival(player);
            if(target==null)return; // Keep the vanilla first-join location if the custom point is unavailable.
            if(player.teleport(target)){
                player.sendMessage(configuredSpawnMode()==SpawnMode.VILLAGE_HUB
                        ?"§aWelcome! You have arrived at the Platinum Survival hub."
                        :"§aWelcome! You have arrived at the server spawn.");
            }
        },0L);
    }

    @EventHandler(priority=EventPriority.HIGHEST)
    public void onRespawn(PlayerRespawnEvent event){
        if(!SpawnRespawnMode.fromConfig(plugin.getConfig().getString(
                "core.spawn-village.respawn-mode","WORLD_DEFAULT")).usesConfiguredLocation())return;
        if(!configuredSpawnMode().usesConfiguredLocation())return;
        Location target=configuredArrival(event.getPlayer());
        if(target!=null)event.setRespawnLocation(target);
        // An unavailable custom destination leaves Bukkit's original respawn point untouched.
    }

    private boolean safeSpawnLocation(Location location){
        if(location==null||location.getWorld()==null)return false;
        World world=location.getWorld();
        if(!SpawnVillageSafetyRules.isValidArrivalPosition(location.getX(),location.getY(),location.getZ(),
                world.getMinHeight(),world.getMaxHeight()))return false;
        // Never load a chunk merely to validate a configured arrival point.
        if(!world.isChunkLoaded(location.getBlockX()>>4,location.getBlockZ()>>4)
                ||!world.getWorldBorder().isInside(location))return false;
        Block feet=location.getBlock(),head=location.clone().add(0,1,0).getBlock(),floor=location.clone().subtract(0,1,0).getBlock();
        return feet.isPassable()&&head.isPassable()&&!feet.isLiquid()&&!head.isLiquid()
                &&!floor.isPassable()&&!floor.isLiquid()
                &&!SpawnVillageSafetyRules.isHazardous(feet.getType())
                &&!SpawnVillageSafetyRules.isHazardous(head.getType())
                &&!SpawnVillageSafetyRules.isHazardous(floor.getType());
    }

    private static Component legacyComponent(String text) {
        return LegacyComponentSerializer.legacySection().deserialize(text == null ? "" : text);
    }

    public Result giveRegionWand(Player actor){
        if(!enabled())return new Result(false,"Spawn village tools are disabled.",0);
        if(!plugin.getCapabilityService().allows(actor,"developer.spawn.edit"))return new Result(false,"Developer permission is required.",0);
        ItemStack wand=new ItemStack(Material.GOLDEN_HOE);ItemMeta meta=wand.getItemMeta();
        meta.customName(legacyComponent("§dSpawn Village Region Wand"));
        meta.lore(List.of(legacyComponent("§7Left-click a block for Corner 1."),
                legacyComponent("§7Right-click a block for Corner 2."),
                legacyComponent("§7Return to Developer Centre and Save Region.")));
        meta.getPersistentDataContainer().set(regionWandKey,org.bukkit.persistence.PersistentDataType.BYTE,(byte)1);
        wand.setItemMeta(meta);
        if(actor.getInventory().firstEmpty()<0)return new Result(false,"Make one inventory slot free for the region wand.",0);
        actor.getInventory().addItem(wand);touch(actor.getUniqueId());return new Result(true,"Region wand added. Select two opposite corners, then choose Save Region.",0);
    }
    public Result saveRegionSelection(Player actor){
        if(!enabled())return new Result(false,"Spawn village tools are disabled.",0);
        if(!plugin.getCapabilityService().allows(actor,"developer.spawn.edit"))return new Result(false,"Developer permission is required.",0);
        Location a=cornerOne.get(actor.getUniqueId()),b=cornerTwo.get(actor.getUniqueId());
        if(a==null||b==null||a.getWorld()==null||b.getWorld()==null||!a.getWorld().getUID().equals(b.getWorld().getUID()))
            return new Result(false,"Select both corners in the same world first.",0);
        int minX=Math.min(a.getBlockX(),b.getBlockX()),maxX=Math.max(a.getBlockX(),b.getBlockX());
        int minY=Math.min(a.getBlockY(),b.getBlockY()),maxY=Math.max(a.getBlockY(),b.getBlockY());
        int minZ=Math.min(a.getBlockZ(),b.getBlockZ()),maxZ=Math.max(a.getBlockZ(),b.getBlockZ());
        long volume=SpawnVillageRegionRules.volume(minX,minY,minZ,maxX,maxY,maxZ);
        int limit=Math.max(64,Math.min(MAX_BLUEPRINT_BLOCKS,plugin.getConfig().getInt("core.spawn-village.maximum-blueprint-blocks",MAX_BLUEPRINT_BLOCKS)));
        if(!SpawnVillageRegionRules.withinLimit(minX,minY,minZ,maxX,maxY,maxZ,limit)||minY<a.getWorld().getMinHeight()||maxY>=a.getWorld().getMaxHeight())
            return new Result(false,"Selected region is too large or outside the world's height limits.",0);
        String path="core.spawn-village.region.";
        Map<String,Object> previous=new HashMap<>();
        for(String key:List.of("world","min-x","min-y","min-z","max-x","max-y","max-z"))previous.put(key,plugin.getConfig().get(path+key));
        plugin.getConfig().set(path+"world",a.getWorld().getName());plugin.getConfig().set(path+"min-x",minX);
        plugin.getConfig().set(path+"min-y",minY);plugin.getConfig().set(path+"min-z",minZ);
        plugin.getConfig().set(path+"max-x",maxX);plugin.getConfig().set(path+"max-y",maxY);plugin.getConfig().set(path+"max-z",maxZ);
        try{plugin.saveConfig();}
        catch(RuntimeException failure){previous.forEach((key,value)->plugin.getConfig().set(path+key,value));return new Result(false,"Region settings could not be saved; previous coordinates were restored.",0);}
        cornerOne.remove(actor.getUniqueId());cornerTwo.remove(actor.getUniqueId());touch(actor.getUniqueId());
        audit(actor,"spawn_village.region.save",a.getWorld().getName(),"SUCCESS","cuboid:"+minX+","+minY+","+minZ+" to "+maxX+","+maxY+","+maxZ);
        return new Result(true,"Spawn-village editing region saved ("+volume+" blocks). The world was not changed.",(int)Math.min(Integer.MAX_VALUE,volume));
    }


    public Result toggleEdit(Player player) {
        if (!enabled()) return new Result(false, "Spawn village tools are disabled.", 0);
        if (!plugin.getCapabilityService().allows(player, "developer.spawn.edit")) {
            return new Result(false, "Developer permission is required.", 0);
        }
        if (editing.contains(player.getUniqueId())) {
            List<Change> pending = sessionChanges.get(player.getUniqueId());
            if (pending != null && !pending.isEmpty()) return new Result(false, "Save Changes or Discard this edit session before exiting.", 0);
            editing.remove(player.getUniqueId()); undo.remove(player.getUniqueId()); redo.remove(player.getUniqueId()); sessionChanges.remove(player.getUniqueId());lastActivityNanos.remove(player.getUniqueId());
            return new Result(true, "Edit mode exited.", 0);
        }
        Bounds region = bounds();
        if (region == null) return new Result(false,
                "Configure a valid spawn-village region (world and min/max coordinates) first.", 0);
        editing.add(player.getUniqueId());touch(player.getUniqueId());
        undo.put(player.getUniqueId(), new ArrayDeque<>());
        redo.put(player.getUniqueId(), new ArrayDeque<>());
        sessionChanges.put(player.getUniqueId(), new ArrayList<>());
        return new Result(true, "Edit mode enabled for the configured spawn-village region.", 0);
    }

    public Result undo(Player player) { return moveHistory(player, true); }
    public Result redo(Player player) { return moveHistory(player, false); }

    private Result moveHistory(Player player, boolean reverse) {
        UUID id = player.getUniqueId();
        if (!editing.contains(id)) return new Result(false, "Enter Edit Mode first.", 0);
        Deque<Change> source = reverse ? undo.get(id) : redo.get(id);
        Deque<Change> target = reverse ? redo.get(id) : undo.get(id);
        if (source == null || source.isEmpty()) return new Result(false,
                reverse ? "Nothing to undo." : "Nothing to redo.", 0);
        Change change = source.peek();
        if (!applyChange(change, reverse)) return new Result(false,
                "The block changed since that edit; history was left untouched.", 0);
        source.pop();touch(id);
        target.push(change);
        if (reverse) sessionChanges.get(id).remove(change);
        else sessionChanges.get(id).add(change);
        return new Result(true, reverse ? "Last edit undone." : "Edit restored.", 1);
    }

    public Result discard(Player player) {
        if(!enabled())return new Result(false,"Spawn village tools are disabled.",0);
        UUID id = player.getUniqueId();
        List<Change> changes = sessionChanges.get(id);
        if (!editing.contains(id) || changes == null) return new Result(false, "Enter Edit Mode first.", 0);
        int reverted = 0;
        for (int i = changes.size() - 1; i >= 0; i--) {
            if (applyChange(changes.get(i), true)) reverted++;
        }
        changes.clear();
        undo.get(id).clear();
        redo.get(id).clear();touch(id);
        audit(player,"spawn_village.edit.discard","edit-session","SUCCESS","reverted:"+reverted);
        return new Result(true, "Discarded the current edit session; " + reverted + " block change(s) reversed.", reverted);
    }

    public Result saveChanges(Player actor) {
        if(!enabled())return new Result(false,"Spawn village tools are disabled.",0);
        if (!plugin.getCapabilityService().allows(actor, "developer.spawn.edit")) {
            return new Result(false, "Developer permission is required.", 0);
        }
        if(!editing.contains(actor.getUniqueId()))return new Result(false,"Enter Edit Mode before saving changes.",0);
        Bounds region = bounds();
        if (region == null) return new Result(false, "The spawn-village region is not configured or exceeds the block limit.", 0);
        List<Map<String, Object>> blocks = new ArrayList<>();
        for (int x = region.minX(); x <= region.maxX(); x++) {
            for (int y = region.minY(); y <= region.maxY(); y++) {
                for (int z = region.minZ(); z <= region.maxZ(); z++) {
                    if(!region.world().isChunkLoaded(x>>4,z>>4))return new Result(false,"Load every chunk in the configured spawn region before saving a blueprint.",0);
                    Block block = region.world().getBlockAt(x, y, z);
                    if (block.getType().isAir()) continue;
                    if (block.getState() instanceof TileState) continue;
                    Map<String, Object> row = new java.util.LinkedHashMap<>();
                    row.put("x", x-region.minX()); row.put("y", y-region.minY()); row.put("z", z-region.minZ());
                    row.put("data", block.getBlockData().getAsString());
                    blocks.add(row);
                    if (blocks.size() > MAX_BLUEPRINT_BLOCKS) return new Result(false, "Blueprint exceeds the block limit.", 0);
                }
            }
        }
        try {
            backupExistingBlueprint();
            YamlConfiguration yaml = loadBlueprints();
            int version = yaml.getInt("latest-version", 0) + 1;
            yaml.set("latest-version", version);
            yaml.set("versions." + version + ".created-by", actor.getUniqueId().toString());
            yaml.set("versions." + version + ".created-at", System.currentTimeMillis());
            yaml.set("versions." + version + ".world", region.world().getName());
            yaml.set("versions." + version + ".size-x", region.maxX()-region.minX()+1);
            yaml.set("versions." + version + ".size-y", region.maxY()-region.minY()+1);
            yaml.set("versions." + version + ".size-z", region.maxZ()-region.minZ()+1);
            yaml.set("versions." + version + ".blocks", blocks);
            List<String> versions = new ArrayList<>(yaml.getConfigurationSection("versions").getKeys(false));
            versions.sort((a,b) -> Integer.compare(Integer.parseInt(b), Integer.parseInt(a)));
            for (int i=MAX_VERSIONS; i<versions.size(); i++) yaml.set("versions."+versions.get(i), null);
            saveAtomic(yaml, blueprintFile);touch(actor.getUniqueId());
            if (editing.contains(actor.getUniqueId())) { sessionChanges.get(actor.getUniqueId()).clear(); undo.get(actor.getUniqueId()).clear(); redo.get(actor.getUniqueId()).clear(); }
            audit(actor, "spawn_village.blueprint.save", "version:"+version, "SUCCESS", "blocks:"+blocks.size());
            return new Result(true, "Saved blueprint version " + version + ". The world was not changed by saving.", blocks.size());
        } catch (IOException | RuntimeException failure) {
            plugin.getLogger().severe("Spawn-village blueprint save failed: " + failure.getMessage());
            audit(actor, "spawn_village.blueprint.save", "blueprint", "FAILED", failure.getClass().getSimpleName());
            return new Result(false, "Blueprint could not be saved; the previous version remains active.", 0);
        }
    }

    public Result generateStarterBlueprint(Player actor) {
        if(!enabled())return new Result(false,"Spawn village tools are disabled.",0);
        if (!plugin.getCapabilityService().allows(actor, "developer.spawn.edit"))
            return new Result(false, "Developer permission is required.", 0);
        Bounds region = bounds();
        if (region == null || region.maxX()-region.minX()+1 < 40 || region.maxZ()-region.minZ()+1 < 40
                || region.maxY()-region.minY()+1 < 8) {
            return new Result(false, "Starter village generator needs a configured region at least 40×8×40 blocks.", 0);
        }
        List<Map<String,Object>> blocks = new ArrayList<>();
        int ox=4, oz=4;
        // Central 13x13 square and connecting paved roads.
        fill(blocks, ox+13, 0, oz+13, 13, 1, 13, Material.STONE_BRICKS);
        fill(blocks, ox+18, 0, oz, 4, 1, 40, Material.STONE_BRICKS);
        fill(blocks, ox, 0, oz+18, 40, 1, 4, Material.STONE_BRICKS);
        building(blocks, ox+2, oz+2, 8, 7, Material.SPRUCE_PLANKS, Material.DARK_OAK_PLANKS);
        building(blocks, ox+16, oz+2, 9, 8, Material.OAK_PLANKS, Material.BRICKS);
        building(blocks, ox+27, oz+2, 9, 9, Material.COBBLESTONE, Material.DEEPSLATE_BRICKS);
        building(blocks, ox+2, oz+27, 13, 9, Material.OAK_PLANKS, Material.SPRUCE_PLANKS);
        building(blocks, ox+27, oz+27, 8, 7, Material.SPRUCE_PLANKS, Material.OAK_PLANKS);
        // Fountain, plaza notice board and navigation markers. The board is decorative; it contains no tile entity.
        fill(blocks,ox+18,1,oz+18,5,1,5,Material.STONE_BRICKS);
        fill(blocks,ox+19,1,oz+19,3,1,3,Material.WATER);
        put(blocks,ox+20,2,oz+20,Material.SEA_LANTERN);
        put(blocks,ox+23,1,oz+16,Material.SPRUCE_FENCE);
        put(blocks,ox+23,2,oz+16,Material.OAK_PLANKS);
        put(blocks,ox+23,3,oz+16,Material.BOOKSHELF);
        put(blocks,ox+15,0,oz+20,Material.BLUE_TERRACOTTA);
        put(blocks,ox+27,0,oz+20,Material.RED_TERRACOTTA);
        put(blocks,ox+20,0,oz+15,Material.YELLOW_TERRACOTTA);
        put(blocks,ox+20,0,oz+27,Material.GREEN_TERRACOTTA);
        // Stall counters in the market square; no inventories or tile entities are generated.
        for (int x=ox+14; x<ox+19; x+=2) {
            put(blocks,x,1,oz+12,Material.SPRUCE_SLAB);
            put(blocks,x,2,oz+12,Material.OAK_FENCE);
        }
        // Keep the generated starter template within the selected cuboid.
        blocks.removeIf(row -> (int)row.get("x") >= region.maxX()-region.minX()+1
                || (int)row.get("z") >= region.maxZ()-region.minZ()+1
                || (int)row.get("y") >= region.maxY()-region.minY()+1);
        try {
            backupExistingBlueprint();
            YamlConfiguration yaml=loadBlueprints();
            int version=yaml.getInt("latest-version",0)+1;
            yaml.set("latest-version",version);
            yaml.set("versions."+version+".created-by",actor.getUniqueId().toString());
            yaml.set("versions."+version+".created-at",System.currentTimeMillis());
            yaml.set("versions."+version+".world",region.world().getName());
            yaml.set("versions."+version+".size-x",region.maxX()-region.minX()+1);
            yaml.set("versions."+version+".size-y",region.maxY()-region.minY()+1);
            yaml.set("versions."+version+".size-z",region.maxZ()-region.minZ()+1);
            yaml.set("versions."+version+".blocks",blocks);
            saveAtomic(yaml,blueprintFile);
            audit(actor,"spawn_village.blueprint.generate","version:"+version,"SUCCESS","starter village; blocks:"+blocks.size());
            return new Result(true,"Generated a starter village blueprint (plaza, fountain, welcome centre, market, blacksmith, adventurers' guild, notice board and stable). Preview or apply it separately.",blocks.size());
        } catch(IOException failure) {
            return new Result(false,"Starter blueprint could not be saved.",0);
        }
    }

    private static void fill(List<Map<String,Object>> rows,int x,int y,int z,int sx,int sy,int sz,Material material) {
        for(int dx=0;dx<sx;dx++) for(int dy=0;dy<sy;dy++) for(int dz=0;dz<sz;dz++) put(rows,x+dx,y+dy,z+dz,material);
    }
    private static void put(List<Map<String,Object>> rows,int x,int y,int z,Material material) {
        Map<String,Object> row=new java.util.LinkedHashMap<>();
        row.put("x",x);row.put("y",y);row.put("z",z);row.put("data",material.createBlockData().getAsString());rows.add(row);
    }
    private static void building(List<Map<String,Object>> rows,int x,int z,int sx,int sz,Material wall,Material roof) {
        fill(rows,x,0,z,sx,1,sz,Material.STONE_BRICKS);
        for(int dx=0;dx<sx;dx++) for(int dz=0;dz<sz;dz++) {
            if(dx==0||dz==0||dx==sx-1||dz==sz-1) {
                for(int y=1;y<=3;y++) if(!(dx==sx/2 && dz==0 && y<=2)) put(rows,x+dx,y,z+dz,wall);
            }
            put(rows,x+dx,4,z+dz,roof);
        }
    }

    public Result spawnVillageNpcs(Player actor) {
        if(!enabled())return new Result(false,"Spawn village tools are disabled.",0);
        if(!plugin.getCapabilityService().allows(actor,"developer.spawn.edit"))
            return new Result(false,"Developer permission is required.",0);
        Bounds region=bounds();
        if(region==null||region.maxX()-region.minX()+1<40||region.maxZ()-region.minZ()+1<40)
            return new Result(false,"Configure a spawn-village region at least 40×40 blocks first.",0);
        int cx=region.minX()+(region.maxX()-region.minX())/2;
        int cz=region.minZ()+(region.maxZ()-region.minZ())/2;
        Object[][] roles={
                {"quest_board","Village Guide",Villager.Profession.LIBRARIAN,0,0},
                {"market","Market Trader",Villager.Profession.FISHERMAN,-4,0},
                {"blacksmith","Village Blacksmith",Villager.Profession.WEAPONSMITH,4,0},
                {"adventurers_guild","Adventurers' Guild",Villager.Profession.CLERIC,0,-4},
                {"stable","Stable Keeper",Villager.Profession.LEATHERWORKER,0,4}
        };
        int created=0,existing=0;
        for(Object[] row:roles){
            String role=(String)row[0],name=(String)row[1];Villager.Profession profession=(Villager.Profession)row[2];
            int x=cx+(int)row[3],z=cz+(int)row[4];
            if(!region.world().isChunkLoaded(x>>4,z>>4))continue;
            int y=Math.max(region.minY()+1,region.world().getHighestBlockYAt(x,z)+1);
            if(x<region.minX()||x>region.maxX()||z<region.minZ()||z>region.maxZ()||y+1>region.maxY())continue;
            Location location=new Location(region.world(),x+0.5,y,z+0.5);
            if(!safeSpawnLocation(location))continue;
            boolean present=region.world().getNearbyEntities(location,2,2,2).stream()
                    .anyMatch(entity->entity instanceof Villager villager
                            && role.equals(villager.getPersistentDataContainer().get(npcRoleKey,PersistentDataType.STRING)));
            if(present){existing++;continue;}
            Villager villager=region.world().spawn(location,Villager.class);
            villager.setAI(false);villager.setInvulnerable(true);villager.setPersistent(true);
            villager.setRemoveWhenFarAway(false);villager.setSilent(true);villager.setCollidable(false);
            villager.setProfession(profession);villager.setVillagerLevel(5);villager.customName(legacyComponent("§6"+name));
            villager.setCustomNameVisible(true);
            villager.getPersistentDataContainer().set(npcRoleKey,PersistentDataType.STRING,role);
            created++;
        }
        audit(actor,"spawn_village.npcs.create","village","SUCCESS","created:"+created+"; existing:"+existing);
        return new Result(true,"Placed "+created+" village service NPC(s); "+existing+" already existed.",created);
    }

    private boolean insideHubFootprint(Location location) {
        Bounds region = bounds();
        return region != null && region.containsFootprint(location);
    }

    /** Hostile creatures cannot spawn inside the configured hub footprint. */
    @EventHandler(priority=EventPriority.HIGHEST, ignoreCancelled=true)
    public void onHubHostileSpawn(CreatureSpawnEvent event) {
        if (event.getEntity() instanceof Monster
                && insideHubFootprint(event.getLocation())) event.setCancelled(true);
    }

    /** Hostile creatures cannot acquire players who are inside the hub. */
    @EventHandler(priority=EventPriority.HIGHEST, ignoreCancelled=true)
    public void onHubHostileTarget(EntityTargetLivingEntityEvent event) {
        if (event.getEntity() instanceof Monster && event.getTarget() instanceof Player target
                && insideHubFootprint(target.getLocation())) event.setCancelled(true);
    }

    /** No environmental, mob or PvP damage is allowed to players inside the hub. */
    @EventHandler(priority=EventPriority.HIGHEST, ignoreCancelled=true)
    public void onHubPlayerDamage(EntityDamageEvent event) {
        if (event.getEntity() instanceof Player player
                && insideHubFootprint(player.getLocation())) event.setCancelled(true);
    }

    /** Prevent players and their projectiles from attacking out of the safe hub. */
    @EventHandler(priority=EventPriority.HIGHEST, ignoreCancelled=true)
    public void onHubPlayerAttack(EntityDamageByEntityEvent event) {
        if (event.getDamager() instanceof Player attacker
                && insideHubFootprint(attacker.getLocation())) {
            event.setCancelled(true);
            return;
        }
        if (event.getDamager() instanceof Projectile projectile
                && projectile.getShooter() instanceof Player attacker
                && insideHubFootprint(attacker.getLocation())) event.setCancelled(true);
    }

    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void onVillageNpcInteract(PlayerInteractEntityEvent event){
        if(!(event.getRightClicked() instanceof Villager villager))return;
        String role=villager.getPersistentDataContainer().get(npcRoleKey,PersistentDataType.STRING);
        if(role==null)return;
        event.setCancelled(true);
        if(plugin.getPlatinumMenu()!=null)plugin.getPlatinumMenu().openVillageNpc(event.getPlayer(),role);
    }

    private boolean blueprintFits(YamlConfiguration yaml,int version,Bounds region){
        String savedWorld=yaml.getString("versions."+version+".world","");
        int savedX=yaml.getInt("versions."+version+".size-x",0),savedY=yaml.getInt("versions."+version+".size-y",0),
                savedZ=yaml.getInt("versions."+version+".size-z",0);
        return savedWorld.equals(region.world().getName())
                &&savedX>0&&savedY>0&&savedZ>0
                &&savedX<=region.maxX()-region.minX()+1
                &&savedY<=region.maxY()-region.minY()+1
                &&savedZ<=region.maxZ()-region.minZ()+1;
    }

    public Result preview(Player actor) {
        if (!enabled())return new Result(false,"Spawn village tools are disabled.",0);
        if (!plugin.getCapabilityService().allows(actor,"developer.spawn.edit"))
            return new Result(false,"Developer permission is required.",0);
        Bounds region=bounds();
        if(region==null) return new Result(false,"Spawn-village region is not configured.",0);
        YamlConfiguration yaml=loadBlueprints();
        int version=yaml.getInt("latest-version",0);
        if(!blueprintFits(yaml,version,region))return new Result(false,"This blueprint was saved for a different world or a larger region. Select its original region or save a new blueprint.",0);
        List<Map<?,?>> blocks=yaml.getMapList("versions."+version+".blocks");
        if(blocks.isEmpty()) return new Result(false,"No saved blueprint exists.",0);
        int shown=0;
        for(Map<?,?> row:blocks) {
            if(shown>=512) break;
            int x=region.minX()+number(row.get("x")), y=region.minY()+number(row.get("y")), z=region.minZ()+number(row.get("z"));
            if(x<region.minX()||x>region.maxX()||y<region.minY()||y>region.maxY()||z<region.minZ()||z>region.maxZ())return new Result(false,"Blueprint contains coordinates outside the configured region.",0);
            if(!region.world().isChunkLoaded(x>>4,z>>4))return new Result(false,"Load every chunk touched by the blueprint before previewing it.",0);
            region.world().spawnParticle(Particle.HAPPY_VILLAGER,x+0.5,y+0.5,z+0.5,1,0,0,0,0);
            shown++;
        }
        previewedVersion.put(actor.getUniqueId(),new Preview(version,regionSignature(region)));touch(actor.getUniqueId());
        return new Result(true,"Previewed version "+version+" ("+blocks.size()+" blueprint blocks; particle preview capped at 512). You can now confirm Apply.",shown);
    }

    public Result applyLatest(Player actor) {
        if(!enabled())return new Result(false,"Spawn village tools are disabled.",0);
        if (!plugin.getCapabilityService().allows(actor,"developer.spawn.edit"))
            return new Result(false,"Developer permission is required.",0);
        Bounds region=bounds();
        if(region==null) return new Result(false,"Spawn-village region is not configured.",0);
        YamlConfiguration yaml=loadBlueprints();
        int version=yaml.getInt("latest-version",0);
        if(!blueprintFits(yaml,version,region))return new Result(false,"This blueprint was saved for a different world or a larger region. Select its original region or save a new blueprint.",0);
        if(!java.util.Objects.equals(previewedVersion.get(actor.getUniqueId()),new Preview(version,regionSignature(region))))
            return new Result(false,"Preview the latest blueprint before confirming Apply.",0);
        if(applyJobs.containsKey(actor.getUniqueId()))return new Result(false,"A village apply is already running.",0);
        if(editing.contains(actor.getUniqueId()))return new Result(false,"Exit Edit Mode and save or discard all pending changes before applying a blueprint.",0);
        List<Map<?,?>> blocks=yaml.getMapList("versions."+version+".blocks");
        if(blocks.isEmpty()) return new Result(false,"No saved blueprint exists.",0);
        int perTick=Math.max(1,Math.min(500,plugin.getConfig().getInt("core.spawn-village.apply-blocks-per-tick",100)));
        ApplyJob job=new ApplyJob(actor,version,region,blocks,perTick);touch(actor.getUniqueId());
        applyJobs.put(actor.getUniqueId(),job);previewedVersion.remove(actor.getUniqueId());
        job.task=moduleContext.runTaskTimer(job::tick,1L,1L);
        return new Result(true,"Apply scheduled. Up to "+perTick+" blocks are processed per tick; only air is filled. Progress and rollback status will be reported in chat.",0);
    }

    private String regionSignature(Bounds b){return b.world().getUID()+":"+b.minX()+":"+b.minY()+":"+b.minZ()+":"+b.maxX()+":"+b.maxY()+":"+b.maxZ();}
    private int rollback(List<AppliedBlock> applied){
        int reverted=0;
        for(int i=applied.size()-1;i>=0;i--){
            AppliedBlock change=applied.get(i);Block block=change.world().getBlockAt(change.x(),change.y(),change.z());
            if(!block.getBlockData().getAsString().equals(change.after()))continue;
            try{block.setBlockData(Bukkit.createBlockData(change.before()),false);reverted++;}
            catch(RuntimeException ignored){}
        }
        return reverted;
    }
    private void cancelApply(UUID actorId){
        ApplyJob job=applyJobs.remove(actorId);if(job==null)return;
        if(job.task!=null){moduleContext.cancelTask(job.task);job.task=null;}
        int reverted=rollback(job.applied);
        job.actor.sendMessage("§eVillage apply cancelled; reverted "+reverted+" block change(s).");
        audit(job.actor,"spawn_village.blueprint.apply","version:"+job.version,"CANCELLED","reverted:"+reverted);
    }
    public void shutdown(){
        for(UUID actorId:new ArrayList<>(applyJobs.keySet()))cancelApply(actorId);
        for(UUID actorId:new ArrayList<>(sessionChanges.keySet())){
            List<Change> pending=sessionChanges.get(actorId);
            if(pending!=null)for(int i=pending.size()-1;i>=0;i--)applyChange(pending.get(i),true);
            Player player=Bukkit.getPlayer(actorId);
            if(player!=null&&pending!=null&&!pending.isEmpty())audit(player,"spawn_village.edit.auto_end","edit-session","SUCCESS","plugin shutdown; unsaved changes reverted:"+pending.size());
        }
        editing.clear();undo.clear();redo.clear();sessionChanges.clear();lastActivityNanos.clear();cornerOne.clear();cornerTwo.clear();previewedVersion.clear();applyingPlacements.clear();
    }

    public Result restorePreviousVersion(Player actor){
        if(!enabled())return new Result(false,"Spawn village tools are disabled.",0);
        if(applyJobs.containsKey(actor.getUniqueId())||pendingChanges(actor.getUniqueId())>0)return new Result(false,"Finish or discard the active edit/apply session before changing blueprint versions.",0);
        if(!plugin.getCapabilityService().allows(actor,"developer.spawn.edit"))return new Result(false,"Developer permission is required.",0);
        YamlConfiguration yaml=loadBlueprints();int current=yaml.getInt("latest-version",0);
        List<Integer> versions=new ArrayList<>();
        var section=yaml.getConfigurationSection("versions");if(section!=null)for(String key:section.getKeys(false))try{int value=Integer.parseInt(key);if(value<current)versions.add(value);}catch(NumberFormatException ignored){}
        if(versions.isEmpty())return new Result(false,"No earlier blueprint version is available.",0);
        int previous=versions.stream().max(Integer::compareTo).orElse(0);
        yaml.set("latest-version",previous);
        try{backupExistingBlueprint();saveAtomic(yaml,blueprintFile);previewedVersion.remove(actor.getUniqueId());
            audit(actor,"spawn_village.blueprint.restore_previous","version:"+previous,"SUCCESS","previous version selected; world unchanged");
            return new Result(true,"Blueprint version "+previous+" selected. Preview it before applying; the world was not changed.",0);
        }catch(IOException failure){return new Result(false,"Previous blueprint version could not be selected.",0);}
    }
    private void backupExistingBlueprint()throws IOException{
        if(!blueprintFile.exists())return;
        Files.createDirectories(backupFile.toPath().getParent());
        Path temp=backupFile.toPath().resolveSibling(backupFile.getName()+".tmp");
        Files.copy(blueprintFile.toPath(),temp,StandardCopyOption.REPLACE_EXISTING);
        try{Files.move(temp,backupFile.toPath(),StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);}
        catch(java.nio.file.AtomicMoveNotSupportedException unsupported){Files.move(temp,backupFile.toPath(),StandardCopyOption.REPLACE_EXISTING);}
    }

    public Result backup(Player actor) {
        if(!enabled())return new Result(false,"Spawn village tools are disabled.",0);
        if(!plugin.getCapabilityService().allows(actor,"developer.spawn.edit")) return new Result(false,"Developer permission is required.",0);
        try {
            if(!blueprintFile.exists()) return new Result(false,"There is no blueprint file to back up.",0);
            backupExistingBlueprint();
            audit(actor,"spawn_village.blueprint.backup","blueprints","SUCCESS","backup created");
            return new Result(true,"Blueprint backup created.",0);
        } catch(IOException failure) { return new Result(false,"Blueprint backup failed.",0); }
    }
    public Result restoreBackup(Player actor) {
        if(!enabled())return new Result(false,"Spawn village tools are disabled.",0);
        if(applyJobs.containsKey(actor.getUniqueId())||pendingChanges(actor.getUniqueId())>0)return new Result(false,"Finish or discard the active edit/apply session before restoring a backup.",0);
        if(!plugin.getCapabilityService().allows(actor,"developer.spawn.edit")) return new Result(false,"Developer permission is required.",0);
        try {
            if(!backupFile.exists()) return new Result(false,"No blueprint backup exists.",0);
            YamlConfiguration backup=YamlConfiguration.loadConfiguration(backupFile);
            int version=backup.getInt("latest-version",0);
            if(version<1||backup.getMapList("versions."+version+".blocks").isEmpty())
                return new Result(false,"The backup does not contain a valid saved blueprint.",0);
            if(blueprintFile.exists())Files.copy(blueprintFile.toPath(),blueprintFile.toPath().resolveSibling(blueprintFile.getName()+".pre-restore"),StandardCopyOption.REPLACE_EXISTING);
            Path temp=blueprintFile.toPath().resolveSibling(blueprintFile.getName()+".restore.tmp");
            Files.copy(backupFile.toPath(),temp,StandardCopyOption.REPLACE_EXISTING);
            try{Files.move(temp,blueprintFile.toPath(),StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);}
            catch(java.nio.file.AtomicMoveNotSupportedException unsupported){Files.move(temp,blueprintFile.toPath(),StandardCopyOption.REPLACE_EXISTING);}
            audit(actor,"spawn_village.blueprint.restore","blueprints","SUCCESS","restored backup; world unchanged");previewedVersion.remove(actor.getUniqueId());
            return new Result(true,"Blueprint file restored from backup. The world was not changed.",0);
        } catch(RuntimeException | IOException failure) { return new Result(false,"Blueprint backup could not be restored.",0); }
    }

    public int latestVersion() { return loadBlueprints().getInt("latest-version",0); }
    public int latestBlockCount() { return loadBlueprints().getMapList("versions."+latestVersion()+".blocks").size(); }

    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void onPlaceGuard(BlockPlaceEvent event) {
        Bounds region=bounds();
        if(region==null||!region.contains(event.getBlock().getLocation())) return;
        ApplyPlacement marker=new ApplyPlacement(event.getPlayer().getUniqueId(),event.getBlockPlaced().getWorld().getUID(),event.getBlockPlaced().getX(),event.getBlockPlaced().getY(),event.getBlockPlaced().getZ());
        if(applyingPlacements.contains(marker))return;
        if(!editing.contains(event.getPlayer().getUniqueId())||!plugin.getCapabilityService().allows(event.getPlayer(),"developer.spawn.edit")) { event.setCancelled(true);if(editing.contains(event.getPlayer().getUniqueId()))endEditSession(event.getPlayer(),"Developer permission was revoked");return; }
        if(event.getBlockReplacedState() instanceof TileState || event.getBlockPlaced().getState() instanceof TileState) { event.setCancelled(true); event.getPlayer().sendMessage("§cTile-entity blocks are not supported in the current blueprint editor."); }
        if(undo.getOrDefault(event.getPlayer().getUniqueId(),new ArrayDeque<>()).size()>=MAX_HISTORY) {
            event.setCancelled(true);event.getPlayer().sendMessage("§cEdit history is full. Save or discard this session before continuing.");
        }
    }
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void onBreakGuard(BlockBreakEvent event) {
        Bounds region=bounds();
        if(region==null||!region.contains(event.getBlock().getLocation())) return;
        if(!editing.contains(event.getPlayer().getUniqueId())||!plugin.getCapabilityService().allows(event.getPlayer(),"developer.spawn.edit")) { event.setCancelled(true);if(editing.contains(event.getPlayer().getUniqueId()))endEditSession(event.getPlayer(),"Developer permission was revoked");return; }
        if(event.getBlock().getState() instanceof TileState) { event.setCancelled(true); event.getPlayer().sendMessage("§cTile-entity blocks are not supported in the current blueprint editor."); }
        if(undo.getOrDefault(event.getPlayer().getUniqueId(),new ArrayDeque<>()).size()>=MAX_HISTORY) {
            event.setCancelled(true);event.getPlayer().sendMessage("§cEdit history is full. Save or discard this session before continuing.");
        }
    }
    @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true)
    public void onPlaceRecord(BlockPlaceEvent event) {
        if(!editing.contains(event.getPlayer().getUniqueId())) return;
        String before=event.getBlockReplacedState().getBlockData().getAsString();
        Block block=event.getBlockPlaced();
        moduleContext.runTaskLater(()->record(event.getPlayer(),block,before,block.getBlockData().getAsString()),0L);
    }
    @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true)
    public void onBreakRecord(BlockBreakEvent event) {
        if(!editing.contains(event.getPlayer().getUniqueId())) return;
        String before=event.getBlock().getBlockData().getAsString();
        Block block=event.getBlock();
        moduleContext.runTaskLater(()->record(event.getPlayer(),block,before,block.getBlockData().getAsString()),0L);
    }
    private void record(Player player,Block block,String before,String after) {
        UUID id=player.getUniqueId();
        if(!editing.contains(id)||before.equals(after)) return;
        Change change=new Change(block.getWorld().getName(),block.getX(),block.getY(),block.getZ(),before,after);
        Deque<Change> history=undo.get(id);
        if(history==null||history.size()>=MAX_HISTORY) return;
        history.push(change);redo.get(id).clear();sessionChanges.get(id).add(change);touch(id);
    }
    private boolean applyChange(Change change,boolean reverse) {
        World world=Bukkit.getWorld(change.world());if(world==null)return false;
        Block block=world.getBlockAt(change.x(),change.y(),change.z());
        String expected=reverse?change.after():change.before();
        if(!block.getBlockData().getAsString().equals(expected))return false;
        try { block.setBlockData(Bukkit.createBlockData(reverse?change.before():change.after()),false);return true; }
        catch(IllegalArgumentException invalid){return false;}
    }
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void onWandDrop(PlayerDropItemEvent event){if(isRegionWand(event.getItemDrop().getItemStack()))event.setCancelled(true);}
    private boolean isRegionWand(ItemStack item){return item!=null&&item.getType()==Material.GOLDEN_HOE&&item.getItemMeta()!=null
            &&item.getItemMeta().getPersistentDataContainer().has(regionWandKey,org.bukkit.persistence.PersistentDataType.BYTE);}
    @EventHandler(priority=EventPriority.MONITOR) public void onWorldChange(PlayerChangedWorldEvent event){
        UUID id=event.getPlayer().getUniqueId();cancelApply(id);
        if(editing.contains(id))endEditSession(event.getPlayer(),"Edit Mode ended after changing worlds");
    }
    @EventHandler(priority=EventPriority.MONITOR) public void onQuit(PlayerQuitEvent event) {
        UUID id=event.getPlayer().getUniqueId();cancelApply(id);previewedVersion.remove(id);cornerOne.remove(id);cornerTwo.remove(id);
        List<Change> pending=sessionChanges.get(id);
        if(pending!=null&&!pending.isEmpty())audit(event.getPlayer(),"spawn_village.edit.auto_end","edit-session","SUCCESS","logout; unsaved changes reverted:"+pending.size());
        if(pending!=null)for(int i=pending.size()-1;i>=0;i--)applyChange(pending.get(i),true);
        editing.remove(id);undo.remove(id);redo.remove(id);sessionChanges.remove(id);lastActivityNanos.remove(id);
    }
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void onInteract(PlayerInteractEvent event){
        if(isRegionWand(event.getItem())){
            event.setCancelled(true);if(event.getClickedBlock()==null)return;
            if(!plugin.getCapabilityService().allows(event.getPlayer(),"developer.spawn.edit"))return;
            if(event.getAction()==Action.LEFT_CLICK_BLOCK){cornerOne.put(event.getPlayer().getUniqueId(),event.getClickedBlock().getLocation());touch(event.getPlayer().getUniqueId());event.getPlayer().sendMessage("§aSpawn region Corner 1 selected.");}
            else if(event.getAction()==Action.RIGHT_CLICK_BLOCK){cornerTwo.put(event.getPlayer().getUniqueId(),event.getClickedBlock().getLocation());touch(event.getPlayer().getUniqueId());event.getPlayer().sendMessage("§aSpawn region Corner 2 selected.");}
            return;
        }
        if(event.getClickedBlock()==null)return;Bounds region=bounds();
        if(region==null||!region.contains(event.getClickedBlock().getLocation()))return;
        if(!editing.contains(event.getPlayer().getUniqueId())||event.getClickedBlock().getState() instanceof TileState
                ||(event.getAction()==Action.RIGHT_CLICK_BLOCK&&(event.getItem()==null||!event.getItem().getType().isBlock())))
            event.setCancelled(true);
    }
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void onBucketEmpty(PlayerBucketEmptyEvent event){
        Bounds region=bounds();if(region!=null&&region.contains(event.getBlock().getRelative(event.getBlockFace()).getLocation()))event.setCancelled(true);
    }
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void onBucketFill(PlayerBucketFillEvent event){
        Bounds region=bounds();if(region!=null&&region.contains(event.getBlockClicked().getLocation()))event.setCancelled(true);
    }
    @EventHandler(ignoreCancelled=true)
    public void onEntityChangeBlock(EntityChangeBlockEvent event){Bounds region=bounds();if(region!=null&&region.contains(event.getBlock().getLocation()))event.setCancelled(true);}
    @EventHandler(ignoreCancelled=true)
    public void onBurn(BlockBurnEvent event){Bounds region=bounds();if(region!=null&&region.contains(event.getBlock().getLocation()))event.setCancelled(true);}
    @EventHandler(ignoreCancelled=true)
    public void onBlockExplosion(BlockExplodeEvent event){Bounds region=bounds();if(region!=null)event.blockList().removeIf(block->region.contains(block.getLocation()));}
    @EventHandler(ignoreCancelled=true)
    public void onEntityExplosion(EntityExplodeEvent event){Bounds region=bounds();if(region!=null)event.blockList().removeIf(block->region.contains(block.getLocation()));}
    @EventHandler(ignoreCancelled=true)
    public void onFluid(BlockFromToEvent event){Bounds region=bounds();if(region!=null&&region.contains(event.getToBlock().getLocation()))event.setCancelled(true);}
    @EventHandler(ignoreCancelled=true)
    public void onSpread(BlockSpreadEvent event){Bounds region=bounds();if(region!=null&&region.contains(event.getBlock().getLocation()))event.setCancelled(true);}
    @EventHandler(ignoreCancelled=true)
    public void onPistonExtend(BlockPistonExtendEvent event){Bounds region=bounds();if(region!=null&&(region.contains(event.getBlock().getLocation())||event.getBlocks().stream().anyMatch(b->region.contains(b.getLocation())||region.contains(b.getRelative(event.getDirection()).getLocation()))))event.setCancelled(true);}
    @EventHandler(ignoreCancelled=true)
    public void onPistonRetract(BlockPistonRetractEvent event){Bounds region=bounds();if(region!=null&&(region.contains(event.getBlock().getLocation())||event.getBlocks().stream().anyMatch(b->region.contains(b.getLocation())||region.contains(b.getRelative(event.getDirection()).getLocation()))))event.setCancelled(true);}


    private YamlConfiguration loadBlueprints() { return YamlConfiguration.loadConfiguration(blueprintFile); }
    private static int number(Object value) { return value instanceof Number n ? n.intValue() : -1; }
    private void saveAtomic(YamlConfiguration yaml,File file)throws IOException {
        Files.createDirectories(file.toPath().getParent());
        Path temp=file.toPath().resolveSibling(file.getName()+".tmp");
        yaml.save(temp.toFile());
        try { Files.move(temp,file.toPath(),StandardCopyOption.REPLACE_EXISTING,java.nio.file.StandardCopyOption.ATOMIC_MOVE); }
        catch(java.nio.file.AtomicMoveNotSupportedException unsupported){Files.move(temp,file.toPath(),StandardCopyOption.REPLACE_EXISTING);}
    }
    private void audit(Player actor,String action,String target,String outcome,String details) {
        try {
            if(plugin.getAuditModule()!=null) plugin.getAuditModule().audit().record(actor.getName(),actor.getUniqueId(),action,target,outcome,details);
        } catch(RuntimeException ignored) { plugin.getLogger().warning("Spawn-village audit service unavailable for "+action); }
    }
    private boolean featureEnabled(String featureId) {
        var registry = plugin.getModuleRegistry();
        return registry != null && registry.isFeatureEnabled(featureId);
    }

}
