package com.platinum.core.community;

import io.papermc.paper.ban.BanListType;
import io.papermc.paper.event.player.AsyncChatEvent;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

import com.platinum.Platinum;
import com.platinum.core.module.ModuleContext;
import com.platinum.core.quest.ChallengePeriods;
import java.time.LocalDate;
import java.time.ZoneOffset;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import com.platinum.core.combat.CombatTagService;
import com.platinum.core.spawn.SpawnVillageSafetyRules;

import java.io.File;
import java.io.IOException;
import java.util.Date;
import java.util.ArrayList;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/** Durable social, guild, moderation and mailbox services. */
public final class CommunityService implements Listener {
    public record Mail(String id,String from,String subject,String body,long sentAt,boolean read) { }
    public record GuildInfo(UUID id,String name,int level,long xp,String role,long nextLevelXp) { }
    public record GuildChallenge(String id,String title,String description,String objective,String period,long target,long rewardXp) { }
    public record GuildChallengeState(GuildChallenge challenge,long progress,boolean completed) { }
    public record Report(String id,String reporter,String target,String reason,long createdAt,String status,String reviewedBy,long reviewedAt) { }
    public record ModerationEntry(String actor,String action,String target,String reason,long createdAt,long expiresAt) { }
    private record PendingModeration(String action,UUID target,long duration) { }
    private record PendingTeleport(UUID requester,long expiresAtMillis) { }
    private record PendingPartyTravel(UUID leader,long expiresAtMillis,Location destination) { }
    private final Map<UUID,List<PendingPartyTravel>> pendingPartyTravel=new LinkedHashMap<>();
    private static final long PARTY_TRAVEL_REQUEST_LIFETIME_MS=60_000L;
    private final Map<UUID,List<PendingTeleport>> pendingTeleports=new LinkedHashMap<>();
    private final Map<UUID,Long> lastTeleportRequestNanos=new LinkedHashMap<>();
    private final Platinum plugin;
    private final ModuleContext moduleContext;
    private final File file;
    private final File moderationFile;
    private final java.util.concurrent.ConcurrentHashMap<UUID,Long> activeMutes=new java.util.concurrent.ConcurrentHashMap<>();
    private static final List<GuildChallenge> GUILD_CHALLENGES=List.of(
            new GuildChallenge("guild_daily_supplies","Guild Supply Drive","Gather 100 logs together today.","gather_wood","daily",100,100),
            new GuildChallenge("guild_weekly_hunt","Guild Monster Hunt","Defeat 100 hostile monsters together this week.","monster_hunter","weekly",100,250));
    private YamlConfiguration cache;
    private final java.util.concurrent.ConcurrentHashMap<UUID,UUID> pendingMail=new java.util.concurrent.ConcurrentHashMap<>();
    private final java.util.concurrent.ConcurrentHashMap<UUID,UUID> pendingReports=new java.util.concurrent.ConcurrentHashMap<>();
    private final java.util.concurrent.ConcurrentHashMap<UUID,PendingModeration> pendingModeration=new java.util.concurrent.ConcurrentHashMap<>();
    private final java.util.Set<UUID> partyChatEnabled=java.util.concurrent.ConcurrentHashMap.newKeySet();
    private final java.util.Set<UUID> guildChatEnabled=java.util.concurrent.ConcurrentHashMap.newKeySet();
    public CommunityService(ModuleContext moduleContext){
        this.moduleContext=java.util.Objects.requireNonNull(moduleContext,"moduleContext");
        this.plugin=(Platinum)moduleContext.plugin();
        java.nio.file.Path communityPath = com.platinum.core.setup.TestModeStoragePaths.resolve(
                plugin.getDataFolder().toPath(), moduleContext.storageScope(), "community/community.yml");
        File dir=communityPath.getParent().toFile();this.file=communityPath.toFile();
        this.moderationFile=new File(dir,"moderation.yml");loadActiveMutes();
    }
    private static String plainText(String value) {
        return PlainTextComponentSerializer.plainText().serialize(
                LegacyComponentSerializer.legacySection().deserialize(value == null ? "" : value));
    }

    private static String plainText(Component value) {
        return PlainTextComponentSerializer.plainText().serialize(value == null ? Component.empty() : value);
    }

    private void loadActiveMutes(){
        YamlConfiguration y;
        try {
            y = ModerationStore.load(moderationFile);
        } catch (IOException failure) {
            plugin.getLogger().severe("Moderation data could not be loaded safely; moderation actions are held: "
                    + failure.getMessage());
            return;
        }
        ConfigurationSection section=y.getConfigurationSection("mutes");if(section==null)return;
        long now=System.currentTimeMillis();
        for(String key:section.getKeys(false))try{
            UUID id=UUID.fromString(key);long until=y.getLong("mutes."+key+".until",0L);
            if(until>now)activeMutes.put(id,until);
        }catch(IllegalArgumentException ignored){}
    }
    private String cleanModerationReason(String reason){
        String clean=reason==null?"":plainText(reason).replaceAll("[\\p{Cntrl}]"," ").trim();
        return clean.length()>=10&&clean.length()<=300?clean:null;
    }
    private boolean saveModeration(YamlConfiguration y){
        try{
            ModerationStore.save(moderationFile, y);
            return true;
        }catch(IOException failure){plugin.getLogger().severe("Moderation data save failed: "+failure.getMessage());return false;}
    }
    private YamlConfiguration moderationCopy(){
        try {
            return ModerationStore.load(moderationFile);
        } catch (IOException failure) {
            plugin.getLogger().severe("Moderation data is unavailable; refusing to overwrite it: " + failure.getMessage());
            throw new IllegalStateException("Moderation data could not be recovered safely.", failure);
        }
    }
    private void recordModeration(YamlConfiguration y,Player actor,String action,String target,String reason,long expiresAt){
        List<Map<?,?>> old=y.getMapList("actions");List<Map<String,Object>> rows=new ArrayList<>();
        for(Map<?,?> row:old){Map<String,Object> copy=new LinkedHashMap<>();row.forEach((k,v)->copy.put(String.valueOf(k),v));rows.add(copy);}
        Map<String,Object> row=new java.util.LinkedHashMap<>();row.put("actor",actor.getUniqueId().toString());row.put("action",action);
        row.put("target",target);row.put("reason",reason);row.put("created-at",System.currentTimeMillis());row.put("expires-at",expiresAt);
        rows.add(row);if(rows.size()>1000)rows= new ArrayList<>(rows.subList(rows.size()-1000,rows.size()));y.set("actions",rows);
    }
    private void audit(Player actor, String action, String target, String outcome, String detail) {
        try {
            if (plugin.getAuditModule() != null && plugin.getAuditModule().audit() != null) {
                plugin.getAuditModule().audit().record(actor.getName(), actor.getUniqueId(),
                        action, target, outcome, detail);
            }
        } catch (RuntimeException failure) {
            plugin.getLogger().warning("Could not record community moderation audit: " + failure.getMessage());
        }
    }

    private boolean canModerate(Player moderator,String capability){
        return plugin.getCapabilityService().allows(moderator,"admin.panel")||plugin.getCapabilityService().allows(moderator,capability);
    }
    private boolean protectedStaffTarget(Player moderator,Player target){
        if(target==null)return true;
        boolean protectedStaff=ModerationTargetRules.isProtectedStaff(target.isOp(),
                target.hasPermission("platinum.admin"),target.hasPermission("platinum.developer"),
                target.hasPermission("platinum.moderator")||target.hasPermission("platinum.moderator.reports")
                        ||target.hasPermission("platinum.moderator.warn")||target.hasPermission("platinum.moderator.mute")
                        ||target.hasPermission("platinum.moderator.kick")||target.hasPermission("platinum.moderator.tempban"));
        return !ModerationTargetRules.mayAct(plugin.getCapabilityService().allows(moderator,"admin.panel"),protectedStaff);
    }
    public synchronized boolean warn(Player moderator,Player target,String reason){
        if(!featureEnabled("community.moderation")
                ||!canModerate(moderator,"moderator.players.warn")
                ||target==null||moderator.getUniqueId().equals(target.getUniqueId())||protectedStaffTarget(moderator,target))return false;
        String clean=cleanModerationReason(reason);if(clean==null)return false;
        YamlConfiguration y=moderationCopy();recordModeration(y,moderator,"WARN",target.getUniqueId().toString(),clean,0L);
        if(!saveModeration(y))return false;
        audit(moderator,"moderation.warn",target.getUniqueId().toString(),"SUCCESS",clean);
        target.sendMessage(Component.text("You have received a staff warning: ", NamedTextColor.RED)
                    .append(Component.text(clean, NamedTextColor.WHITE)));
        moderator.sendMessage(Component.text("Warning recorded for "+target.getName()+".", NamedTextColor.GREEN));return true;
    }
    public synchronized boolean mute(Player moderator,Player target,long minutes,String reason){
        if(!featureEnabled("community.moderation")
                ||!canModerate(moderator,"moderator.players.mute")
                ||target==null||moderator.getUniqueId().equals(target.getUniqueId())||protectedStaffTarget(moderator,target)||minutes<1||minutes>10080)return false;
        String clean=cleanModerationReason(reason);if(clean==null)return false;
        long now=System.currentTimeMillis(),duration=minutes*60_000L,until=now>Long.MAX_VALUE-duration?Long.MAX_VALUE:now+duration;
        YamlConfiguration y=moderationCopy();String path="mutes."+target.getUniqueId();
        y.set(path+".until",until);y.set(path+".by",moderator.getUniqueId().toString());y.set(path+".reason",clean);
        recordModeration(y,moderator,"MUTE",target.getUniqueId().toString(),clean,until);
        if(!saveModeration(y))return false;
        activeMutes.put(target.getUniqueId(),until);audit(moderator,"moderation.mute",target.getUniqueId().toString(),"SUCCESS","until:"+until+"; "+clean);
        target.sendMessage(Component.text("You are muted for "+minutes+" minute(s). Reason: "+clean, NamedTextColor.RED));
        moderator.sendMessage(Component.text("Chat mute applied to "+target.getName()+".", NamedTextColor.GREEN));return true;
    }
    public synchronized boolean unmute(Player moderator,String targetName){
        if(!featureEnabled("community.moderation")
                ||!canModerate(moderator,"moderator.players.mute")
                ||targetName==null||targetName.isBlank())return false;
        UUID id=Bukkit.getOfflinePlayer(targetName).getUniqueId();YamlConfiguration y=moderationCopy();
        if(!y.contains("mutes."+id)&&!activeMutes.containsKey(id))return false;
        y.set("mutes."+id,null);recordModeration(y,moderator,"UNMUTE",id.toString(),"Mute removed by staff.",0L);
        if(!saveModeration(y))return false;activeMutes.remove(id);
        Player target=Bukkit.getPlayer(id);if(target!=null)target.sendMessage(Component.text("Your chat mute has been removed.", NamedTextColor.GREEN));
        audit(moderator,"moderation.unmute",id.toString(),"SUCCESS","");moderator.sendMessage(Component.text("Chat mute removed for "+targetName+".", NamedTextColor.GREEN));return true;
    }
    public synchronized boolean kick(Player moderator,Player target,String reason){
        if(!featureEnabled("community.moderation")
                ||!canModerate(moderator,"moderator.players.kick")
                ||target==null||moderator.getUniqueId().equals(target.getUniqueId())||protectedStaffTarget(moderator,target))return false;
        String clean=cleanModerationReason(reason);if(clean==null)return false;
        YamlConfiguration y=moderationCopy();recordModeration(y,moderator,"KICK",target.getUniqueId().toString(),clean,0L);
        if(!saveModeration(y))return false;
        audit(moderator,"moderation.kick",target.getUniqueId().toString(),"SUCCESS",clean);
        target.kick(Component.text("You were kicked by staff. Reason: " + clean, NamedTextColor.RED));
        moderator.sendMessage(Component.text("Kick recorded for "+target.getName()+".", NamedTextColor.GREEN));return true;
    }
    public synchronized boolean tempBan(Player moderator,String targetName,long hours,String reason){
        if(!featureEnabled("community.moderation")
                ||!canModerate(moderator,"moderator.players.tempban")
                ||targetName==null||targetName.isBlank()||hours<1||hours>720
                ||targetName.equalsIgnoreCase(moderator.getName()))return false;
        Player target=Bukkit.getPlayerExact(targetName);
        if(target==null||protectedStaffTarget(moderator,target))return false;
        String clean=cleanModerationReason(reason);if(clean==null)return false;
        long now=System.currentTimeMillis(),duration=hours*3_600_000L,until=now>Long.MAX_VALUE-duration?Long.MAX_VALUE:now+duration;
        Date expires=new Date(until);var offline=Bukkit.getOfflinePlayer(targetName);
        if(offline.isBanned())return false;
        String source="PlatinumBridge moderation:"+moderator.getUniqueId();
        try{
            var profileBans = Bukkit.getBanList(BanListType.PROFILE);
            var createdBan = profileBans.addBan(offline.getPlayerProfile(), clean, expires, source);
            if (createdBan == null || !source.equals(createdBan.getSource())) {
                pardonOnlyOurBan(targetName, source);
                return false;            }
        } catch (RuntimeException failure) {
            pardonOnlyOurBan(targetName, source);
            return false;
        }
        YamlConfiguration y=moderationCopy();String banPath="bans."+target.getUniqueId();
        y.set(banPath+".until",until);y.set(banPath+".by",moderator.getUniqueId().toString());y.set(banPath+".source",source);y.set(banPath+".reason",clean);
        recordModeration(y,moderator,"TEMPBAN",target.getUniqueId().toString(),clean,until);
        if(!saveModeration(y)){pardonOnlyOurBan(targetName,source);return false;}
        audit(moderator,"moderation.tempban",target.getUniqueId().toString(),"SUCCESS","until:"+until+"; "+clean);
        target.kick(Component.text("Temporarily banned. Reason: " + clean, NamedTextColor.RED));
        moderator.sendMessage(Component.text(targetName+" has been temporarily banned.", NamedTextColor.GREEN));return true;
    }
    private void pardonOnlyOurBan(String targetName,String expectedSource) {
        try {
            var profileBans = Bukkit.getBanList(BanListType.PROFILE);
            var entry = profileBans.getBanEntry(Bukkit.getOfflinePlayer(targetName).getPlayerProfile());
            if (entry != null && expectedSource.equals(entry.getSource())) {
                entry.remove();
            }
        } catch(RuntimeException failure) {
            plugin.getLogger().warning("Could not safely roll back a temporary ban for "+targetName+": "+failure.getMessage());
        }
    }

    public synchronized boolean unban(Player moderator,String targetName){
        if(!featureEnabled("community.moderation")
                ||!canModerate(moderator,"moderator.players.tempban")
                ||targetName==null||targetName.isBlank())return false;
        var offline=Bukkit.getOfflinePlayer(targetName);UUID id=offline.getUniqueId();
        YamlConfiguration y=moderationCopy();String banPath="bans."+id;
        if(!y.contains(banPath)||!offline.isBanned())return false;
        String expectedSource=y.getString(banPath+".source","");
        var profileBans = Bukkit.getBanList(BanListType.PROFILE);
        var currentBan = profileBans.getBanEntry(offline.getPlayerProfile());
        if(currentBan==null||expectedSource.isBlank()||!expectedSource.equals(currentBan.getSource()))return false;
        currentBan.remove();y.set(banPath,null);
        recordModeration(y,moderator,"UNBAN",id.toString(),"Staff-created temporary ban removed.",0L);
        if(!saveModeration(y))plugin.getLogger().warning("Unban history could not be persisted for "+id);
        audit(moderator,"moderation.unban",id.toString(),"SUCCESS","");moderator.sendMessage(Component.text(targetName+" has been unbanned.", NamedTextColor.GREEN));return true;
    }
    private boolean canViewModerationHistory(Player viewer){
        if(viewer==null)return false;
        var capabilities=plugin.getCapabilityService();
        return capabilities.allows(viewer,"admin.panel")
                ||capabilities.allows(viewer,"moderator.reports.review")
                ||capabilities.allows(viewer,"moderator.players.warn")
                ||capabilities.allows(viewer,"moderator.players.mute")
                ||capabilities.allows(viewer,"moderator.players.kick")
                ||capabilities.allows(viewer,"moderator.players.tempban");
    }

    public synchronized int moderationHistoryCount(Player viewer){
        if(!canViewModerationHistory(viewer)||!featureEnabled("community.moderation"))return 0;
        return moderationCopy().getMapList("actions").size();
    }

    public synchronized List<ModerationEntry> moderationHistory(Player viewer,int offset,int limit){
        if(!canViewModerationHistory(viewer)||!featureEnabled("community.moderation"))return List.of();
        List<Map<?,?>> rows=moderationCopy().getMapList("actions");List<ModerationEntry> result=new ArrayList<>();
        int safeLimit=Math.max(1,Math.min(100,limit));
        int safeOffset=Math.max(0,offset);
        int end=Math.max(0,rows.size()-safeOffset);
        int start=Math.max(0,end-safeLimit);
        for(int i=end-1;i>=start;i--){
            Map<?,?> row=rows.get(i);Object actor=row.get("actor"),action=row.get("action"),target=row.get("target"),reason=row.get("reason"),created=row.get("created-at"),expires=row.get("expires-at");
            if(actor instanceof String a&&action instanceof String act&&target instanceof String t){
                result.add(new ModerationEntry(a,act,t,reason instanceof String r?r:"",created instanceof Number n?n.longValue():0L,
                        expires instanceof Number n?n.longValue():0L));
            }
        }
        return List.copyOf(result);
    }

    public boolean eligibleModerationTarget(Player moderator,Player target){
        return moderator!=null&&target!=null&&!moderator.getUniqueId().equals(target.getUniqueId())&&!protectedStaffTarget(moderator,target);
    }
    public boolean beginModeration(Player moderator,UUID targetId,String action,long duration){
        if(moderator==null||targetId==null||!featureEnabled("community.moderation"))return false;
        Player target=Bukkit.getPlayer(targetId);if(!eligibleModerationTarget(moderator,target))return false;
        String capability=switch(action==null?"":action.toLowerCase(java.util.Locale.ROOT)){
            case "warn"->"moderator.players.warn";case "mute"->"moderator.players.mute";
            case "kick"->"moderator.players.kick";case "tempban"->"moderator.players.tempban";default->null;};
        if(capability==null||!canModerate(moderator,capability))return false;
        if("mute".equalsIgnoreCase(action)&&(duration<1||duration>10080))return false;
        if("tempban".equalsIgnoreCase(action)&&(duration<1||duration>720))return false;
        if(!"mute".equalsIgnoreCase(action)&&!"tempban".equalsIgnoreCase(action)&&duration!=0)return false;
        pendingMail.remove(moderator.getUniqueId());pendingReports.remove(moderator.getUniqueId());
        pendingModeration.put(moderator.getUniqueId(),new PendingModeration(action.toUpperCase(java.util.Locale.ROOT),targetId,duration));
        moderator.closeInventory();
        moderator.sendMessage(Component.text("Enter a factual reason (10–300 characters) in chat, or type cancel.", NamedTextColor.YELLOW));
        return true;
    }

    public boolean isMuted(UUID player){
        if(!featureEnabled("community.moderation"))return false;
        Long until=activeMutes.get(player);if(until==null)return false;
        if(until>System.currentTimeMillis())return true;
        activeMutes.remove(player,until);return false;
    }

    public synchronized List<UUID> friends(UUID player){
        List<UUID> result=new ArrayList<>();
        for(String value:load().getStringList("friends."+player))try{result.add(UUID.fromString(value));}catch(IllegalArgumentException ignored){}
        return List.copyOf(result);
    }
    public synchronized List<UUID> pendingFriendRequests(UUID player){
        if(player==null)return List.of();
        List<UUID> result=new ArrayList<>();
        for(String value:load().getStringList("friend-requests."+player)) {
            try {
                UUID requester=UUID.fromString(value);
                if(interactionAllowed(player,requester))result.add(requester);
            } catch(IllegalArgumentException ignored) { }
        }
        return List.copyOf(result);
    }
    public synchronized List<UUID> blockedUsers(UUID owner) {
        if (owner == null) return List.of();
        List<UUID> result = new ArrayList<>();
        for (String value : load().getStringList("blocks." + owner)) {
            try { result.add(UUID.fromString(value)); } catch (IllegalArgumentException ignored) { }
        }
        return List.copyOf(result);
    }

    public record BlockHistoryEntry(String action, UUID target, long createdAt) { }

    private void recordBlockHistory(YamlConfiguration yaml, UUID owner, String action, UUID target) {
        String root = "block-history." + owner;
        List<Map<?, ?>> existing = yaml.getMapList(root);
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Map<?, ?> row : existing) {
            Map<String, Object> copy = new LinkedHashMap<>();
            row.forEach((key, value) -> copy.put(String.valueOf(key), value));
            rows.add(copy);
        }
        Map<String, Object> entry = new LinkedHashMap<>();
        entry.put("action", action);
        entry.put("target", target.toString());
        entry.put("created-at", System.currentTimeMillis());
        rows.add(entry);
        if (rows.size() > 1000) rows = new ArrayList<>(rows.subList(rows.size() - 1000, rows.size()));
        yaml.set(root, rows);
    }

    public synchronized List<BlockHistoryEntry> blockHistory(UUID owner, int offset, int limit) {
        if (owner == null) return List.of();
        List<Map<?, ?>> rows = load().getMapList("block-history." + owner);
        int safeLimit = Math.max(1, Math.min(100, limit));
        int safeOffset = Math.max(0, offset);
        int end = Math.max(0, rows.size() - safeOffset);
        int start = Math.max(0, end - safeLimit);
        List<BlockHistoryEntry> result = new ArrayList<>();
        for (int index = end - 1; index >= start; index--) {
            Map<?, ?> row = rows.get(index);
            try {
                result.add(new BlockHistoryEntry(
                        String.valueOf(row.containsKey("action") ? row.get("action") : "UNKNOWN"),
                        UUID.fromString(String.valueOf(row.get("target"))),
                        Long.parseLong(String.valueOf(row.get("created-at")))));
            } catch (RuntimeException invalid) {
                plugin.getLogger().warning("Invalid social block history entry for " + owner + "; entry hidden.");
            }
        }
        return List.copyOf(result);
    }

    public synchronized int blockHistoryCount(UUID owner) {
        return owner == null ? 0 : load().getMapList("block-history." + owner).size();
    }

    public synchronized boolean blockUser(Player actor, UUID target) {
        if (!featureEnabled("community.core") || actor == null || target == null
                || actor.getUniqueId().equals(target)) return false;
        YamlConfiguration y = copy();
        String owner = actor.getUniqueId().toString();
        String other = target.toString();
        String path = "blocks." + owner;
        List<String> blocked = new ArrayList<>(y.getStringList(path));
        if (blocked.contains(other) || blocked.size() >= 36) return false;
        blocked.add(other);
        y.set(path, blocked);
        recordBlockHistory(y, actor.getUniqueId(), "BLOCK", target);
        removeValue(y, "friends." + owner, other);
        removeValue(y, "friends." + other, owner);
        removeValue(y, "friend-requests." + owner, other);
        removeValue(y, "friend-requests." + other, owner);
        boolean saved = save(y, actor, "community.block", other);
        if (saved) {
            pendingMail.entrySet().removeIf(entry -> entry.getKey().equals(actor.getUniqueId())
                    || entry.getKey().equals(target) || entry.getValue().equals(actor.getUniqueId())
                    || entry.getValue().equals(target));
            pendingTeleports.remove(actor.getUniqueId());
            pendingTeleports.remove(target);
            pendingTeleports.values().forEach(requests ->
                    requests.removeIf(request -> request.requester().equals(actor.getUniqueId())
                            || request.requester().equals(target)));
            pendingTeleports.entrySet().removeIf(entry -> entry.getValue().isEmpty());
        }
        return saved;
    }

    public synchronized boolean unblockUser(Player actor, UUID target) {
        if (!featureEnabled("community.core") || actor == null || target == null) return false;
        YamlConfiguration y = copy();
        String path = "blocks." + actor.getUniqueId();
        List<String> blocked = new ArrayList<>(y.getStringList(path));
        if (!blocked.remove(target.toString())) return false;
        y.set(path, blocked);
        recordBlockHistory(y, actor.getUniqueId(), "UNBLOCK", target);
        return save(y, actor, "community.unblock", target.toString());
    }

    /** Shared social permission check for other community services before inviting or joining. */
    public synchronized boolean mayInteract(UUID actor, UUID target) {
        return interactionAllowed(actor, target);
    }

    private boolean interactionAllowed(UUID actor, UUID target) {
        if (actor == null || target == null || actor.equals(target)) return false;
        YamlConfiguration y = load();
        return SocialBlockRules.mayInteract(
                y.getStringList("blocks." + actor).contains(target.toString()),
                y.getStringList("blocks." + target).contains(actor.toString()));
    }

    private UUID guildOwner(UUID guildId) {
        if (guildId == null) return null;
        try { return UUID.fromString(load().getString("guilds." + guildId + ".owner", "")); }
        catch (IllegalArgumentException invalid) { return null; }
    }
    public synchronized boolean requestFriend(Player actor,UUID target){
        if(actor==null||!interactionAllowed(actor.getUniqueId(),target)||friends(actor.getUniqueId()).contains(target))return false;
        YamlConfiguration y=copy();String path="friend-requests."+target;
        List<String> requests=new ArrayList<>(y.getStringList(path));
        if(requests.contains(actor.getUniqueId().toString()))return false;
        if(requests.size()>=50)return false;
        requests.add(actor.getUniqueId().toString());y.set(path,requests);
        return save(y,actor,"community.friend.request",target.toString());
    }
    public synchronized boolean acceptFriend(Player actor,UUID requester){
        if(actor==null||!interactionAllowed(actor.getUniqueId(),requester))return false;
        YamlConfiguration y=copy();String requestPath="friend-requests."+actor.getUniqueId();
        List<String> requests=new ArrayList<>(y.getStringList(requestPath));
        if(!requests.remove(requester.toString()))return false;
        addUnique(y,"friends."+actor.getUniqueId(),requester.toString());
        addUnique(y,"friends."+requester,actor.getUniqueId().toString());
        y.set(requestPath,requests);
        boolean saved=save(y,actor,"community.friend.accept",requester.toString());
        if(saved){achievement(actor,"first_friend");Player online=org.bukkit.Bukkit.getPlayer(requester);if(online!=null)achievement(online,"first_friend");}
        return saved;
    }
    public synchronized boolean removeFriend(Player actor,UUID target){
        if(actor==null||target==null||actor.getUniqueId().equals(target))return false;
        YamlConfiguration y=copy();removeValue(y,"friends."+actor.getUniqueId(),target.toString());
        removeValue(y,"friends."+target,actor.getUniqueId().toString());
        return save(y,actor,"community.friend.remove",target.toString());
    }
    public synchronized UUID partyLeader(UUID member){
        YamlConfiguration y=load();ConfigurationSection section=y.getConfigurationSection("parties");
        if(section==null)return null;
        for(String leader:section.getKeys(false)){
            List<String> members=y.getStringList("parties."+leader+".members");
            if(members.contains(member.toString()))try{return UUID.fromString(leader);}catch(IllegalArgumentException ignored){}
        }
        return null;
    }
    public synchronized String partyRole(UUID member) {
        if(member==null)return "member";
        UUID leader = partyLeader(member);
        if (leader == null) return "member";
        if (leader.equals(member)) return "owner";
        return PartyRoleRules.normalize(load().getString("parties." + leader + ".roles." + member, "member"));
    }

    public synchronized List<UUID> partyMembers(UUID member) {
        if(member==null)return List.of();
        UUID leader=partyLeader(member);
        if(leader==null)return List.of();
        List<UUID> members=new ArrayList<>();
        for(String value:load().getStringList("parties."+leader+".members")) {
            try { members.add(UUID.fromString(value)); }
            catch(IllegalArgumentException ignored) { }
        }
        return List.copyOf(members);
    }

    public synchronized List<UUID> pendingPartyInvites(UUID player){
        if(player==null||partyLeader(player)!=null)return List.of();
        YamlConfiguration y=copy();
        String path="party-invites."+player;
        List<String> valid=new ArrayList<>(),removed=new ArrayList<>();
        List<UUID> expiredIds=new ArrayList<>(),result=new ArrayList<>();
        long now=System.currentTimeMillis();
        long expiry=plugin.getConfig().getLong("core.community.party-invite-expiry-seconds",0L);
        for(String value:y.getStringList(path)){
            try{
                UUID leader=UUID.fromString(value);
                long createdAt=y.getLong("party-invite-created."+player+"."+leader,0L);
                if(!leader.equals(partyLeader(leader))
                        ||!interactionAllowed(player,leader)
                        ||CommunityInviteExpiryRules.expired(createdAt,now,expiry)){
                    removed.add(value);expiredIds.add(leader);
                    continue;
                }
                valid.add(value);result.add(leader);
            }catch(IllegalArgumentException invalid){removed.add(value);}
        }
        if(!removed.isEmpty()){
            y.set(path,valid);
            for(UUID expiredId:expiredIds)y.set("party-invite-created."+player+"."+expiredId,null);
            Player actor=Bukkit.getPlayer(player);
            if(actor!=null)save(y,actor,"community.party.invite.expire","count="+removed.size());
        }
        return List.copyOf(result);
    }
    public synchronized List<UUID> pendingGuildInvites(UUID player){
        if(player==null||guildId(player)!=null)return List.of();
        YamlConfiguration y=copy();
        String path="guild-invites."+player;
        List<String> valid=new ArrayList<>(),removed=new ArrayList<>();
        List<UUID> expiredIds=new ArrayList<>(),result=new ArrayList<>();
        long now=System.currentTimeMillis();
        long expiry=plugin.getConfig().getLong("core.community.guild-invite-expiry-seconds",0L);
        for(String value:y.getStringList(path)){
            try{
                UUID guild=UUID.fromString(value);
                UUID owner=guildOwner(guild);
                long createdAt=y.getLong("guild-invite-created."+player+"."+guild,0L);
                if(owner==null||!guild.equals(guildId(owner))||!interactionAllowed(player,owner)
                        ||CommunityInviteExpiryRules.expired(createdAt,now,expiry)){
                    removed.add(value);expiredIds.add(guild);
                    continue;
                }
                valid.add(value);result.add(guild);
            }catch(IllegalArgumentException invalid){removed.add(value);}
        }
        if(!removed.isEmpty()){
            y.set(path,valid);
            for(UUID expiredId:expiredIds)y.set("guild-invite-created."+player+"."+expiredId,null);
            Player actor=Bukkit.getPlayer(player);
            if(actor!=null)save(y,actor,"community.guild.invite.expire","count="+removed.size());
        }
        return List.copyOf(result);
    }
    public synchronized int partySize(UUID member){UUID leader=partyLeader(member);return leader==null?0:load().getStringList("parties."+leader+".members").size();}
    public boolean partyChatEnabled(UUID member){return member!=null&&partyChatEnabled.contains(member);}
    public boolean guildChatEnabled(UUID member){return member!=null&&guildChatEnabled.contains(member);}
    public boolean togglePartyChat(Player actor){
        if(actor==null||partyLeader(actor.getUniqueId())==null)return false;
        UUID id=actor.getUniqueId();
        if(!partyChatEnabled.remove(id)){
            guildChatEnabled.remove(id);
            partyChatEnabled.add(id);
            actor.sendMessage(Component.text("Party chat enabled. Your messages will only be sent to your party.",NamedTextColor.AQUA));
        }else actor.sendMessage(Component.text("Party chat disabled. Your messages will return to public chat.",NamedTextColor.GRAY));
        return true;
    }
    public boolean toggleGuildChat(Player actor){
        if(actor==null||guildId(actor.getUniqueId())==null)return false;
        UUID id=actor.getUniqueId();
        if(!guildChatEnabled.remove(id)){
            partyChatEnabled.remove(id);
            guildChatEnabled.add(id);
            actor.sendMessage(Component.text("Guild chat enabled. Your messages will only be sent to your guild.",NamedTextColor.GOLD));
        }else actor.sendMessage(Component.text("Guild chat disabled. Your messages will return to public chat.",NamedTextColor.GRAY));
        return true;
    }
    public synchronized boolean createParty(Player actor){
        YamlConfiguration y=copy();if(partyLeader(actor.getUniqueId())!=null)return false;
        String leader=actor.getUniqueId().toString();y.set("parties."+leader+".members",List.of(leader));
        y.set("parties."+leader+".roles."+leader,"owner");
        boolean saved=save(y,actor,"community.party.create",leader);if(saved)achievement(actor,"party_founder");return saved;
    }
    public synchronized boolean inviteParty(Player leader,UUID target){
        if(leader==null||target==null)return false;
        YamlConfiguration y=copy();UUID owner=partyLeader(leader.getUniqueId());
        if(owner==null||!PartyRoleRules.canInvite(partyRole(leader.getUniqueId()))
                ||!interactionAllowed(leader.getUniqueId(),target)||partyLeader(target)!=null)return false;
        String path="party-invites."+target;List<String> invites=new ArrayList<>(y.getStringList(path));
        long now=System.currentTimeMillis();
        long expiry=plugin.getConfig().getLong("core.community.party-invite-expiry-seconds",0L);
        invites.removeIf(value->{
            try{
                UUID existing=UUID.fromString(value);
                long createdAt=y.getLong("party-invite-created."+target+"."+existing,0L);
                if(CommunityInviteExpiryRules.expired(createdAt,now,expiry)){
                    y.set("party-invite-created."+target+"."+existing,null);
                    return true;
                }
                return false;
            }catch(IllegalArgumentException invalid){return true;}
        });
        if(invites.size()>=20||invites.contains(owner.toString()))return false;
        invites.add(owner.toString());y.set(path,invites);
        y.set("party-invite-created."+target+"."+owner,now);
        return save(y,leader,"community.party.invite",target.toString());
    }
    public synchronized boolean acceptPartyInvite(Player actor,UUID leader){
        if(actor==null||!interactionAllowed(actor.getUniqueId(),leader))return false;
        YamlConfiguration y=copy();String invitePath="party-invites."+actor.getUniqueId();
        List<String> invites=new ArrayList<>(y.getStringList(invitePath));
        if(!invites.contains(leader.toString()))return false;
        String createdAtPath="party-invite-created."+actor.getUniqueId()+"."+leader;
        long createdAt=y.getLong(createdAtPath,0L);
        long expiry=plugin.getConfig().getLong("core.community.party-invite-expiry-seconds",0L);
        if(CommunityInviteExpiryRules.expired(createdAt,System.currentTimeMillis(),expiry)){
            invites.remove(leader.toString());y.set(invitePath,invites);y.set(createdAtPath,null);
            save(y,actor,"community.party.invite.expire",leader.toString());
            return false;
        }
        invites.remove(leader.toString());y.set(createdAtPath,null);
        String partyPath="parties."+leader;
        List<String> members=new ArrayList<>(y.getStringList(partyPath+".members"));
        if(members.isEmpty()||members.size()>=Math.max(2,Math.min(10,plugin.getConfig().getInt("core.community.maximum-party-size",5))))return false;
        if(partyLeader(actor.getUniqueId())!=null)return false;
        members.add(actor.getUniqueId().toString());y.set(partyPath+".members",members);y.set(invitePath,invites);
        y.set(partyPath+".roles."+actor.getUniqueId(),"member");
        return save(y,actor,"community.party.join",leader.toString());
    }
    public synchronized boolean leaveParty(Player actor){
        return actor != null && leaveParty(actor, partyLeader(actor.getUniqueId()));
    }
    public synchronized boolean leaveParty(Player actor,UUID expectedPartyLeader){
        if(actor==null||expectedPartyLeader==null)return false;
        UUID leader=partyLeader(actor.getUniqueId());
        if(!expectedPartyLeader.equals(leader))return false;
        YamlConfiguration y=copy();
        String path="parties."+leader;
        List<String> members=new ArrayList<>(y.getStringList(path+".members"));
        if(!members.remove(actor.getUniqueId().toString()))return false;
        y.set(path+".roles."+actor.getUniqueId(),null);
        if(members.isEmpty()){
            y.set(path,null);
        }else{
            if(leader.equals(actor.getUniqueId())){
                String next=members.remove(0);
                List<String> remaining=new ArrayList<>(members);remaining.add(next);
                String nextPath="parties."+next;
                y.set(nextPath+".members",remaining);
                for(String memberId:remaining){
                    String role=memberId.equals(next)?"owner":
                            PartyRoleRules.normalize(y.getString(path+".roles."+memberId,"member"));
                    y.set(nextPath+".roles."+memberId,role);
                }
                y.set(path,null);
            }else y.set(path+".members",members);
        }
        boolean saved=save(y,actor,"community.party.leave",leader.toString());
        if(saved)partyChatEnabled.remove(actor.getUniqueId());
        return saved;
    }
    public synchronized boolean transferPartyLeadership(Player owner,UUID target) {
        return owner != null && transferPartyLeadership(owner,target,partyLeader(owner.getUniqueId()));
    }
    public synchronized boolean transferPartyLeadership(Player owner,UUID target,UUID expectedPartyLeader) {
        if(owner==null||target==null||expectedPartyLeader==null)return false;
        UUID currentLeader=partyLeader(owner.getUniqueId());
        if(!expectedPartyLeader.equals(currentLeader)||!currentLeader.equals(owner.getUniqueId())
                ||target.equals(owner.getUniqueId()))return false;
        YamlConfiguration y=copy();
        String currentPath="parties."+currentLeader;
        List<String> members=new ArrayList<>(y.getStringList(currentPath+".members"));
        if(!members.contains(target.toString()))return false;
        String nextPath="parties."+target;
        if(y.contains(nextPath))return false;
        y.set(nextPath+".members",members);
        for(String memberId:members){
            String role=PartyRoleRules.roleAfterLeadershipTransfer(
                    memberId,owner.getUniqueId().toString(),target.toString(),
                    y.getString(currentPath+".roles."+memberId,"member"));
            y.set(nextPath+".roles."+memberId,role);
        }
        y.set(currentPath,null);
        return save(y,owner,"community.party.leadership.transfer",target.toString());
    }

    public synchronized boolean togglePartyOfficer(Player owner,UUID target) {
        if(owner==null||target==null)return false;
        UUID leader=partyLeader(owner.getUniqueId());
        if(leader==null||!leader.equals(owner.getUniqueId())
                ||!PartyRoleRules.canManageRanks(partyRole(owner.getUniqueId())))return false;
        YamlConfiguration y=copy();
        String path="parties."+leader;
        if(!y.getStringList(path+".members").contains(target.toString())
                ||target.equals(owner.getUniqueId()))return false;
        String rolePath=path+".roles."+target;
        String role=PartyRoleRules.normalize(y.getString(rolePath,"member"));
        y.set(rolePath,"officer".equals(role)?"member":"officer");
        return save(y,owner,"community.party.rank",target.toString());
    }
    public synchronized UUID guildId(UUID member){
        YamlConfiguration y=load();ConfigurationSection section=y.getConfigurationSection("guilds");if(section==null)return null;
        for(String id:section.getKeys(false))if(y.getStringList("guilds."+id+".members").contains(member.toString()))
            try{return UUID.fromString(id);}catch(IllegalArgumentException ignored){}
        return null;
    }
    public synchronized List<UUID> allGuildIds(){
        ConfigurationSection guilds=load().getConfigurationSection("guilds");
        if(guilds==null)return List.of();
        List<UUID> result=new ArrayList<>();
        for(String value:guilds.getKeys(false))try{result.add(UUID.fromString(value));}catch(IllegalArgumentException ignored){}
        return List.copyOf(result);
    }
    public synchronized UUID guildOwnerId(UUID id){
        if(id==null)return null;
        try{return UUID.fromString(load().getString("guilds."+id+".owner",""));}
        catch(IllegalArgumentException invalid){return null;}
    }
    public synchronized List<UUID> guildMembersById(UUID id){
        if(id==null)return List.of();
        List<UUID> result=new ArrayList<>();
        for(String value:load().getStringList("guilds."+id+".members"))
            try{result.add(UUID.fromString(value));}catch(IllegalArgumentException invalid){return List.of();}
        return List.copyOf(result);
    }

    public synchronized boolean createGuild(Player actor,String name){
        String cleanName=name==null?"":plainText(name).replaceAll("[\\p{Cntrl}]"," ").trim();
        if(guildId(actor.getUniqueId())!=null||cleanName.isBlank()||cleanName.length()>24)return false;
        YamlConfiguration y=copy();String id=UUID.randomUUID().toString();
        y.set("guilds."+id+".name",cleanName);y.set("guilds."+id+".owner",actor.getUniqueId().toString());
        y.set("guilds."+id+".members",List.of(actor.getUniqueId().toString()));
        y.set("guilds."+id+".level",1);y.set("guilds."+id+".xp",0L);
        y.set("guilds."+id+".roles."+actor.getUniqueId(),"owner");
        boolean saved=save(y,actor,"community.guild.create",id);if(saved)achievement(actor,"guild_founder");return saved;
    }
    public synchronized boolean inviteGuild(Player owner,UUID target){
        if(owner==null||target==null||owner.getUniqueId().equals(target))return false;
        UUID id=guildId(owner.getUniqueId());if(id==null||!interactionAllowed(owner.getUniqueId(),target)||guildId(target)!=null)return false;
        GuildInfo actorRole=guildInfo(owner.getUniqueId());
        if(actorRole==null||!GuildRoleRules.canInvite(actorRole.role()))return false;
        if(load().getStringList("guilds."+id+".members").size()>=Math.max(2,Math.min(100,plugin.getConfig().getInt("core.community.maximum-guild-size",50))))return false;
        YamlConfiguration y=copy();String path="guild-invites."+target;List<String> invites=new ArrayList<>(y.getStringList(path));
        long now=System.currentTimeMillis();
        long expiry=plugin.getConfig().getLong("core.community.guild-invite-expiry-seconds",0L);
        invites.removeIf(value->{
            try{
                UUID existing=UUID.fromString(value);
                long createdAt=y.getLong("guild-invite-created."+target+"."+existing,0L);
                if(CommunityInviteExpiryRules.expired(createdAt,now,expiry)){
                    y.set("guild-invite-created."+target+"."+existing,null);
                    return true;
                }
                return false;
            }catch(IllegalArgumentException invalid){return true;}
        });
        if(invites.size()>=Math.max(1,Math.min(100,plugin.getConfig().getInt("core.community.maximum-guild-size",50)))||invites.contains(id.toString()))return false;
        invites.add(id.toString());y.set(path,invites);
        y.set("guild-invite-created."+target+"."+id,now);
        return save(y,owner,"community.guild.invite",target.toString());
    }
    public synchronized boolean acceptGuildInvite(Player actor,UUID guild){
        if(actor==null||!interactionAllowed(actor.getUniqueId(),guildOwner(guild)))return false;
        YamlConfiguration y=copy();String path="guild-invites."+actor.getUniqueId();List<String> invites=new ArrayList<>(y.getStringList(path));
        if(!invites.contains(guild.toString())||guildId(actor.getUniqueId())!=null)return false;
        String createdAtPath="guild-invite-created."+actor.getUniqueId()+"."+guild;
        long createdAt=y.getLong(createdAtPath,0L);
        long expiry=plugin.getConfig().getLong("core.community.guild-invite-expiry-seconds",0L);
        if(CommunityInviteExpiryRules.expired(createdAt,System.currentTimeMillis(),expiry)){
            invites.remove(guild.toString());y.set(path,invites);y.set(createdAtPath,null);
            save(y,actor,"community.guild.invite.expire",guild.toString());
            return false;
        }
        invites.remove(guild.toString());y.set(createdAtPath,null);
        String membersPath="guilds."+guild+".members";List<String> members=new ArrayList<>(y.getStringList(membersPath));
        if(members.isEmpty()||members.size()>=Math.max(2,Math.min(100,plugin.getConfig().getInt("core.community.maximum-guild-size",50))))return false;
        members.add(actor.getUniqueId().toString());y.set(membersPath,members);y.set(path,invites);
        y.set("guilds."+guild+".roles."+actor.getUniqueId(),"member");
        return save(y,actor,"community.guild.join",guild.toString());
    }
    public synchronized boolean leaveGuild(Player actor) {
        return leaveGuild(actor, null);
    }

    /** Leaves only the guild represented by the confirmation snapshot when an expected ID is supplied. */
    public synchronized boolean leaveGuild(Player actor, UUID expectedGuildId) {
        if (actor == null) return false;
        UUID id = guildId(actor.getUniqueId());
        if (id == null || (expectedGuildId != null && !id.equals(expectedGuildId))) return false;
        YamlConfiguration y = copy();
        String path = "guilds." + id;
        List<String> members = new ArrayList<>(y.getStringList(path + ".members"));
        if (!members.remove(actor.getUniqueId().toString())) return false;
        y.set(path + ".roles." + actor.getUniqueId(), null);
        if (members.isEmpty()) {
            try {
                java.math.BigDecimal bankBalance = plugin.getEconomyModule().service()
                        .balance(GuildBankService.accountId(id));
                if (bankBalance == null || bankBalance.signum() > 0) return false;
            } catch (RuntimeException unavailable) {
                // Never disband a guild when its treasury balance cannot be verified.
                return false;
            }
            y.set(path, null);
        } else {
            if (actor.getUniqueId().toString().equals(y.getString(path + ".owner"))) {
                String next = members.get(0);
                y.set(path + ".owner", next);
                y.set(path + ".roles." + next, "owner");
            }
            y.set(path + ".members", members);
        }
        boolean saved = save(y, actor, "community.guild.leave", id.toString());
        if (saved) guildChatEnabled.remove(actor.getUniqueId());
        return saved;
    }
    private long guildChallengePeriod(String period){return ChallengePeriods.key(LocalDate.now(ZoneOffset.UTC),period);}
    public synchronized List<GuildChallengeState> guildChallengeStates(Player member){
        UUID id=guildId(member.getUniqueId());if(id==null)return List.of();
        YamlConfiguration y=copy();List<GuildChallengeState> states=new ArrayList<>();boolean changed=false;
        for(GuildChallenge challenge:GUILD_CHALLENGES){
            String path="guilds."+id+".challenges."+challenge.id()+".";long period=guildChallengePeriod(challenge.period());
            if(y.getLong(path+"period")!=period){y.set(path+"period",period);y.set(path+"progress",0L);y.set(path+"completed",false);changed=true;}
            states.add(new GuildChallengeState(challenge,y.getLong(path+"progress",0L),y.getBoolean(path+"completed",false)));
        }
        if(changed)save(y,member,"community.guild.challenge.rotate",id.toString());
        return List.copyOf(states);
    }
    public synchronized void advanceGuildChallenge(Player member,String objective){
        if(!featureEnabled("community.core"))return;
        UUID id=guildId(member.getUniqueId());if(id==null)return;
        for(GuildChallenge challenge:GUILD_CHALLENGES){
            if(!challenge.objective().equals(objective))continue;
            YamlConfiguration y=copy();String path="guilds."+id+".challenges."+challenge.id()+".";
            long period=guildChallengePeriod(challenge.period());
            long oldPeriod=y.getLong(path+"period",0L),progress=oldPeriod==period?y.getLong(path+"progress",0L):0L;
            boolean completed=oldPeriod==period&&y.getBoolean(path+"completed",false);
            if(completed)return;
            long next=Math.min(challenge.target(),progress+1);y.set(path+"period",period);y.set(path+"progress",next);
            long previousGuildXp=0L;
            long updatedGuildXp=0L;
            if(next>=challenge.target()){
                y.set(path+"completed",true);
                String guildPath="guilds."+id;previousGuildXp=Math.max(0L,y.getLong(guildPath+".xp",0L));
                updatedGuildXp=GuildProgression.addXp(previousGuildXp,challenge.rewardXp());
                y.set(guildPath+".xp",updatedGuildXp);y.set(guildPath+".level",GuildProgression.levelFor(updatedGuildXp));
            }
            if(!save(y,member,"community.guild.challenge.progress",challenge.id()))return;
            if(next>=challenge.target()){
                for(UUID memberId:guildMembers(member.getUniqueId())){
                    Player online=Bukkit.getPlayer(memberId);
                    if(online!=null)online.sendMessage(Component.text("Guild challenge complete: "+challenge.title()+"! +"+challenge.rewardXp()+" Guild XP", NamedTextColor.GOLD));
                }
                announceGuildLevelUp(id,previousGuildXp,updatedGuildXp);
            }
            return;
        }
    }

    public synchronized List<UUID> guildMembers(UUID member){
        UUID id=guildId(member);if(id==null)return List.of();
        List<UUID> members=new ArrayList<>();
        for(String value:load().getStringList("guilds."+id+".members"))try{members.add(UUID.fromString(value));}catch(IllegalArgumentException ignored){}
        return List.copyOf(members);
    }
    public synchronized GuildInfo guildInfo(UUID member){
        UUID id=guildId(member);if(id==null)return null;YamlConfiguration y=load();String path="guilds."+id;
        String role=GuildRoleRules.normalize(y.getString(path+".roles."+member,
                y.getString(path+".owner","").equals(member.toString())?"owner":"member"));
        int level=Math.max(1,Math.min(10,y.getInt(path+".level",1)));long xp=Math.max(0,y.getLong(path+".xp",0));
        return new GuildInfo(id,y.getString(path+".name","Guild"),level,xp,role,GuildProgression.nextLevelThreshold(level));
    }
    public synchronized boolean transferGuildLeadership(Player owner,UUID target) {
        return owner != null && transferGuildLeadership(owner,target,guildId(owner.getUniqueId()));
    }
    public synchronized boolean transferGuildLeadership(Player owner,UUID target,UUID expectedGuildId) {
        if(owner==null||target==null||expectedGuildId==null||target.equals(owner.getUniqueId()))return false;
        UUID id=guildId(owner.getUniqueId());
        if(id==null||!expectedGuildId.equals(id))return false;
        String path="guilds."+id;
        YamlConfiguration y=copy();
        String currentOwner=y.getString(path+".owner","");
        if(!currentOwner.equals(owner.getUniqueId().toString()))return false;
        List<String> members=new ArrayList<>(y.getStringList(path+".members"));
        if(!members.contains(owner.getUniqueId().toString())
                ||!members.contains(target.toString()))return false;
        String targetRolePath=path+".roles."+target;
        String targetRole=GuildRoleRules.normalize(y.getString(targetRolePath,"member"));
        if("owner".equals(targetRole))return false;
        for(String memberId:members){
            String role=GuildRoleRules.roleAfterLeadershipTransfer(
                    memberId,owner.getUniqueId().toString(),target.toString(),
                    y.getString(path+".roles."+memberId,"member"));
            y.set(path+".roles."+memberId,role);
        }
        y.set(path+".owner",target.toString());
        return save(y,owner,"community.guild.leadership.transfer",target.toString());
    }

    public synchronized boolean toggleGuildOfficer(Player owner,UUID target){
        UUID id=guildId(owner.getUniqueId());GuildInfo actorRole=guildInfo(owner.getUniqueId());
        if(id==null||actorRole==null||!GuildRoleRules.canManageRanks(actorRole.role()))return false;
        YamlConfiguration y=copy();String membersPath="guilds."+id+".members";
        if(!y.getStringList(membersPath).contains(target.toString())||target.equals(owner.getUniqueId()))return false;
        String rolePath="guilds."+id+".roles."+target;String role=y.getString(rolePath,"member");
        y.set(rolePath,"officer".equals(role)?"member":"officer");
        return save(y,owner,"community.guild.rank",target.toString());
    }
    public synchronized boolean awardGuildXp(Player member,long amount){
        if(member==null||amount<=0||!featureEnabled("community.core"))return false;UUID id=guildId(member.getUniqueId());if(id==null)return false;
        YamlConfiguration y=copy();String path="guilds."+id;long previousXp=Math.max(0L,y.getLong(path+".xp",0L));
        long next=GuildProgression.addXp(previousXp,amount);
        int newLevel=GuildProgression.levelFor(next);
        y.set(path+".xp",next);y.set(path+".level",newLevel);
        if(!save(y,member,"community.guild.progress",id.toString()))return false;
        announceGuildLevelUp(id,previousXp,next);
        return true;
    }

    private void announceGuildLevelUp(UUID guildId,long previousXp,long currentXp){
        int levelsGained=GuildProgression.levelsGained(previousXp,currentXp);
        if(levelsGained<=0)return;
        int level=GuildProgression.levelFor(currentXp);
        for(UUID memberId:guildMembers(guildId)){
            Player online=Bukkit.getPlayer(memberId);
            if(online!=null)online.sendMessage(Component.text(
                    "Your guild reached Level "+level+"! ("+levelsGained+" level"+(levelsGained==1?"":"s")+" gained)",
                    NamedTextColor.GOLD));
        }
    }
    public synchronized String guildName(UUID member){
        UUID id=guildId(member);return id==null?null:guildNameById(id);
    }
    public synchronized String guildNameById(UUID id){return id==null?null:load().getString("guilds."+id+".name");}
    public synchronized void beginReport(Player reporter,UUID target){
        if(reporter==null||target==null||reporter.getUniqueId().equals(target))return;
        if(!featureEnabled("community.reports")){reporter.sendMessage("§cPlayer reports are unavailable.");return;}
        long last=load().getLong("report-cooldowns."+reporter.getUniqueId(),0L);
        if(ReportCooldownRules.isActive(last,System.currentTimeMillis(),30_000L)){reporter.sendMessage("§cPlease wait before submitting another report.");return;}
        pendingMail.remove(reporter.getUniqueId());pendingReports.put(reporter.getUniqueId(),target);
        reporter.sendMessage("§eType a factual report reason in chat (10–300 characters), or type cancel.");
    }
    public synchronized boolean submitReport(Player reporter,UUID target,String reason){
        if(reporter==null)return false;
        String cleanReason=reason==null?"":plainText(reason).replaceAll("[\\p{Cntrl}]"," ").trim();
        if(!featureEnabled("community.reports")||target==null
                ||reporter.getUniqueId().equals(target)||cleanReason.length()<10||cleanReason.length()>300)return false;
        YamlConfiguration y=copy();
        long now=System.currentTimeMillis();
        String cooldownPath="report-cooldowns."+reporter.getUniqueId();
        long last=y.getLong(cooldownPath,0L);
        if(ReportCooldownRules.isActive(last,now,30_000L))return false;
        List<Map<?,?>> old=y.getMapList("reports");
        if(old.size()>=1000)return false;
        String id=UUID.randomUUID().toString();Map<String,Object> row=new LinkedHashMap<>();
        row.put("id",id);row.put("reporter",reporter.getUniqueId().toString());row.put("target",target.toString());
        row.put("reason",cleanReason);row.put("created-at",now);row.put("status","OPEN");
        List<Map<String,Object>> reports=new ArrayList<>();for(Map<?,?> item:old){Map<String,Object> copy=new LinkedHashMap<>();item.forEach((k,v)->copy.put(String.valueOf(k),v));reports.add(copy);}
        reports.add(row);y.set("reports",reports);y.set(cooldownPath,now);
        boolean saved=save(y,reporter,"community.report.submit",id);
        if(saved){
            for(Player staff:Bukkit.getOnlinePlayers())if(plugin.getCapabilityService().allows(staff,"moderator.reports.review")||plugin.getCapabilityService().allows(staff,"admin.panel"))
                staff.sendMessage("§cA new player report is awaiting review in Developer Centre → Player Reports.");
        }
        return saved;
    }
    public synchronized List<Report> openReports(){
        List<Report> reports=new ArrayList<>();
        for(Map<?,?> row:load().getMapList("reports")){
            if(!"OPEN".equalsIgnoreCase(String.valueOf(row.get("status"))))continue;
            Object created=row.get("created-at"),reviewer=row.get("reviewed-by"),reviewed=row.get("reviewed-at");
            reports.add(new Report(String.valueOf(row.get("id")),String.valueOf(row.get("reporter")),
                    String.valueOf(row.get("target")),String.valueOf(row.get("reason")),
                    created instanceof Number createdAt?createdAt.longValue():0L,"OPEN",
                    reviewer==null?"":String.valueOf(reviewer),reviewed instanceof Number reviewedAt?reviewedAt.longValue():0L));
        }
        return List.copyOf(reports);
    }
    public synchronized boolean resolveReport(Player staff,String id){
        if(staff==null||(!plugin.getCapabilityService().allows(staff,"moderator.reports.review")&&!plugin.getCapabilityService().allows(staff,"admin.panel"))||id==null)return false;
        YamlConfiguration y=copy();List<Map<?,?>> old=y.getMapList("reports");List<Map<String,Object>> reports=new ArrayList<>();boolean found=false;
        for(Map<?,?> item:old){Map<String,Object> row=new LinkedHashMap<>();item.forEach((k,v)->row.put(String.valueOf(k),v));
            if(id.equals(row.get("id"))&&"OPEN".equalsIgnoreCase(String.valueOf(row.get("status")))){
                row.put("status","RESOLVED");row.put("reviewed-by",staff.getUniqueId().toString());row.put("reviewed-at",System.currentTimeMillis());found=true;
            }reports.add(row);}
        if(!found)return false;y.set("reports",reports);return save(y,staff,"community.report.resolve",id);
    }

    public boolean beginMail(Player sender,UUID recipient){
        if(sender==null||!interactionAllowed(sender.getUniqueId(),recipient))return false;
        pendingReports.remove(sender.getUniqueId());pendingMail.put(sender.getUniqueId(),recipient);
        sender.sendMessage("§eType your message in chat (maximum 300 characters), or type cancel.");
        return true;
    }
    @EventHandler
    public void onMailCompose(AsyncChatEvent event){
        Player senderPlayer = event.getPlayer();
        UUID sender = senderPlayer.getUniqueId();
        if(isMuted(sender)){event.setCancelled(true);moduleContext.runTaskLater(()->senderPlayer.sendMessage("§cYou are muted and cannot send chat messages."),0L);return;}
        PendingModeration moderation=pendingModeration.remove(sender);
        if(moderation!=null){
            event.setCancelled(true);String reason=plainText(event.message()).trim();
            moduleContext.runTaskLater(()->{
                Player moderator=senderPlayer;
                if(reason.equalsIgnoreCase("cancel")){moderator.sendMessage("§7Moderation action cancelled.");return;}
                Player target=Bukkit.getPlayer(moderation.target());
                if(target==null){moderator.sendMessage("§cTarget is no longer online; no action was taken.");return;}
                boolean success=switch(moderation.action()){
                    case "WARN"->warn(moderator,target,reason);
                    case "MUTE"->mute(moderator,target,moderation.duration(),reason);
                    case "KICK"->kick(moderator,target,reason);
                    case "TEMPBAN"->tempBan(moderator,target.getName(),moderation.duration(),reason);
                    default->false;
                };
                if(!success)moderator.sendMessage("§cModeration action failed. Check reason length, permissions and target status.");
            },0L);
            return;
        }
        UUID reportTarget=pendingReports.remove(sender);
        UUID recipient=reportTarget==null?pendingMail.remove(sender):null;
        if(reportTarget==null&&recipient==null){
            if(!partyChatEnabled.contains(sender)){
                if(!guildChatEnabled.contains(sender))return;
                event.setCancelled(true);
                String guildMessage=PartyChatRules.clean(plainText(event.message()));
                moduleContext.runTaskLater(()->{
                    if(!PartyChatRules.valid(guildMessage)){
                        senderPlayer.sendMessage(Component.text("Guild messages must contain 1–300 characters.",NamedTextColor.RED));
                        return;
                    }
                    if(!guildChatEnabled.contains(sender))return;
                    UUID guild=guildId(sender);
                    if(guild==null){
                        guildChatEnabled.remove(sender);
                        senderPlayer.sendMessage(Component.text("You are no longer in a guild. Guild chat has been disabled.",NamedTextColor.RED));
                        return;
                    }
                    String name=guildNameById(guild);
                    Component message=Component.text("[Guild"+(name==null?"":": "+name)+"] ",NamedTextColor.GOLD)
                            .append(Component.text(senderPlayer.getName()+": ",NamedTextColor.YELLOW))
                            .append(Component.text(guildMessage,NamedTextColor.WHITE));
                    for(UUID member:guildMembers(sender)){
                        if(!interactionAllowed(sender,member))continue;
                        Player online=Bukkit.getPlayer(member);
                        if(online!=null)online.sendMessage(message);
                    }
                },0L);
                return;
            }
            event.setCancelled(true);
            String partyMessage=PartyChatRules.clean(plainText(event.message()));
            moduleContext.runTaskLater(()->{
                if(!PartyChatRules.valid(partyMessage)){
                    senderPlayer.sendMessage(Component.text("Party messages must contain 1–300 characters.",NamedTextColor.RED));
                    return;
                }
                if(!partyChatEnabled.contains(sender))return;
                if(partyLeader(sender)==null){
                    partyChatEnabled.remove(sender);
                    senderPlayer.sendMessage(Component.text("You are no longer in a party. Party chat has been disabled.",NamedTextColor.RED));
                    return;
                }
                Component message=Component.text("[Party] ",NamedTextColor.DARK_AQUA)
                        .append(Component.text(senderPlayer.getName()+": ",NamedTextColor.AQUA))
                        .append(Component.text(partyMessage,NamedTextColor.WHITE));
                for(UUID member:partyMembers(sender)){
                    if(!interactionAllowed(sender,member))continue;
                    Player online=Bukkit.getPlayer(member);
                    if(online!=null)online.sendMessage(message);
                }
            },0L);
            return;
        }
        event.setCancelled(true);String body=plainText(event.message()).trim();
        moduleContext.runTaskLater(()->{
            if(body.equalsIgnoreCase("cancel")){senderPlayer.sendMessage("§7Composition cancelled.");return;}
            if(reportTarget!=null){
                boolean saved=submitReport(senderPlayer,reportTarget,body);
                senderPlayer.sendMessage(saved?"§aReport submitted privately to staff.":"§cReport could not be saved; use 10–300 characters and try again.");
                return;
            }
            boolean sent=sendMail(senderPlayer,recipient,"Message from "+senderPlayer.getName(),body);
            senderPlayer.sendMessage(sent?"§aMail sent.":"§cMail could not be sent; check the length and recipient mailbox.");
            Player target=Bukkit.getPlayer(recipient);if(sent&&target!=null)target.sendMessage("§eYou have new mail. Open Nether Star → Community → Mailbox.");
        },0L);
    }
    @EventHandler public void onJoin(PlayerJoinEvent event){if(isMuted(event.getPlayer().getUniqueId()))event.getPlayer().sendMessage("§cYour chat mute is still active.");}
    @EventHandler public void onQuit(PlayerQuitEvent event){
        UUID id=event.getPlayer().getUniqueId();        pendingMail.remove(id);pendingReports.remove(id);pendingModeration.remove(id);partyChatEnabled.remove(id);guildChatEnabled.remove(id);
        pendingTeleports.remove(id);
        pendingPartyTravel.remove(id);
        pendingPartyTravel.values().forEach(requests->requests.removeIf(request->request.leader().equals(id)));
        pendingPartyTravel.entrySet().removeIf(entry->entry.getValue().isEmpty());
        pendingTeleports.values().forEach(requests->requests.removeIf(request->request.requester().equals(id)));
        pendingTeleports.entrySet().removeIf(entry->entry.getValue().isEmpty());
        lastTeleportRequestNanos.remove(id);
    }
    private static final long TELEPORT_REQUEST_LIFETIME_MS=60_000L;
    private static final long TELEPORT_REQUEST_COOLDOWN_NANOS=15_000_000_000L;
 
    public synchronized List<UUID> pendingTeleportRequests(UUID target) {
        if(target==null)return List.of();
        List<PendingTeleport> requests=pendingTeleports.get(target);
        if(requests==null)return List.of();
        long now=System.currentTimeMillis();
        requests.removeIf(request->TeleportRequestRules.expired(now,request.expiresAtMillis())
                ||Bukkit.getPlayer(request.requester())==null
                ||!interactionAllowed(request.requester(),target));
        if(requests.isEmpty()){pendingTeleports.remove(target);return List.of();}
        return requests.stream().map(PendingTeleport::requester).toList();
    }

    public synchronized boolean requestTeleport(Player requester,Player target) {
        if(requester==null||target==null||!interactionAllowed(requester.getUniqueId(),target.getUniqueId()))return false;
        long nowNanos=System.nanoTime();
        Long last=lastTeleportRequestNanos.get(requester.getUniqueId());
        boolean cooldownActive=last!=null&&nowNanos-last<TELEPORT_REQUEST_COOLDOWN_NANOS;
        List<PendingTeleport> requests=pendingTeleports.computeIfAbsent(target.getUniqueId(),ignored->new ArrayList<>());
        long currentTime=System.currentTimeMillis();
        requests.removeIf(request->TeleportRequestRules.expired(currentTime,request.expiresAtMillis()));
        boolean duplicate=requests.stream().anyMatch(request->request.requester().equals(requester.getUniqueId()));
        boolean allowed=TeleportRequestRules.mayRequest(
                featureEnabled("community.teleport-requests"),
                requester.getUniqueId().equals(target.getUniqueId()),requester.isOnline()&&target.isOnline(),
                isCombatTagged(requester)||isCombatTagged(target),cooldownActive,requests.size(),duplicate);
        if(!allowed){if(requests.isEmpty())pendingTeleports.remove(target.getUniqueId());return false;}
        long now=System.currentTimeMillis();
        requests.add(new PendingTeleport(requester.getUniqueId(),now>Long.MAX_VALUE-TELEPORT_REQUEST_LIFETIME_MS
                ?Long.MAX_VALUE:now+TELEPORT_REQUEST_LIFETIME_MS));
        lastTeleportRequestNanos.put(requester.getUniqueId(),nowNanos);
        target.sendMessage(Component.text(requester.getName()+" has requested to teleport to you. Open Community Hub to accept or decline.", NamedTextColor.YELLOW));
        requester.sendMessage(Component.text("Teleport request sent to "+target.getName()+". It expires in 60 seconds.", NamedTextColor.GREEN));
        return true;
    }

    public synchronized boolean acceptTeleport(Player target,UUID requesterId) {
        if(target==null||requesterId==null||!target.isOnline())return false;
        List<PendingTeleport> requests=pendingTeleports.get(target.getUniqueId());
        if(requests==null)return false;
        long now=System.currentTimeMillis();
        PendingTeleport request=requests.stream().filter(value->value.requester().equals(requesterId)).findFirst().orElse(null);
        if(request==null||TeleportRequestRules.expired(now,request.expiresAtMillis())
                ||!interactionAllowed(requesterId,target.getUniqueId())){requests.remove(request);if(requests.isEmpty())pendingTeleports.remove(target.getUniqueId());return false;}
        Player requester=Bukkit.getPlayer(requesterId);
        if(requester==null||isCombatTagged(requester)||isCombatTagged(target)
                ||!safeTeleportDestination(target.getLocation())) return false;
        Location destination=target.getLocation().clone();
        return plugin.getTeleportCountdownService().begin(requester, destination,
                "§aTeleport request accepted by "+target.getName()+".",
                () -> TeleportRequestRules.mayComplete(featureEnabled("community.teleport-requests"),
                        requester.isOnline(),target.isOnline(),true,
                        interactionAllowed(requesterId,target.getUniqueId()),
                        isCombatTagged(requester)||isCombatTagged(target),
                        safeTeleportDestination(destination)),
                () -> {
                    synchronized (CommunityService.this) {
                        List<PendingTeleport> current=pendingTeleports.get(target.getUniqueId());
                        if(current!=null) {
                            current.removeIf(value->value.requester().equals(requesterId));
                            if(current.isEmpty()) pendingTeleports.remove(target.getUniqueId());
                        }
                    }
                    target.sendMessage(Component.text(requester.getName()+" has arrived.", NamedTextColor.GREEN));
                });
    }

    public synchronized boolean declineTeleport(Player target,UUID requesterId) {
        if(target==null||requesterId==null)return false;
        List<PendingTeleport> requests=pendingTeleports.get(target.getUniqueId());
        if(requests==null)return false;
        boolean removed=requests.removeIf(request->request.requester().equals(requesterId));
        if(requests.isEmpty())pendingTeleports.remove(target.getUniqueId());
        if(removed){Player requester=Bukkit.getPlayer(requesterId);if(requester!=null)requester.sendMessage(Component.text("Your teleport request was declined.", NamedTextColor.RED));}
        return removed;
    }

    /** Creates one consent request per currently online party member. */
    public synchronized int requestPartyTravel(Player leader) {
        if (leader == null || !leader.isOnline()
                || !featureEnabled("community.party-travel")
                || !leader.getUniqueId().equals(partyLeader(leader.getUniqueId()))
                || isCombatTagged(leader) || !safeTeleportDestination(leader.getLocation())) return 0;
        UUID leaderId=leader.getUniqueId();
        Location destination=leader.getLocation().clone();
        long now=System.currentTimeMillis();
        int sent=0;
        for(UUID member:partyMembers(leaderId)) {
            if(member.equals(leaderId)) continue;
            Player recipient=Bukkit.getPlayer(member);
            List<PendingPartyTravel> requests=pendingPartyTravel.computeIfAbsent(member,ignored->new ArrayList<>());
            requests.removeIf(request->request.expiresAtMillis()<=now);
            boolean duplicate=requests.stream().anyMatch(request->request.leader().equals(leaderId));
            if(!PartyTravelRules.mayOffer(featureEnabled("community.party-travel"),
                    leaderId.equals(partyLeader(leaderId)),partyMembers(leaderId).contains(member),
                    recipient!=null&&recipient.isOnline(),duplicate,
                    recipient!=null&&mayInteract(leaderId,member))) continue;
            requests.add(new PendingPartyTravel(leaderId,now>Long.MAX_VALUE-PARTY_TRAVEL_REQUEST_LIFETIME_MS
                    ?Long.MAX_VALUE:now+PARTY_TRAVEL_REQUEST_LIFETIME_MS,destination.clone()));
            recipient.sendMessage(Component.text(leader.getName()+" invited you to travel with the party. Open Community Hub → Party → Party Travel to accept or decline. Expires in 60 seconds.",NamedTextColor.YELLOW));
            sent++;
        }
        leader.sendMessage(Component.text(sent==0?"No eligible online party members could be invited.":"Party travel invitations sent to "+sent+" member(s).",sent==0?NamedTextColor.RED:NamedTextColor.GREEN));
        return sent;
    }

    public synchronized List<UUID> pendingPartyTravelRequests(UUID recipient) {
        if(recipient==null)return List.of();
        List<PendingPartyTravel> requests=pendingPartyTravel.get(recipient);
        if(requests==null)return List.of();
        long now=System.currentTimeMillis();
        requests.removeIf(request->request.expiresAtMillis()<=now
                ||Bukkit.getPlayer(request.leader())==null
                ||!request.leader().equals(partyLeader(request.leader()))
                ||!partyMembers(request.leader()).contains(recipient)
                ||!mayInteract(request.leader(),recipient));
        if(requests.isEmpty()){pendingPartyTravel.remove(recipient);return List.of();}
        return requests.stream().map(PendingPartyTravel::leader).distinct().toList();
    }

    public synchronized boolean acceptPartyTravel(Player recipient,UUID leaderId) {
        if(recipient==null||leaderId==null||!recipient.isOnline()
                ||!featureEnabled("community.party-travel"))return false;
        List<PendingPartyTravel> requests=pendingPartyTravel.get(recipient.getUniqueId());
        if(requests==null)return false;
        long now=System.currentTimeMillis();
        PendingPartyTravel request=requests.stream().filter(value->value.leader().equals(leaderId)).findFirst().orElse(null);
        Player leader=Bukkit.getPlayer(leaderId);
        boolean member=partyMembers(leaderId).contains(recipient.getUniqueId());
        boolean eligible=PartyTravelRules.mayAccept(featureEnabled("community.party-travel"),member,
                leader!=null&&leader.isOnline(),request!=null&&request.expiresAtMillis()>now,
                isCombatTagged(recipient)||(leader!=null&&isCombatTagged(leader)),
                request!=null&&safeTeleportDestination(request.destination()),
                leaderId.equals(partyLeader(leaderId)),mayInteract(leaderId,recipient.getUniqueId()));
        if(request==null||leader==null||!eligible) {
            requests.removeIf(value->value.leader().equals(leaderId));
            if(requests.isEmpty())pendingPartyTravel.remove(recipient.getUniqueId());
            return false;
        }
        Location destination=request.destination().clone();
        boolean started=plugin.getTeleportCountdownService().begin(recipient,destination,
                "§aYou have joined your party leader.",
                ()->PartyTravelRules.mayComplete(featureEnabled("community.party-travel"),
                        partyMembers(leaderId).contains(recipient.getUniqueId()),
                        Bukkit.getPlayer(leaderId)!=null, true,
                        isCombatTagged(recipient)||(Bukkit.getPlayer(leaderId)!=null
                                &&isCombatTagged(Bukkit.getPlayer(leaderId))),
                        safeTeleportDestination(destination),
                        leaderId.equals(partyLeader(leaderId)),mayInteract(leaderId,recipient.getUniqueId())),
                ()->{synchronized(CommunityService.this){
                    List<PendingPartyTravel> current=pendingPartyTravel.get(recipient.getUniqueId());
                    if(current!=null){current.removeIf(value->value.leader().equals(leaderId));
                        if(current.isEmpty())pendingPartyTravel.remove(recipient.getUniqueId());}
                }
                Player onlineLeader=Bukkit.getPlayer(leaderId);
                if(onlineLeader!=null)onlineLeader.sendMessage(Component.text(recipient.getName()+" joined the party.",NamedTextColor.GREEN));});
        if(!started)return false;
        return true;
    }

    public synchronized boolean declinePartyTravel(Player recipient,UUID leaderId) {
        if(recipient==null||leaderId==null)return false;
        List<PendingPartyTravel> requests=pendingPartyTravel.get(recipient.getUniqueId());
        if(requests==null)return false;
        boolean removed=requests.removeIf(request->request.leader().equals(leaderId));
        if(requests.isEmpty())pendingPartyTravel.remove(recipient.getUniqueId());
        Player leader=Bukkit.getPlayer(leaderId);
        if(removed&&leader!=null)leader.sendMessage(Component.text(recipient.getName()+" declined the party travel invitation.",NamedTextColor.GRAY));
        return removed;
    }

    private boolean isCombatTagged(Player player) {
        try {
            var profile=plugin.getPlayerProfileModule().profiles().get(player.getUniqueId()).orElse(null);
            return profile==null||profile.longStatistic(CombatTagService.PROFILE_EXPIRY_KEY)>System.currentTimeMillis();
        } catch(RuntimeException unavailable) {
            return true;
        }
    }

    private boolean safeTeleportDestination(Location location) {
        if(location==null||location.getWorld()==null)return false;
        World world=location.getWorld();
        if(!world.isChunkLoaded(location.getBlockX()>>4,location.getBlockZ()>>4)||!world.getWorldBorder().isInside(location))return false;
        Block feet=location.getBlock(),head=location.clone().add(0,1,0).getBlock(),floor=location.clone().subtract(0,1,0).getBlock();
        return feet.isPassable()&&head.isPassable()&&!feet.isLiquid()&&!head.isLiquid()
                &&!floor.isPassable()&&!floor.isLiquid()
                &&!SpawnVillageSafetyRules.isHazardous(feet.getType())
                &&!SpawnVillageSafetyRules.isHazardous(head.getType())
                &&!SpawnVillageSafetyRules.isHazardous(floor.getType());
    }

    public synchronized boolean sendMail(Player actor,UUID recipient,String subject,String body){
        if(!featureEnabled("community.core")||actor==null||recipient==null
                ||!interactionAllowed(actor.getUniqueId(),recipient)||subject==null||body==null)return false;
        String cleanSubject=plainText(subject).replaceAll("[\\p{Cntrl}]"," ").trim();
        String cleanBody=plainText(body).replaceAll("[\\p{Cntrl}]"," ").trim();
        if(cleanSubject.isBlank()||cleanSubject.length()>60||cleanBody.isBlank()||cleanBody.length()>300)return false;
        YamlConfiguration y=copy();String path="mail."+recipient;List<Map<?,?>> old=y.getMapList(path);
        if(old.size()>=Math.max(1,Math.min(100,plugin.getConfig().getInt("core.community.maximum-mailbox-size",50))))return false;
        List<Map<String,Object>> messages=new ArrayList<>();
        for(Map<?,?> row:old){Map<String,Object> copy=new java.util.LinkedHashMap<>();row.forEach((k,v)->copy.put(String.valueOf(k),v));messages.add(copy);}
        Map<String,Object> message=new java.util.LinkedHashMap<>();message.put("id",UUID.randomUUID().toString());message.put("from",actor.getUniqueId().toString());
        message.put("subject",cleanSubject);message.put("body",cleanBody);message.put("sent-at",System.currentTimeMillis());message.put("read",false);
        messages.add(message);y.set(path,messages);
        boolean saved = save(y,actor,"community.mail.send",recipient.toString());
        if (saved) {
            try { plugin.getQuestModule().service().recordActivity(actor, "deliver_item"); }
            catch (RuntimeException ignored) { }
        }
        return saved;
    }
    public synchronized List<Mail> inbox(UUID recipient){
        List<Mail> result=new ArrayList<>();
        List<Map<?,?>> rows=load().getMapList("mail."+recipient);
        for(int index=0;index<rows.size();index++){
            Map<?,?> row=rows.get(index);
            Object from=row.get("from"),subject=row.get("subject"),body=row.get("body"),time=row.get("sent-at"),read=row.get("read");
            if(from instanceof String f&&subject instanceof String s&&body instanceof String b){
                Object rawId=row.get("id");
                String id=rawId instanceof String value&&!value.isBlank()?value:legacyMailId(recipient,index,row);
                result.add(new Mail(id,f,s,b,time instanceof Number n?n.longValue():0L,Boolean.TRUE.equals(read)));
            }
        }
        return List.copyOf(result);
    }
    public synchronized boolean markMailRead(Player actor,String messageId){
        if(actor==null||messageId==null||messageId.isBlank())return false;
        YamlConfiguration y=copy();String path="mail."+actor.getUniqueId();List<Map<?,?>> rows=y.getMapList(path);
        List<Map<String,Object>> updated=new ArrayList<>();
        boolean found=false;
        for(int index=0;index<rows.size();index++){
            Map<?,?> row=rows.get(index);Map<String,Object> value=new java.util.LinkedHashMap<>();
            row.forEach((k,v)->value.put(String.valueOf(k),v));
            Object rawId=value.get("id");
            String id=rawId instanceof String stored&&!stored.isBlank()?stored:legacyMailId(actor.getUniqueId(),index,row);
            if(id.equals(messageId)){value.put("id",id);value.put("read",true);found=true;}
            updated.add(value);
        }
        if(!found)return false;
        y.set(path,updated);return save(y,actor,"community.mail.read",messageId);
    }
    private String legacyMailId(UUID recipient,int index,Map<?,?> row){
        Object sender=row.get("from"),sentAt=row.get("sent-at"),subject=row.get("subject"),body=row.get("body");
        if(!(sender instanceof String from)||!(subject instanceof String title)||!(body instanceof String content))return "";
        return MailboxMessageIdentity.legacyId(recipient,index,from,
                sentAt instanceof Number n?n.longValue():0L,title,content);
    }
    private void achievement(Player player,String id){try{plugin.getQuestModule().service().awardAchievement(player,id);}catch(RuntimeException ignored){}}
    private static void addUnique(YamlConfiguration y,String path,String value){List<String> list=new ArrayList<>(y.getStringList(path));if(!list.contains(value))list.add(value);y.set(path,list);}
    private static void removeValue(YamlConfiguration y,String path,String value){List<String> list=new ArrayList<>(y.getStringList(path));list.remove(value);y.set(path,list);}
    private synchronized YamlConfiguration load(){
        if(cache==null){
            try { cache=CommunityStore.load(file); }
            catch(IOException failure){
                plugin.getLogger().severe("Community data could not be recovered safely; writes are held: "+failure.getMessage());
                throw new IllegalStateException("Community data could not be recovered safely.",failure);
            }
        }
        return cache;
    }
    private synchronized YamlConfiguration copy(){YamlConfiguration result=new YamlConfiguration();try{result.loadFromString(load().saveToString());}catch(org.bukkit.configuration.InvalidConfigurationException impossible){throw new IllegalStateException("Cached community data became invalid.",impossible);}return result;}
    private boolean save(YamlConfiguration y,Player actor,String action,String target){
        try{
            CommunityStore.save(file,y);
            try{if(plugin.getAuditModule()!=null)plugin.getAuditModule().audit().record(actor.getName(),actor.getUniqueId(),action,target,"SUCCESS","");}
            catch(RuntimeException ignored){}
            cache=y;
            return true;
        }catch(IOException failure){
            plugin.getLogger().severe("Community data save failed: "+failure.getMessage());
            return false;
        }
    }
    private boolean featureEnabled(String featureId) {
        var registry = plugin.getModuleRegistry();
        return registry != null && registry.isFeatureEnabled(featureId);
    }

}