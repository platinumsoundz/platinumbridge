package com.platinum.core.quest;

import com.platinum.Platinum;
import com.platinum.core.profile.PlayerProfile;
import com.platinum.core.profile.PlayerProfileModule;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.event.player.PlayerJoinEvent;

import java.util.List;

/** Profile-backed starter quest board with event-driven objectives and automatic rewards. */
public final class QuestService implements Listener {
    public record Quest(String id,String title,String description,Material icon,long target,int rewardXp) { }
    public record QuestState(Quest quest,long progress,boolean accepted,boolean completed) {
        public long remaining(){return Math.max(0,quest.target()-progress);}
    }
    private static final List<Quest> QUESTS=List.of(
            new Quest("gather_wood","First Supplies","Gather five logs to prepare the village.",Material.OAK_LOG,5,30),
            new Quest("monster_hunter","Village Protector","Defeat three hostile monsters.",Material.IRON_SWORD,3,50),
            new Quest("angler","Fresh Catch","Catch two fish for the village market.",Material.FISHING_ROD,2,35));
    private final Platinum plugin;
    private final PlayerProfileModule profiles;
    public QuestService(Platinum plugin,PlayerProfileModule profiles){this.plugin=plugin;this.profiles=profiles;}

    public List<QuestState> states(Player player){
        PlayerProfile profile=profile(player);
        return QUESTS.stream().map(q->new QuestState(q,profile.longStatistic("quests."+q.id()+".progress"),
                profile.longStatistic("quests."+q.id()+".accepted")==1,
                profile.longStatistic("quests."+q.id()+".completed")==1)).toList();
    }
    public boolean accept(Player player,String id){
        Quest q=find(id);if(q==null)return false;
        PlayerProfile p=profile(player);
        if(p.longStatistic("quests."+id+".completed")==1)return false;
        p.setLongStatistic("quests."+id+".accepted",1);
        player.sendMessage(ChatColor.GREEN+"Quest accepted: "+q.title());
        return true;
    }
    public boolean abandon(Player player,String id){
        Quest q=find(id);if(q==null)return false;
        PlayerProfile p=profile(player);
        if(p.longStatistic("quests."+id+".completed")==1)return false;
        p.setLongStatistic("quests."+id+".accepted",0);
        p.setLongStatistic("quests."+id+".progress",0);
        player.sendMessage(ChatColor.YELLOW+"Quest abandoned: "+q.title());
        return true;
    }
    private Quest find(String id){return QUESTS.stream().filter(q->q.id().equals(id)).findFirst().orElse(null);}
    private PlayerProfile profile(Player player){
        try { return profiles.profiles().getOrLoad(player.getUniqueId()); }
        catch (java.io.IOException failure) {
            throw new PlayerProfileService.ProfileStorageException("Could not load quest profile.", failure);
        }
    }
    private void advance(Player player,String objective){
        if(player==null||!player.isOnline())return;
        PlayerProfile p;
        try{p=profile(player);}catch(RuntimeException failure){plugin.getLogger().warning("Quest progress could not load player profile.");return;}
        for(Quest q:QUESTS){
            if(!q.id().equals(objective)||p.longStatistic("quests."+q.id()+".accepted")!=1
                    ||p.longStatistic("quests."+q.id()+".completed")==1)continue;
            long current=p.longStatistic("quests."+q.id()+".progress");
            long next=Math.min(q.target(),current+1);
            p.setLongStatistic("quests."+q.id()+".progress",next);
            if(next>=q.target()){
                p.setLongStatistic("quests."+q.id()+".completed",1);
                p.setLongStatistic("quests."+q.id()+".accepted",0);
                player.giveExp(q.rewardXp());
                player.sendMessage(ChatColor.GOLD+"Quest complete: "+q.title()+"! "+ChatColor.GREEN+"+"+q.rewardXp()+" XP");
            }else player.sendMessage(ChatColor.GRAY+q.title()+": "+next+"/"+q.target());
        }
    }
    @EventHandler(ignoreCancelled=true)
    public void onBreak(BlockBreakEvent event){
        Material type=event.getBlock().getType();
        if(type.name().endsWith("_LOG")||type.name().endsWith("_WOOD")||type.name().endsWith("_STEM"))
            advance(event.getPlayer(),"gather_wood");
    }
    @EventHandler(ignoreCancelled=true)
    public void onMonsterKill(EntityDeathEvent event){
        if(event.getEntity().getKiller()!=null&&event.getEntity() instanceof Monster)
            advance(event.getEntity().getKiller(),"monster_hunter");
    }
    @EventHandler(ignoreCancelled=true)
    public void onFish(PlayerFishEvent event){
        if(event.getState()==PlayerFishEvent.State.CAUGHT_FISH)advance(event.getPlayer(),"angler");
    }
    @EventHandler
    public void onJoin(PlayerJoinEvent event){
        try{
            PlayerProfile p=profile(event.getPlayer());
            if(p.longStatistic("journey.onboarded")==0){
                p.setLongStatistic("journey.onboarded",1);
                event.getPlayer().sendMessage(ChatColor.GOLD+"Welcome to Platinum Survival!");
                event.getPlayer().sendMessage(ChatColor.GRAY+"Open your Nether Star menu to find the Quest Board, community and property tools.");
            }
        }catch(RuntimeException|java.io.IOException failure){plugin.getLogger().warning("Player journey welcome could not load profile.");}
    }
}
