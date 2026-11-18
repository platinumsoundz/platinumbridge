package com.platinum.core.property;

import com.platinum.Platinum;
import com.platinum.core.audit.PostCommitAudit;
import com.platinum.core.spawn.SpawnVillageSafetyRules;
import com.platinum.core.combat.CombatTagService;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Hanging;
import org.bukkit.entity.Projectile;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerArmorStandManipulateEvent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.block.BlockBurnEvent;
import org.bukkit.event.block.BlockIgniteEvent;
import org.bukkit.event.block.BlockFromToEvent;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.bukkit.event.block.BlockSpreadEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerBucketFillEvent;
import org.bukkit.event.hanging.HangingPlaceEvent;
import org.bukkit.event.hanging.HangingBreakByEntityEvent;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.HashSet;
import java.util.UUID;

/** Chunk-sized player property claims, trusted builders and persistent home points. */
public final class PropertyService implements Listener {
    public record Claim(String key,UUID owner,UUID guildId,UUID factionId,UUID townId,UUID nationId,String world,int chunkX,int chunkZ,
                        List<UUID> members,String name,boolean unavailable) { }
    public enum SiegeStatus { NOT_AT_WAR, STARTED, IN_PROGRESS, CONTESTED, CAPTURED, INVALID }
    private enum FurniturePlacementResult { PLACED, INVALID_TARGET, TARGET_NOT_EMPTY, PROPERTY_UNCLAIMED,
        PROPERTY_DATA_UNAVAILABLE, NO_BUILD_PERMISSION, MISSING_ITEM, SPAWN_FAILED, INVENTORY_FAILED }
    public record SiegeResult(SiegeStatus status,long endsAt) { }
    private static final long SIEGE_DURATION_MILLIS=300_000L;
    private static final UUID UNAVAILABLE_OWNER = new UUID(0L, 0L);
    private final Platinum plugin;
    private final PropertyDataStore dataStore;
    private final NamespacedKey furnitureKey;
    private final NamespacedKey furnitureOwnerKey;
    private final Map<UUID,String> pendingFurniturePlacements=new HashMap<>();
    /** Runtime-only proof that each siege attacker has remained in the target chunk. */
    private final Map<UUID,Set<String>> activeSiegesByAttacker=new HashMap<>();
    private final String siegeRuntimeId=UUID.randomUUID().toString();
    public PropertyService(Platinum plugin) {
        this(plugin, plugin.storageScope());
    }
    public PropertyService(Platinum plugin, com.platinum.core.setup.TestModeStorageScope storageScope) {
        this.plugin=plugin;
        java.nio.file.Path propertyPath = com.platinum.core.setup.TestModeStoragePaths.resolve(
                plugin.getDataFolder().toPath(), storageScope, "properties/properties.yml");
        this.dataStore=new PropertyDataStore(propertyPath, plugin.getLogger());
        this.furnitureKey=com.platinum.core.persistence.PersistentDataKeys.key("property_furniture");this.furnitureOwnerKey=com.platinum.core.persistence.PersistentDataKeys.key("property_furniture_owner");}
    private String key(World world,int x,int z){return world.getUID()+"_"+x+"_"+z;}
    private synchronized YamlConfiguration load(){return dataStore.load();}
    private synchronized YamlConfiguration copy(){YamlConfiguration result=new YamlConfiguration();try{result.loadFromString(load().saveToString());}catch(org.bukkit.configuration.InvalidConfigurationException impossible){throw new IllegalStateException("Cached property data became invalid.",impossible);}return result;}
    private int maximumClaims(){return Math.max(1,Math.min(10,plugin.getConfig().getInt("core.properties.maximum-claims-per-player",1)));}

    /** Conservative read-only count used by world lifecycle safety previews. */
    public synchronized int countClaimsInWorld(String worldName) {
        if (worldName == null || worldName.isBlank()) return Integer.MAX_VALUE;
        try {
            ConfigurationSection claims = load().getConfigurationSection("claims");
            if (claims == null) return 0;
            int count = 0;
            for (String claimKey : claims.getKeys(false)) {
                ConfigurationSection claim = claims.getConfigurationSection(claimKey);
                if (claim == null) return Integer.MAX_VALUE;
                String storedWorld = claim.getString("world");
                if (storedWorld == null || storedWorld.isBlank()) return Integer.MAX_VALUE;
                if (worldName.equalsIgnoreCase(storedWorld)) count++;
            }
            return count;
        } catch (RuntimeException unavailable) {
            plugin.getLogger().warning("[Properties] World claim count unavailable; destructive world operations must remain blocked.");
            return Integer.MAX_VALUE;
        }
    }
    public synchronized Claim current(Player player){return claimAt(player.getLocation());}
    public synchronized Claim claimAt(Location location){
        if(location==null||location.getWorld()==null)return null;
        int chunkX=location.getBlockX()>>4,chunkZ=location.getBlockZ()>>4;
        String claimKey=key(location.getWorld(),chunkX,chunkZ);
        String path="claims."+claimKey;
        YamlConfiguration data=load();
        if(!data.contains(path))return null;
        try{
            String ownerRaw=data.getString(path+".owner");
            if(ownerRaw==null||ownerRaw.isBlank())return unavailableClaim(claimKey,location,chunkX,chunkZ);
            UUID owner=PropertyIdentity.parseCanonicalUuid(ownerRaw);
            String storedWorld=data.getString(path+".world");
            if(storedWorld==null||!storedWorld.equals(location.getWorld().getName())
                    ||data.getInt(path+".chunk-x",Integer.MIN_VALUE)!=chunkX
                    ||data.getInt(path+".chunk-z",Integer.MIN_VALUE)!=chunkZ){
                return unavailableClaim(claimKey,location,chunkX,chunkZ);
            }
            List<UUID> members=new ArrayList<>();
            List<?> rawMembers=data.getList(path+".members",List.of());
            for(Object rawMember:rawMembers){
                if(!(rawMember instanceof String value)||value.isBlank())
                    return unavailableClaim(claimKey,location,chunkX,chunkZ);
                members.add(PropertyIdentity.parseCanonicalUuid(value));
            }
            String guildRaw=data.getString(path+".guild-id");
            if(data.contains(path+".guild-id")&&guildRaw==null)
                return unavailableClaim(claimKey,location,chunkX,chunkZ);
            UUID guildId=guildRaw==null?null:PropertyIdentity.parseCanonicalUuid(guildRaw);
            String factionRaw=data.getString(path+".faction-id");
            if(data.contains(path+".faction-id")&&factionRaw==null)
                return unavailableClaim(claimKey,location,chunkX,chunkZ);
            UUID factionId=factionRaw==null?null:PropertyIdentity.parseCanonicalUuid(factionRaw);
            String townRaw=data.getString(path+".town-id");
            if(data.contains(path+".town-id")&&townRaw==null)return unavailableClaim(claimKey,location,chunkX,chunkZ);
            UUID townId=townRaw==null?null:PropertyIdentity.parseCanonicalUuid(townRaw);
            String nationRaw=data.getString(path+".nation-id");
            if(data.contains(path+".nation-id")&&nationRaw==null)return unavailableClaim(claimKey,location,chunkX,chunkZ);
            UUID nationId=nationRaw==null?null:PropertyIdentity.parseCanonicalUuid(nationRaw);
            int ownershipKinds=(guildId==null?0:1)+(factionId==null?0:1)+(townId==null?0:1)+(nationId==null?0:1);
            if(ownershipKinds>1)return unavailableClaim(claimKey,location,chunkX,chunkZ);
            return new Claim(claimKey,owner,guildId,factionId,townId,nationId,storedWorld,chunkX,chunkZ,List.copyOf(members),
                    data.getString(path+".name","Player Property"),false);
        }catch(IllegalArgumentException corrupt){
            plugin.getLogger().severe("Property claim data is invalid for "+claimKey+"; the affected chunk is protected until repaired.");
            return unavailableClaim(claimKey,location,chunkX,chunkZ);
        }
    }
    private Claim unavailableClaim(String claimKey,Location location,int chunkX,int chunkZ){
        return new Claim(claimKey,UNAVAILABLE_OWNER,null,null,null,null,location.getWorld().getName(),
                chunkX,chunkZ,List.of(),"Property data unavailable",true);
    }
    /** Storage or record corruption must never be interpreted as unclaimed land. */
    /** Owner-scoped protection check for a companion's commanded hostile-mob attack. */
    public synchronized boolean mayCompanionDamage(UUID owner, Location target) {
        return owner != null && target != null && target.getWorld() != null
                && mayBuildAt(owner, target);
    }

    private boolean mayBuildAt(UUID actor,Location location){
        try{
            Claim claim=claimAt(location);
            return claim==null||canBuild(claim,actor);
        }catch(RuntimeException unavailable){
            return false;
        }
    }
    private boolean claimedOrUnavailable(Location location){
        try{return claimAt(location)!=null;}
        catch(RuntimeException unavailable){return true;}
    }
    public synchronized boolean claim(Player actor){
        if(!featureEnabled("properties.core"))return false;
        if(current(actor)!=null)return false;
        World world=actor.getWorld();int cx=actor.getLocation().getBlockX()>>4,cz=actor.getLocation().getBlockZ()>>4;
        if(plugin.getConfig().getBoolean("core.modules.spawn-village.enabled",true)&&plugin.getConfig().getBoolean("core.spawn-village.enabled",true)){
            try { var spawn=plugin.getSpawnVillageModule().service().bounds(); if(spawn!=null&&spawn.intersectsChunk(world,cx,cz))return false; }
            catch(RuntimeException unavailable) { return false; }
        }
        YamlConfiguration y=copy();ConfigurationSection claims=y.getConfigurationSection("claims");
        int owned=0;
        if(claims!=null)for(String id:claims.getKeys(false))
            if(actor.getUniqueId().toString().equals(y.getString("claims."+id+".owner")))owned++;
        if(owned>=maximumClaims())return false;
        String key=key(world,cx,cz);if(y.contains("claims."+key))return false;
        String path="claims."+key;
        y.set(path+".owner",actor.getUniqueId().toString());y.set(path+".world",world.getName());
        y.set(path+".chunk-x",cx);y.set(path+".chunk-z",cz);y.set(path+".name",actor.getName()+"'s Property");
        y.set(path+".members",List.of());
        try { var guild=plugin.getCommunityModule().service().guildId(actor.getUniqueId()); if(guild!=null)y.set(path+".guild-id",guild.toString()); } catch(RuntimeException ignored) { }
        y.set(path+".public-visit",false);y.set(path+".created-at",System.currentTimeMillis());
        boolean saved=save(y,actor,"property.claim",key);if(saved)achievement(actor,"property_owner");return saved;
    }
    /** Claims the current unclaimed chunk for the actor's faction using the existing property protection store. */
    public synchronized boolean claimFactionTerritory(Player actor){
        if(actor==null||!featureEnabled("properties.core"))return false;
        var faction=plugin.getCommunityModule().factions().factionInfo(actor.getUniqueId());
        if(faction==null||!com.platinum.core.community.GuildRoleRules.canInvite(faction.role())
                ||current(actor)!=null)return false;
        World world=actor.getWorld();int cx=actor.getLocation().getBlockX()>>4,cz=actor.getLocation().getBlockZ()>>4;
        if(plugin.getConfig().getBoolean("core.modules.spawn-village.enabled",true)
                &&plugin.getConfig().getBoolean("core.spawn-village.enabled",true)){
            try { var spawn=plugin.getSpawnVillageModule().service().bounds();
                if(spawn!=null&&spawn.intersectsChunk(world,cx,cz))return false;
            } catch(RuntimeException unavailable) { return false; }
        }
        YamlConfiguration y=copy();
        String claimKey=key(world,cx,cz),path="claims."+claimKey;
        if(y.contains(path))return false;
        ConfigurationSection claims=y.getConfigurationSection("claims");
        int owned=0;
        if(claims!=null)for(String id:claims.getKeys(false))
            if(faction.id().toString().equals(y.getString("claims."+id+".faction-id")))owned++;
        int maximum=Math.max(1,Math.min(1000,plugin.getConfig().getInt("core.factions.maximum-territory-claims",20)));
        if(owned>=maximum)return false;
        y.set(path+".owner",actor.getUniqueId().toString());
        y.set(path+".world",world.getName());y.set(path+".chunk-x",cx);y.set(path+".chunk-z",cz);
        y.set(path+".name",faction.name()+" Territory");y.set(path+".members",List.of());
        y.set(path+".faction-id",faction.id().toString());y.set(path+".public-visit",false);
        y.set(path+".created-at",System.currentTimeMillis());
        return save(y,actor,"property.faction.territory.claim",claimKey);
    }

    private com.platinum.core.community.CommunityDiplomacyService.GroupRef ownerGroup(Claim claim){
        if(claim==null)return null;
        if(claim.guildId()!=null)return new com.platinum.core.community.CommunityDiplomacyService.GroupRef(
                com.platinum.core.community.CommunityDiplomacyService.GroupType.GUILD,claim.guildId());
        if(claim.factionId()!=null)return new com.platinum.core.community.CommunityDiplomacyService.GroupRef(
                com.platinum.core.community.CommunityDiplomacyService.GroupType.FACTION,claim.factionId());
        if(claim.townId()!=null)return new com.platinum.core.community.CommunityDiplomacyService.GroupRef(
                com.platinum.core.community.CommunityDiplomacyService.GroupType.TOWN,claim.townId());
        if(claim.nationId()!=null)return new com.platinum.core.community.CommunityDiplomacyService.GroupRef(
                com.platinum.core.community.CommunityDiplomacyService.GroupType.NATION,claim.nationId());
        return null;
    }

    public synchronized boolean canSiegeCurrentTerritory(Player actor){
        if(actor==null)return false;
        Claim claim=current(actor);
        if(claim==null||claim.unavailable())return false;
        var defender=ownerGroup(claim);
        if(defender==null)return false;
        try{return plugin.getCommunityModule().diplomacy().warGroupForPlayer(actor.getUniqueId(),defender)!=null;}
        catch(RuntimeException unavailable){return false;}
    }

    /**
     * Starts a five-minute siege. The same attacker must remain inside the target chunk
     * for the entire period; leaving, disconnecting or a server restart cancels the siege.
     * Online defenders in the chunk contest the objective and restart the timer.
     */
    public synchronized SiegeResult siegeCurrentTerritory(Player actor){
        if(actor==null||!featureEnabled("properties.core"))return new SiegeResult(SiegeStatus.INVALID,0L);
        Claim claim=current(actor);
        if(claim==null||claim.unavailable())return new SiegeResult(SiegeStatus.INVALID,0L);
        if(plugin.getConfig().getBoolean("core.modules.spawn-village.enabled",true)
                &&plugin.getConfig().getBoolean("core.spawn-village.enabled",true)){
            try{
                var spawn=plugin.getSpawnVillageModule().service().bounds();
                if(spawn!=null&&spawn.intersectsChunk(actor.getWorld(),claim.chunkX(),claim.chunkZ()))
                    return new SiegeResult(SiegeStatus.INVALID,0L);
            }catch(RuntimeException unavailable){return new SiegeResult(SiegeStatus.INVALID,0L);}
        }
        var defender=ownerGroup(claim);
        if(defender==null)return new SiegeResult(SiegeStatus.INVALID,0L);
        var diplomacy=plugin.getCommunityModule().diplomacy();
        var attacker=diplomacy.warGroupForPlayer(actor.getUniqueId(),defender);
        if(attacker==null){
            cancelSiege(claim.key(),actor,null);
            return new SiegeResult(SiegeStatus.NOT_AT_WAR,0L);
        }
        String root="sieges."+claim.key();
        YamlConfiguration data=copy();
        String storedAttacker=data.getString(root+".attacker","");
        String storedAttackerPlayer=data.getString(root+".attacker-player","");
        String storedDefender=data.getString(root+".defender","");
        String storedRuntime=data.getString(root+".runtime-id","");
        String attackerKey=attacker.key();
        String defenderKey=defender.key();
        long now=System.currentTimeMillis();
        boolean sameSiege=attackerKey.equals(storedAttacker)
                &&defenderKey.equals(storedDefender)
                &&actor.getUniqueId().toString().equals(storedAttackerPlayer)
                &&siegeRuntimeId.equals(storedRuntime)
                &&activeSiegesByAttacker.getOrDefault(actor.getUniqueId(),Set.of()).contains(claim.key());
        if(!sameSiege){
            if(!storedAttackerPlayer.isBlank()){
                try{UUID old=PropertyIdentity.parseCanonicalUuid(storedAttackerPlayer);removeActiveSiege(old,claim.key());}
                catch(IllegalArgumentException ignored){}
            }
            data.set(root+".attacker",attackerKey);
            data.set(root+".defender",defenderKey);
            data.set(root+".attacker-player",actor.getUniqueId().toString());
            data.set(root+".runtime-id",siegeRuntimeId);
            data.set(root+".world-id",actor.getWorld().getUID().toString());
            data.set(root+".chunk-x",claim.chunkX());
            data.set(root+".chunk-z",claim.chunkZ());
            data.set(root+".started-at",now);
            if(!save(data,actor,"property.siege.start",claim.key()))
                return new SiegeResult(SiegeStatus.INVALID,0L);
            activeSiegesByAttacker.computeIfAbsent(actor.getUniqueId(),ignored->new HashSet<>()).add(claim.key());
            return new SiegeResult(SiegeStatus.STARTED,now+SIEGE_DURATION_MILLIS);
        }
        long started=data.getLong(root+".started-at",0L);
        if(started<=0L){
            data.set(root+".started-at",now);
            if(!save(data,actor,"property.siege.recover",claim.key()))
                return new SiegeResult(SiegeStatus.INVALID,0L);
            return new SiegeResult(SiegeStatus.STARTED,now+SIEGE_DURATION_MILLIS);
        }
        long endsAt=started+SIEGE_DURATION_MILLIS;
        if(now<endsAt)return new SiegeResult(SiegeStatus.IN_PROGRESS,endsAt);
        if(!diplomacy.isMemberOfGroup(actor.getUniqueId(),attacker)
                ||diplomacy.relation(attacker,defender)!=com.platinum.core.community.CommunityDiplomacyService.Relation.WAR){
            cancelSiege(claim.key(),actor,null);
            return new SiegeResult(SiegeStatus.NOT_AT_WAR,0L);
        }
        for(Player online:Bukkit.getOnlinePlayers()){
            if(!online.getWorld().equals(actor.getWorld()))continue;
            if((online.getLocation().getBlockX()>>4)!=claim.chunkX()
                    ||(online.getLocation().getBlockZ()>>4)!=claim.chunkZ())continue;
            if(diplomacy.isMemberOfGroup(online.getUniqueId(),defender)){
                data.set(root+".started-at",now);
                if(!save(data,actor,"property.siege.contested",claim.key()))
                    return new SiegeResult(SiegeStatus.INVALID,0L);
                return new SiegeResult(SiegeStatus.CONTESTED,now+SIEGE_DURATION_MILLIS);
            }
        }
        String ownershipField=switch(attacker.type()){
            case GUILD -> "guild-id";
            case FACTION -> "faction-id";
            case TOWN -> "town-id";
            case NATION -> "nation-id";
        };
        if(attacker.type()!=com.platinum.core.community.CommunityDiplomacyService.GroupType.GUILD){
            ConfigurationSection claims=data.getConfigurationSection("claims");int owned=0;
            if(claims!=null)for(String id:claims.getKeys(false))
                if(attacker.id().toString().equals(data.getString("claims."+id+"."+ownershipField)))owned++;
            int maximum=attacker.type()==com.platinum.core.community.CommunityDiplomacyService.GroupType.FACTION
                    ?Math.max(1,Math.min(1000,plugin.getConfig().getInt("core.factions.maximum-territory-claims",20)))
                    :Math.max(1,Math.min(500,plugin.getConfig().getInt("core.settlements.maximum-territory-claims",50)));
            if(owned>=maximum)return new SiegeResult(SiegeStatus.INVALID,0L);
        }
        String claimPath="claims."+claim.key();
        data.set(claimPath+".guild-id",null);data.set(claimPath+".faction-id",null);
        data.set(claimPath+".town-id",null);data.set(claimPath+".nation-id",null);
        switch(attacker.type()){
            case GUILD -> data.set(claimPath+".guild-id",attacker.id().toString());
            case FACTION -> data.set(claimPath+".faction-id",attacker.id().toString());
            case TOWN -> data.set(claimPath+".town-id",attacker.id().toString());
            case NATION -> data.set(claimPath+".nation-id",attacker.id().toString());
        }
        data.set(claimPath+".owner",actor.getUniqueId().toString());
        data.set(claimPath+".name",diplomacy.groupName(attacker)+" Territory");
        data.set(claimPath+".members",List.of());
        data.set(claimPath+".public-visit",false);
        data.set(root,null);
        if(!save(data,actor,"property.siege.capture",claim.key()))
            return new SiegeResult(SiegeStatus.INVALID,0L);
        removeActiveSiege(actor.getUniqueId(),claim.key());
        return new SiegeResult(SiegeStatus.CAPTURED,0L);
    }

    private void removeActiveSiege(UUID attacker,String claimKey){
        Set<String> keys=activeSiegesByAttacker.get(attacker);
        if(keys==null)return;
        keys.remove(claimKey);
        if(keys.isEmpty())activeSiegesByAttacker.remove(attacker);
    }

    private synchronized void cancelSiege(String claimKey,Player actor,String action){
        YamlConfiguration data=copy();
        String root="sieges."+claimKey;
        String attackerRaw=data.getString(root+".attacker-player","");
        if(!data.contains(root))return;
        data.set(root,null);
        if(actor!=null)save(data,actor,action==null?"property.siege.cancel":action,claimKey);
        else{
            try{dataStore.save(data);}
            catch(IOException failure){plugin.getLogger().severe("Could not cancel interrupted siege "+claimKey+": "+failure.getMessage());}
        }
        if(!attackerRaw.isBlank()){
            try{removeActiveSiege(PropertyIdentity.parseCanonicalUuid(attackerRaw),claimKey);}
            catch(IllegalArgumentException ignored){}
        }
    }

    @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true)
    public void onSiegeAttackerMove(PlayerMoveEvent event){
        if(event.getTo()==null||event.getFrom().getWorld()==null||event.getTo().getWorld()==null)return;
        if(!SiegePresenceRules.hasLeftChunk(
                event.getFrom().getWorld().getUID(),event.getFrom().getBlockX()>>4,event.getFrom().getBlockZ()>>4,
                event.getTo().getWorld().getUID(),event.getTo().getBlockX(),event.getTo().getBlockZ()))return;
        UUID playerId=event.getPlayer().getUniqueId();
        Set<String> active=activeSiegesByAttacker.get(playerId);
        if(active==null||active.isEmpty())return;
        for(String claimKey:new ArrayList<>(active))
            cancelSiege(claimKey,event.getPlayer(),"property.siege.interrupted.move");
    }

    @EventHandler(priority=EventPriority.MONITOR)
    public void onSiegeAttackerQuit(org.bukkit.event.player.PlayerQuitEvent event){
        UUID playerId=event.getPlayer().getUniqueId();
        Set<String> active=activeSiegesByAttacker.get(playerId);
        if(active==null||active.isEmpty())return;
        for(String claimKey:new ArrayList<>(active))
            cancelSiege(claimKey,event.getPlayer(),"property.siege.interrupted.quit");
    }

    /** Claims the current chunk for a town or nation through the canonical PropertyService store. */
    public synchronized boolean claimSettlementTerritory(Player actor, boolean nationTerritory){
        if(actor==null||!featureEnabled("properties.core"))return false;
        var settlements=plugin.getCommunityModule().settlements();
        var town=settlements.townInfo(actor.getUniqueId());
        var nation=settlements.nationInfo(actor.getUniqueId());
        UUID groupId;
        String groupName;
        String ownershipField;
        if(nationTerritory){
            if(nation==null||!nation.leader())return false;
            groupId=nation.id();groupName=nation.name();ownershipField="nation-id";
        }else{
            if(town==null||!town.mayor().equals(actor.getUniqueId()))return false;
            groupId=town.id();groupName=town.name();ownershipField="town-id";
        }
        World world=actor.getWorld();int cx=actor.getLocation().getBlockX()>>4,cz=actor.getLocation().getBlockZ()>>4;
        if(plugin.getConfig().getBoolean("core.modules.spawn-village.enabled",true)
                &&plugin.getConfig().getBoolean("core.spawn-village.enabled",true)){
            try{var spawn=plugin.getSpawnVillageModule().service().bounds();
                if(spawn!=null&&spawn.intersectsChunk(world,cx,cz))return false;
            }catch(RuntimeException unavailable){return false;}
        }
        YamlConfiguration y=copy();String claimKey=key(world,cx,cz),path="claims."+claimKey;
        if(y.contains(path))return false;
        ConfigurationSection claims=y.getConfigurationSection("claims");int owned=0;
        if(claims!=null)for(String id:claims.getKeys(false))
            if(groupId.toString().equals(y.getString("claims."+id+"."+ownershipField)))owned++;
        int maximum=Math.max(1,Math.min(500,plugin.getConfig().getInt("core.settlements.maximum-territory-claims",50)));
        if(owned>=maximum)return false;
        y.set(path+".owner",actor.getUniqueId().toString());y.set(path+".world",world.getName());
        y.set(path+".chunk-x",cx);y.set(path+".chunk-z",cz);y.set(path+".name",groupName+" Territory");
        y.set(path+".members",List.of());y.set(path+"."+ownershipField,groupId.toString());
        y.set(path+".public-visit",false);y.set(path+".created-at",System.currentTimeMillis());
        return save(y,actor,nationTerritory?"property.nation.territory.claim":"property.town.territory.claim",claimKey);
    }

    public synchronized boolean hasSettlementTerritory(UUID groupId, boolean nationTerritory){
        if(groupId==null)return false;
        String field=nationTerritory?"nation-id":"town-id";YamlConfiguration data=load();
        ConfigurationSection claims=data.getConfigurationSection("claims");if(claims==null)return false;
        for(String id:claims.getKeys(false))if(groupId.toString().equals(data.getString("claims."+id+"."+field)))return true;
        return false;
    }

    public synchronized boolean hasFactionTerritory(UUID factionId){
        if(factionId==null)return false;
        YamlConfiguration data=load();
        ConfigurationSection claims=data.getConfigurationSection("claims");
        if(claims==null)return false;
        for(String id:claims.getKeys(false))
            if(factionId.toString().equals(data.getString("claims."+id+".faction-id")))return true;
        return false;
    }

    public synchronized boolean unclaim(Player actor) {
        return unclaimCurrentClaim(actor, current(actor));
    }

    /**
     * Removes only the exact claim shown on the confirmation screen. Identity
     * comparison and the mutation run under the same service lock.
     */
    public synchronized boolean unclaim(Player actor, String expectedClaimKey) {
        if (expectedClaimKey == null || expectedClaimKey.isBlank()) return false;
        Claim claim = current(actor);
        if (claim == null || claim.unavailable() || !expectedClaimKey.equals(claim.key())) return false;
        return unclaimCurrentClaim(actor, claim);
    }

    private boolean unclaimCurrentClaim(Player actor, Claim claim) {
        if (actor == null || claim == null || claim.unavailable()) return false;
        if(claim.guildId()!=null){
            var guild=plugin.getCommunityModule().service().guildInfo(actor.getUniqueId());
            if(guild==null||!guild.id().equals(claim.guildId())
                    ||!com.platinum.core.community.GuildRoleRules.canInvite(guild.role()))return false;
        }else if(claim.factionId()!=null){
            var faction=plugin.getCommunityModule().factions().factionInfo(actor.getUniqueId());
            if(faction==null||!faction.id().equals(claim.factionId())
                    ||!com.platinum.core.community.GuildRoleRules.canInvite(faction.role()))return false;
        }else if(claim.townId()!=null){
            var town=plugin.getCommunityModule().settlements().townInfo(actor.getUniqueId());
            if(town==null||!town.id().equals(claim.townId())
                    ||!com.platinum.core.community.GuildRoleRules.canInvite(town.role()))return false;
        }else if(claim.nationId()!=null){
            var nation=plugin.getCommunityModule().settlements().nationInfo(actor.getUniqueId());
            if(nation==null||!nation.id().equals(claim.nationId())||!nation.leader())return false;
        }else if(!claim.owner().equals(actor.getUniqueId()))return false;
        // Do not orphan persistent furniture displays outside the protection boundary.
        var chunk=actor.getWorld().getChunkAt(claim.chunkX(),claim.chunkZ());
        for(org.bukkit.entity.Entity entity:chunk.getEntities()){
            if(entity instanceof BlockDisplay display
                    &&display.getPersistentDataContainer().has(furnitureKey,PersistentDataType.STRING)){
                actor.sendMessage("§cRemove all property furniture before unclaiming this chunk.");
                return false;
            }
        }
        YamlConfiguration y=copy();y.set("claims."+claim.key(),null);
        ConfigurationSection homes=y.getConfigurationSection("homes");
        if(homes!=null)for(String playerId:new ArrayList<>(homes.getKeys(false))){
            String homePath="homes."+playerId;
            if(claim.world().equals(y.getString(homePath+".world"))){
                double hx=y.getDouble(homePath+".x"),hz=y.getDouble(homePath+".z");
                if((((int)Math.floor(hx))>>4)==claim.chunkX()&&(((int)Math.floor(hz))>>4)==claim.chunkZ())y.set(homePath,null);
            }
        }
        return save(y,actor,"property.unclaim",claim.key());
    }
    public synchronized boolean trust(Player owner,UUID target){
        Claim claim=current(owner);if(claim==null||!claim.owner().equals(owner.getUniqueId())||target.equals(owner.getUniqueId()))return false;
        YamlConfiguration y=copy();String path="claims."+claim.key()+".members";List<String> members=new ArrayList<>(y.getStringList(path));
        if(members.size()>=20||members.contains(target.toString()))return false;
        members.add(target.toString());y.set(path,members);return save(y,owner,"property.trust",target.toString());
    }
    public synchronized boolean untrust(Player owner,UUID target){
        Claim claim=current(owner);if(claim==null||!claim.owner().equals(owner.getUniqueId()))return false;
        YamlConfiguration y=copy();String path="claims."+claim.key()+".members";List<String> members=new ArrayList<>(y.getStringList(path));
        if(!members.remove(target.toString()))return false;y.set(path,members);return save(y,owner,"property.untrust",target.toString());
    }
    public synchronized boolean publicVisits(Claim claim){
        return claim!=null&&load().getBoolean("claims."+claim.key()+".public-visit",false);
    }
    public synchronized boolean togglePublicVisits(Player owner){
        Claim claim=current(owner);if(claim==null||!claim.owner().equals(owner.getUniqueId()))return false;
        YamlConfiguration y=copy();String path="claims."+claim.key()+".public-visit";
        boolean enabled=!y.getBoolean(path,false);y.set(path,enabled);
        return save(y,owner,"property.public_visits",claim.key());
    }
    private boolean isCombatTagged(Player player) {
        try {
            var profile=plugin.getPlayerProfileModule().profiles().get(player.getUniqueId()).orElse(null);
            return profile==null||profile.longStatistic(CombatTagService.PROFILE_EXPIRY_KEY)>System.currentTimeMillis();
        } catch(RuntimeException unavailable) {
            return true;
        }
    }

    private boolean safeHome(Location location) {
        if(location==null||location.getWorld()==null)return false;
        World world=location.getWorld();
        if(!SpawnVillageSafetyRules.isValidArrivalPosition(location.getX(),location.getY(),location.getZ(),
                world.getMinHeight(),world.getMaxHeight())
                ||!world.isChunkLoaded(location.getBlockX()>>4,location.getBlockZ()>>4)
                ||!world.getWorldBorder().isInside(location))return false;
        Block feet=location.getBlock(),head=location.clone().add(0,1,0).getBlock(),floor=location.clone().subtract(0,1,0).getBlock();
        return feet.isPassable()&&head.isPassable()&&!feet.isLiquid()&&!head.isLiquid()
                &&!floor.isPassable()&&!floor.isLiquid()
                &&!SpawnVillageSafetyRules.isHazardous(feet.getType())
                &&!SpawnVillageSafetyRules.isHazardous(head.getType())
                &&!SpawnVillageSafetyRules.isHazardous(floor.getType());
    }

    public synchronized boolean hasPublicHome(UUID owner){
        if(owner==null)return false;YamlConfiguration y=load();String path="homes."+owner;
        World world=Bukkit.getWorld(y.getString(path+".world",""));if(world==null||!y.contains(path+".x"))return false;
        Location location=new Location(world,y.getDouble(path+".x"),y.getDouble(path+".y"),y.getDouble(path+".z"));
        Claim claim=claimAt(location);
        return claim!=null&&claim.owner().equals(owner)&&publicVisits(claim)&&safeHome(location);
    }
    public synchronized boolean visitPublicProperty(Player visitor,UUID owner){
        if(visitor==null||owner==null||visitor.getUniqueId().equals(owner)
                ||isCombatTagged(visitor)||!hasPublicHome(owner))return false;
        YamlConfiguration y=load();String path="homes."+owner;World world=Bukkit.getWorld(y.getString(path+".world",""));
        if(world==null)return false;
        Location target=new Location(world,y.getDouble(path+".x"),y.getDouble(path+".y"),y.getDouble(path+".z"),
                (float)y.getDouble(path+".yaw"),(float)y.getDouble(path+".pitch"));
        if(!safeHome(target))return false;
        return plugin.getTeleportCountdownService().begin(visitor, target,
                "§aYou arrived at the public property.",
                () -> safeHome(target) && !isCombatTagged(visitor),
                () -> audit(visitor,"property.public_visit",owner.toString(),"SUCCESS","read-only visitor teleport"));
    }

    public synchronized boolean setHome(Player actor){
        Claim claim=current(actor);if(claim==null||!canBuild(claim,actor.getUniqueId()))return false;
        Location l=actor.getLocation();
        if(!safeHome(l))return false;YamlConfiguration y=copy();String path="homes."+actor.getUniqueId();
        y.set(path+".world",l.getWorld().getName());y.set(path+".x",l.getX());y.set(path+".y",l.getY());y.set(path+".z",l.getZ());
        y.set(path+".yaw",l.getYaw());y.set(path+".pitch",l.getPitch());
        return save(y,actor,"property.home.set",claim.key());
    }
    public synchronized boolean teleportHome(Player actor){
        if(actor==null||isCombatTagged(actor))return false;
        YamlConfiguration y=load();String path="homes."+actor.getUniqueId();World world=Bukkit.getWorld(y.getString(path+".world",""));
        if(world==null||!y.contains(path+".x"))return false;
        Location target=new Location(world,y.getDouble(path+".x"),y.getDouble(path+".y"),y.getDouble(path+".z"),
                (float)y.getDouble(path+".yaw"),(float)y.getDouble(path+".pitch"));
        Claim claim=claimAt(target);
        if(claim==null||!canBuild(claim,actor.getUniqueId())||!safeHome(target))return false;
        return plugin.getTeleportCountdownService().begin(actor, target,
                "§aYou arrived at your property home.",
                () -> safeHome(target) && !isCombatTagged(actor),
                () -> audit(actor,"property.home.teleport",path,"SUCCESS",""));
    }
    public synchronized List<UUID> trusted(Player actor){Claim claim=current(actor);if(claim==null)return List.of();return claim.members();}
    /**
     * Starts a placement action after the player chooses a furniture item in the GUI.
     * The player then closes the GUI and right-clicks a world block; ray-tracing while
     * an inventory is open is deliberately avoided.
     */
    public synchronized boolean beginFurniturePlacement(Player actor,String style){
        if(actor==null||!actor.isOnline())return false;
        String normalized=style==null?"":style.toLowerCase(java.util.Locale.ROOT);
        Material material=furnitureMaterial(normalized);
        if(material==null||actor.getInventory().first(material)<0)return false;
        pendingFurniturePlacements.put(actor.getUniqueId(),normalized);
        return true;
    }

    private Material furnitureMaterial(String style){
        return switch(style==null?"":style){
            case "chair"->Material.OAK_STAIRS;case "table"->Material.OAK_SLAB;case "lamp"->Material.LANTERN;default->null;};
    }

    private FurniturePlacementResult placeFurnitureAt(Player actor, String style, Block place) {
        Material material = furnitureMaterial(style);
        if (material == null || place == null) return FurniturePlacementResult.INVALID_TARGET;
        if (!place.getType().isAir()) return FurniturePlacementResult.TARGET_NOT_EMPTY;
        Claim targetClaim = claimAt(place.getLocation());
        if (targetClaim == null) return FurniturePlacementResult.PROPERTY_UNCLAIMED;
        if (targetClaim.unavailable()) return FurniturePlacementResult.PROPERTY_DATA_UNAVAILABLE;
        if (!canBuild(targetClaim, actor.getUniqueId())) return FurniturePlacementResult.NO_BUILD_PERMISSION;

        int slot = actor.getInventory().first(material);
        if (slot < 0) return FurniturePlacementResult.MISSING_ITEM;
        org.bukkit.inventory.ItemStack stack = actor.getInventory().getItem(slot);
        if (stack == null || stack.getAmount() < 1) return FurniturePlacementResult.MISSING_ITEM;
        org.bukkit.inventory.ItemStack originalStack = stack.clone();

        Location location = place.getLocation().add(0.5, 0, 0.5);
        BlockDisplay display = null;
        try {
            display = place.getWorld().spawn(location, BlockDisplay.class);
            display.getPersistentDataContainer().set(furnitureKey, PersistentDataType.STRING, style);
            display.getPersistentDataContainer().set(furnitureOwnerKey, PersistentDataType.STRING,
                    actor.getUniqueId().toString());
            display.setBlock(material.createBlockData());
            display.setPersistent(true);
            display.setInvulnerable(true);
        } catch (RuntimeException spawnFailure) {
            if (display != null && display.isValid()) {
                try {
                    display.remove();
                } catch (RuntimeException cleanupFailure) {
                    spawnFailure.addSuppressed(cleanupFailure);
                    plugin.getLogger().severe("Furniture spawn rollback failed for "
                            + actor.getUniqueId() + "; inspect the affected property location.");
                }
            }
            plugin.getLogger().warning("Could not place property furniture for "
                    + actor.getUniqueId() + ": " + spawnFailure.getMessage());
            return FurniturePlacementResult.SPAWN_FAILED;
        }

        try {
            if (originalStack.getAmount() == 1) {
                actor.getInventory().setItem(slot, null);
            } else {
                org.bukkit.inventory.ItemStack reducedStack = originalStack.clone();
                reducedStack.setAmount(originalStack.getAmount() - 1);
                actor.getInventory().setItem(slot, reducedStack);
            }
        } catch (RuntimeException inventoryFailure) {
            try {
                actor.getInventory().setItem(slot, originalStack);
            } catch (RuntimeException inventoryRollbackFailure) {
                inventoryFailure.addSuppressed(inventoryRollbackFailure);
                plugin.getLogger().severe("Furniture item rollback failed for "
                        + actor.getUniqueId() + "; inspect the player's inventory and property location.");
            }
            try {
                if (display.isValid()) display.remove();
            } catch (RuntimeException cleanupFailure) {
                inventoryFailure.addSuppressed(cleanupFailure);
                plugin.getLogger().severe("Furniture placement entity rollback failed for "
                        + actor.getUniqueId() + "; inspect the affected property location.");
            }
            plugin.getLogger().warning("Could not consume the furniture item for "
                    + actor.getUniqueId() + ": " + inventoryFailure.getMessage());
            return FurniturePlacementResult.INVENTORY_FAILED;
        }

        achievement(actor, "decorator");
        audit(actor, "property.furniture.place", style, "SUCCESS", "material:" + material);
        return FurniturePlacementResult.PLACED;
    }

    public synchronized boolean removeNearestFurniture(Player actor){
        if(!actor.isSneaking())return false;
        for(org.bukkit.entity.Entity entity:actor.getNearbyEntities(3,3,3)){
            if(!(entity instanceof BlockDisplay display)||!display.getPersistentDataContainer().has(furnitureKey,PersistentDataType.STRING))continue;
            Claim claim=claimAt(display.getLocation());if(claim==null||!canBuild(claim,actor.getUniqueId()))continue;
            return removeFurniture(actor,display);
        }
        return false;
    }
    private boolean removeFurniture(Player actor, BlockDisplay display) {
        String style = display.getPersistentDataContainer().get(furnitureKey, PersistentDataType.STRING);
        Material material = switch (style == null ? "" : style) {
            case "chair" -> Material.OAK_STAIRS;
            case "table" -> Material.OAK_SLAB;
            case "lamp" -> Material.LANTERN;
            default -> null;
        };
        if (material == null) return false;

        org.bukkit.inventory.PlayerInventory inventory = actor.getInventory();
        org.bukkit.inventory.ItemStack[] before = inventory.getStorageContents();
        for (int i = 0; i < before.length; i++) {
            if (before[i] != null) before[i] = before[i].clone();
        }

        boolean canFitOne = false;
        for (org.bukkit.inventory.ItemStack existing : before) {
            if (existing == null || existing.getType().isAir()
                    || (existing.isSimilar(new org.bukkit.inventory.ItemStack(material))
                    && existing.getAmount() < existing.getMaxStackSize())) {
                canFitOne = true;
                break;
            }
        }
        if (!canFitOne) {
            actor.sendMessage("§cMake room in your inventory before collecting this furniture.");
            return false;
        }

        java.util.Map<Integer, org.bukkit.inventory.ItemStack> leftovers;
        try {
            leftovers = inventory.addItem(new org.bukkit.inventory.ItemStack(material));
        } catch (RuntimeException inventoryFailure) {
            restoreFurnitureInventory(actor, before, "Furniture collection failed; your original inventory was restored.");
            plugin.getLogger().warning("Could not return property furniture to "
                    + actor.getUniqueId() + ": " + inventoryFailure.getMessage());
            return false;
        }
        if (!leftovers.isEmpty()) {
            restoreFurnitureInventory(actor, before, "Furniture collection could not fit the returned item.");
            return false;
        }

        try {
            display.remove();
        } catch (RuntimeException removalFailure) {
            if (display.isValid()) {
                restoreFurnitureInventory(actor, before,
                        "Furniture could not be removed safely. Your item has been kept in place.");
                plugin.getLogger().warning("Could not remove property furniture for "
                        + actor.getUniqueId() + ": " + removalFailure.getMessage());
                return false;
            }
            // Some entity implementations may report a failure after removal succeeded.
        }
        if (display.isValid()) {
            restoreFurnitureInventory(actor, before,
                    "Furniture could not be removed safely. Your item has been kept in place.");
            return false;
        }

        audit(actor, "property.furniture.remove", style, "SUCCESS", "material:" + material);
        return true;
    }

    private void restoreFurnitureInventory(Player actor, org.bukkit.inventory.ItemStack[] snapshot,
                                           String message) {
        try {
            actor.getInventory().setStorageContents(snapshot);
            actor.sendMessage("§c" + message);
        } catch (RuntimeException rollbackFailure) {
            plugin.getLogger().severe("Could not roll back a property furniture inventory change for "
                    + actor.getUniqueId() + ": " + rollbackFailure.getMessage());
            actor.sendMessage("§cFurniture recovery needs staff attention. Please stop moving items and contact staff.");
        }
    }

    /**
     * Checks whether a first-party owned entity may be spawned at this location.
     * Unclaimed land is available; claimed land requires the actor's build rights.
     */
    public synchronized boolean maySpawnOwnedEntity(UUID actor, Location location) {
        if (actor == null || location == null || location.getWorld() == null) return false;
        try {
            Claim claim = claimAt(location);
            return claim == null || canBuild(claim, actor);
        } catch (RuntimeException unavailable) {
            return false;
        }
    }

    private boolean canBuild(Claim claim,UUID player){
        if(claim==null||player==null)return false;
        if(claim.factionId()!=null){
            try {
                boolean member=plugin.getCommunityModule().factions().isMember(claim.factionId(),player);
                return ClaimProtectionRules.mayBuild(!claim.unavailable(),member);
            } catch(RuntimeException unavailable) { return false; }
        }
        if(claim.townId()!=null){
            try{return ClaimProtectionRules.mayBuild(!claim.unavailable(),
                    plugin.getCommunityModule().settlements().townMembersById(claim.townId()).contains(player));}
            catch(RuntimeException unavailable){return false;}
        }
        if(claim.nationId()!=null){
            try{
                var settlements=plugin.getCommunityModule().settlements();
                boolean member=false;
                for(UUID townId:settlements.nationTownIdsById(claim.nationId()))
                    if(settlements.townMembersById(townId).contains(player)){member=true;break;}
                return ClaimProtectionRules.mayBuild(!claim.unavailable(),member);
            }catch(RuntimeException unavailable){return false;}
        }
        boolean trusted=claim.owner().equals(player)||claim.members().contains(player);
        if(!trusted&&claim.guildId()!=null)try{
            var community=plugin.getCommunityModule().service();
            UUID ownerGuild=community.guildId(claim.owner());
            trusted=claim.guildId().equals(ownerGuild)&&claim.guildId().equals(community.guildId(player));
        }catch(RuntimeException ignored){}
        return ClaimProtectionRules.mayBuild(!claim.unavailable(),trusted);
    }
    private void protect(Player player,Block block,org.bukkit.event.Cancellable event){
        if(!mayBuildAt(player.getUniqueId(),block.getLocation())){
            event.setCancelled(true);
            Claim claim;
            try{claim=claimAt(block.getLocation());}catch(RuntimeException unavailable){claim=null;}
            if(claim==null||claim.unavailable())player.sendMessage("§cProperty protection is temporarily unavailable here. This action was blocked for safety.");
            else player.sendMessage("§cThis property belongs to "+Bukkit.getOfflinePlayer(claim.owner()).getName()+".");
        }
    }
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void onPlace(BlockPlaceEvent event){protect(event.getPlayer(),event.getBlockPlaced(),event);}
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void onBreak(BlockBreakEvent event){protect(event.getPlayer(),event.getBlock(),event);}
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void onInteract(PlayerInteractEvent event){
        if(event.getAction()==org.bukkit.event.block.Action.RIGHT_CLICK_BLOCK
                &&event.getClickedBlock()!=null){
            String pending=pendingFurniturePlacements.remove(event.getPlayer().getUniqueId());
            if(pending!=null){
                event.setCancelled(true);
                FurniturePlacementResult result = placeFurnitureAt(event.getPlayer(), pending,
                        event.getClickedBlock().getRelative(BlockFace.UP));
                String message = switch (result) {
                    case PLACED -> "§aFurniture placed.";
                    case INVALID_TARGET -> "§cThat is not a valid furniture placement target.";
                    case TARGET_NOT_EMPTY -> "§cChoose an empty block above the surface where you want the furniture.";
                    case PROPERTY_UNCLAIMED -> "§cFurniture can only be placed inside a claimed property.";
                    case PROPERTY_DATA_UNAVAILABLE -> "§cProperty protection data is unavailable here. Placement was blocked for safety.";
                    case NO_BUILD_PERMISSION -> "§cYou do not have build permission for this property.";
                    case MISSING_ITEM -> "§cThe matching furniture item is no longer in your inventory.";
                    case SPAWN_FAILED -> "§cFurniture could not be created. Your item was not consumed.";
                    case INVENTORY_FAILED -> "§cFurniture placement could not consume the item safely. Check your inventory and contact staff if needed.";
                };
                event.getPlayer().sendMessage(message);
                return;
            }
        }
        if(event.getClickedBlock()==null)return;
        if(!mayBuildAt(event.getPlayer().getUniqueId(),event.getClickedBlock().getLocation()))event.setCancelled(true);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event){
        pendingFurniturePlacements.remove(event.getPlayer().getUniqueId());
    }
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void onFurnitureInteract(PlayerInteractEntityEvent event){
        if(event.getRightClicked() instanceof Hanging hanging){
            if(!mayBuildAt(event.getPlayer().getUniqueId(),hanging.getLocation()))event.setCancelled(true);
            return;
        }
        if(!(event.getRightClicked() instanceof BlockDisplay display)||!display.getPersistentDataContainer().has(furnitureKey,PersistentDataType.STRING))return;
        event.setCancelled(true);
        if(mayBuildAt(event.getPlayer().getUniqueId(),display.getLocation())){
            if(!event.getPlayer().isSneaking()){event.getPlayer().sendMessage("§eSneak while interacting to pick up this furniture.");return;}
            if(removeFurniture(event.getPlayer(),display))event.getPlayer().sendMessage("§aFurniture picked up.");
        }
    }
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void onArmorStandManipulate(PlayerArmorStandManipulateEvent event){
        if(!mayBuildAt(event.getPlayer().getUniqueId(),event.getRightClicked().getLocation()))event.setCancelled(true);
    }
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void onEntityDamage(EntityDamageByEntityEvent event){
        Player player=null;
        if(event.getDamager() instanceof Player direct)player=direct;
        else if(event.getDamager() instanceof Projectile projectile&&projectile.getShooter() instanceof Player shooter)player=shooter;
        if(player==null)return;
        if(!mayBuildAt(player.getUniqueId(),event.getEntity().getLocation()))event.setCancelled(true);
    }
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void onBucketEmpty(PlayerBucketEmptyEvent event){Block target=event.getBlockClicked().getRelative(event.getBlockFace());if(!mayBuildAt(event.getPlayer().getUniqueId(),target.getLocation()))event.setCancelled(true);}
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void onBucketFill(PlayerBucketFillEvent event){if(!mayBuildAt(event.getPlayer().getUniqueId(),event.getBlockClicked().getLocation()))event.setCancelled(true);}
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void onHangingPlace(HangingPlaceEvent event){if(!mayBuildAt(event.getPlayer().getUniqueId(),event.getBlock().getLocation()))event.setCancelled(true);}
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void onHangingBreak(HangingBreakByEntityEvent event){if(!(event.getRemover() instanceof Player player))return;if(!mayBuildAt(player.getUniqueId(),event.getEntity().getLocation()))event.setCancelled(true);}

    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void onEntityChangeBlock(EntityChangeBlockEvent event){if(claimedOrUnavailable(event.getBlock().getLocation()))event.setCancelled(true);}
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void onBlockExplosion(BlockExplodeEvent event){event.blockList().removeIf(block->claimedOrUnavailable(block.getLocation()));}
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void onIgnite(BlockIgniteEvent event){
        Claim claim;
        try{claim=claimAt(event.getBlock().getLocation());}
        catch(RuntimeException unavailable){event.setCancelled(true);return;}
        if(claim==null)return;
        Player igniter=event.getPlayer();
        boolean identified=igniter!=null;
        boolean trusted=identified&&canBuild(claim,igniter.getUniqueId());
        if(!ClaimProtectionRules.mayIgnite(identified,trusted))event.setCancelled(true);
    }
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void onBurn(BlockBurnEvent event){if(claimedOrUnavailable(event.getBlock().getLocation()))event.setCancelled(true);}
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void onSpread(BlockSpreadEvent event){if(claimedOrUnavailable(event.getBlock().getLocation()))event.setCancelled(true);}
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void onFluid(BlockFromToEvent event){if(claimedOrUnavailable(event.getToBlock().getLocation()))event.setCancelled(true);}
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void onPistonExtend(BlockPistonExtendEvent event){
        if(claimedOrUnavailable(event.getBlock().getLocation())
                ||claimedOrUnavailable(event.getBlock().getRelative(event.getDirection()).getLocation())){
            event.setCancelled(true);return;
        }
        for(Block block:event.getBlocks())if(claimedOrUnavailable(block.getLocation())
                ||claimedOrUnavailable(block.getRelative(event.getDirection()).getLocation())){
            event.setCancelled(true);return;
        }
    }
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void onPistonRetract(BlockPistonRetractEvent event){
        if(claimedOrUnavailable(event.getBlock().getLocation())
                ||claimedOrUnavailable(event.getBlock().getRelative(event.getDirection()).getLocation())){
            event.setCancelled(true);return;
        }
        for(Block block:event.getBlocks())if(claimedOrUnavailable(block.getLocation())
                ||claimedOrUnavailable(block.getRelative(event.getDirection()).getLocation())){
            event.setCancelled(true);return;
        }
    }
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void onEntityExplosion(EntityExplodeEvent event){event.blockList().removeIf(block->claimedOrUnavailable(block.getLocation()));}
    private void audit(Player player,String action,String target,String status,String detail){
        if(player==null||plugin.getAuditModule()==null)return;
        PostCommitAudit.record(
                () -> plugin.getAuditModule().audit().record(player.getName(),player.getUniqueId(),action,target,status,detail),
                message -> plugin.getLogger().warning("[Property] "+message));
    }
    private void achievement(Player player,String id){try{plugin.getQuestModule().service().awardAchievement(player,id);}catch(RuntimeException ignored){}}
    private boolean save(YamlConfiguration y,Player actor,String action,String target){
        try{
            dataStore.save(y);
            audit(actor,action,target,"SUCCESS","");
            return true;
        }catch(IOException failure){plugin.getLogger().severe("Property save failed: "+failure.getMessage());return false;}
    }
    private boolean featureEnabled(String featureId) {
        var registry = plugin.getModuleRegistry();
        return registry != null && registry.isFeatureEnabled(featureId);
    }

}
