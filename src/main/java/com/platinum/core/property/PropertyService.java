package com.platinum.core.property;

import com.platinum.Platinum;
import org.bukkit.Bukkit;
import org.bukkit.Location;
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
import org.bukkit.event.block.BlockFromToEvent;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.bukkit.event.block.BlockSpreadEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.player.PlayerInteractEvent;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Chunk-sized player property claims, trusted builders and persistent home points. */
public final class PropertyService implements Listener {
    public record Claim(String key,UUID owner,String world,int chunkX,int chunkZ,List<UUID> members,String name) { }
    private final Platinum plugin;
    private final File file;
    public PropertyService(Platinum plugin){this.plugin=plugin;File dir=new File(plugin.getDataFolder(),"properties");this.file=new File(dir,"properties.yml");}
    private String key(World world,int x,int z){return world.getUID()+"_"+x+"_"+z;}
    private YamlConfiguration load(){return YamlConfiguration.loadConfiguration(file);}
    private int maximumClaims(){return Math.max(1,Math.min(10,plugin.getConfig().getInt("core.properties.maximum-claims-per-player",1)));}
    public synchronized Claim current(Player player){return claimAt(player.getLocation());}
    public synchronized Claim claimAt(Location location){
        if(location==null||location.getWorld()==null)return null;
        String key=key(location.getWorld(),location.getBlockX()>>4,location.getBlockZ()>>4);
        YamlConfiguration y=load();String path="claims."+key;String owner=y.getString(path+".owner");
        if(owner==null)return null;
        try{
            List<UUID> members=new ArrayList<>();for(String value:y.getStringList(path+".members"))try{members.add(UUID.fromString(value));}catch(IllegalArgumentException ignored){}
            return new Claim(key,UUID.fromString(owner),y.getString(path+".world",location.getWorld().getName()),
                    y.getInt(path+".chunk-x"),y.getInt(path+".chunk-z"),List.copyOf(members),y.getString(path+".name","Player Property"));
        }catch(IllegalArgumentException corrupt){return null;}
    }
    public synchronized boolean claim(Player actor){
        if(!plugin.getConfig().getBoolean("core.properties.enabled",true))return false;
        if(current(actor)!=null)return false;
        try { var spawn=plugin.getSpawnVillageModule().service().bounds(); if(spawn!=null&&spawn.contains(actor.getLocation()))return false; }
        catch(RuntimeException ignored) { }
        YamlConfiguration y=load();ConfigurationSection claims=y.getConfigurationSection("claims");
        int owned=0;
        if(claims!=null)for(String id:claims.getKeys(false))
            if(actor.getUniqueId().toString().equals(y.getString("claims."+id+".owner")))owned++;
        if(owned>=maximumClaims())return false;
        World world=actor.getWorld();int cx=actor.getLocation().getBlockX()>>4,cz=actor.getLocation().getBlockZ()>>4;
        String key=key(world,cx,cz);if(y.contains("claims."+key))return false;
        String path="claims."+key;
        y.set(path+".owner",actor.getUniqueId().toString());y.set(path+".world",world.getName());
        y.set(path+".chunk-x",cx);y.set(path+".chunk-z",cz);y.set(path+".name",actor.getName()+"'s Property");
        y.set(path+".members",List.of());y.set(path+".public-visit",false);y.set(path+".created-at",System.currentTimeMillis());
        return save(y,actor,"property.claim",key);
    }
    public synchronized boolean unclaim(Player actor){
        Claim claim=current(actor);if(claim==null||!claim.owner().equals(actor.getUniqueId()))return false;
        YamlConfiguration y=load();y.set("claims."+claim.key(),null);\n        String homePath="homes."+actor.getUniqueId();\n        if(claim.world().equals(y.getString(homePath+".world"))){\n            double hx=y.getDouble(homePath+".x"),hz=y.getDouble(homePath+".z");\n            if((((int)Math.floor(hx))>>4)==claim.chunkX()&&(((int)Math.floor(hz))>>4)==claim.chunkZ())y.set(homePath,null);\n        }\n        return save(y,actor,"property.unclaim",claim.key());
    }
    public synchronized boolean trust(Player owner,UUID target){
        Claim claim=current(owner);if(claim==null||!claim.owner().equals(owner.getUniqueId())||target.equals(owner.getUniqueId()))return false;
        YamlConfiguration y=load();String path="claims."+claim.key()+".members";List<String> members=new ArrayList<>(y.getStringList(path));
        if(members.size()>=20||members.contains(target.toString()))return false;
        members.add(target.toString());y.set(path,members);return save(y,owner,"property.trust",target.toString());
    }
    public synchronized boolean untrust(Player owner,UUID target){
        Claim claim=current(owner);if(claim==null||!claim.owner().equals(owner.getUniqueId()))return false;
        YamlConfiguration y=load();String path="claims."+claim.key()+".members";List<String> members=new ArrayList<>(y.getStringList(path));
        if(!members.remove(target.toString()))return false;y.set(path,members);return save(y,owner,"property.untrust",target.toString());
    }
    public synchronized boolean setHome(Player actor){
        Claim claim=current(actor);if(claim==null||!canBuild(claim,actor.getUniqueId()))return false;
        Location l=actor.getLocation();YamlConfiguration y=load();String path="homes."+actor.getUniqueId();
        y.set(path+".world",l.getWorld().getName());y.set(path+".x",l.getX());y.set(path+".y",l.getY());y.set(path+".z",l.getZ());
        y.set(path+".yaw",l.getYaw());y.set(path+".pitch",l.getPitch());
        return save(y,actor,"property.home.set",claim.key());
    }
    public synchronized boolean teleportHome(Player actor){
        YamlConfiguration y=load();String path="homes."+actor.getUniqueId();World world=Bukkit.getWorld(y.getString(path+".world",""));
        if(world==null||!y.contains(path+".x"))return false;
        Location target=new Location(world,y.getDouble(path+".x"),y.getDouble(path+".y"),y.getDouble(path+".z"),
                (float)y.getDouble(path+".yaw"),(float)y.getDouble(path+".pitch"));
        return actor.teleport(target);
    }
    public synchronized List<UUID> trusted(Player actor){Claim claim=current(actor);if(claim==null)return List.of();return claim.members();}
    private boolean canBuild(Claim claim,UUID player){return claim.owner().equals(player)||claim.members().contains(player);}
    private void protect(Player player,Block block,org.bukkit.event.Cancellable event){
        Claim claim=claimAt(block.getLocation());if(claim!=null&&!canBuild(claim,player.getUniqueId())){
            event.setCancelled(true);player.sendMessage("§cThis property belongs to "+Bukkit.getOfflinePlayer(claim.owner()).getName()+".");
        }
    }
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void onPlace(BlockPlaceEvent event){protect(event.getPlayer(),event.getBlockPlaced(),event);}
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void onBreak(BlockBreakEvent event){protect(event.getPlayer(),event.getBlock(),event);}
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void onInteract(PlayerInteractEvent event){
        if(event.getClickedBlock()==null)return;
        Claim claim=claimAt(event.getClickedBlock().getLocation());
        if(claim!=null&&!canBuild(claim,event.getPlayer().getUniqueId()))event.setCancelled(true);
    }
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void onEntityDamage(EntityDamageByEntityEvent event){
        if(!(event.getDamager() instanceof Player player))return;
        Claim claim=claimAt(event.getEntity().getLocation());
        if(claim!=null&&!canBuild(claim,player.getUniqueId()))event.setCancelled(true);
    }
    @EventHandler(ignoreCancelled=true)
    public void onBlockExplosion(BlockExplodeEvent event){event.blockList().removeIf(block->claimAt(block.getLocation())!=null);}
    @EventHandler(ignoreCancelled=true)
    public void onBurn(BlockBurnEvent event){if(claimAt(event.getBlock().getLocation())!=null)event.setCancelled(true);}
    @EventHandler(ignoreCancelled=true)
    public void onSpread(BlockSpreadEvent event){if(claimAt(event.getBlock().getLocation())!=null)event.setCancelled(true);}
    @EventHandler(ignoreCancelled=true)
    public void onFluid(BlockFromToEvent event){if(claimAt(event.getToBlock().getLocation())!=null)event.setCancelled(true);}
    @EventHandler(ignoreCancelled=true)
    public void onPistonExtend(BlockPistonExtendEvent event){
        for(Block block:event.getBlocks())if(claimAt(block.getLocation())!=null||claimAt(block.getRelative(event.getDirection()).getLocation())!=null){event.setCancelled(true);return;}
    }
    @EventHandler(ignoreCancelled=true)
    public void onPistonRetract(BlockPistonRetractEvent event){
        for(Block block:event.getBlocks())if(claimAt(block.getLocation())!=null||claimAt(block.getRelative(event.getDirection()).getLocation())!=null){event.setCancelled(true);return;}
    }
    @EventHandler(ignoreCancelled=true)
    public void onEntityExplosion(EntityExplodeEvent event){event.blockList().removeIf(block->claimAt(block.getLocation())!=null);}
    private boolean save(YamlConfiguration y,Player actor,String action,String target){
        try{
            Files.createDirectories(file.toPath().getParent());Path temp=file.toPath().resolveSibling(file.getName()+".tmp");
            y.save(temp.toFile());
            try{Files.move(temp,file.toPath(),StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);}
            catch(java.nio.file.AtomicMoveNotSupportedException ignored){Files.move(temp,file.toPath(),StandardCopyOption.REPLACE_EXISTING);}
            try{if(plugin.getAuditModule()!=null)plugin.getAuditModule().audit().record(actor.getName(),actor.getUniqueId(),action,target,"SUCCESS","");}
            catch(RuntimeException ignored){}
            return true;
        }catch(IOException failure){plugin.getLogger().severe("Property save failed: "+failure.getMessage());return false;}
    }
}
