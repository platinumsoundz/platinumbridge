package com.platinum.core.quest;

import com.platinum.Platinum;
import com.platinum.core.profile.PlayerProfile;
import com.platinum.core.content.ContentId;
import com.platinum.core.profile.PlayerProfileModule;
import com.platinum.core.profile.PlayerProfileService;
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
import java.time.LocalDate;
import java.time.ZoneOffset;


/** Profile-backed starter quest board with event-driven objectives and automatic rewards. */
public final class QuestService implements Listener {
    public record Quest(String id,String title,String description,Material icon,long target,int rewardXp) { }
    public record Achievement(String id,String title,String description,Material icon) { }
    public record Challenge(String id,String title,String description,String objective,String period,long target,int rewardXp,Material icon) { }
    public record ChallengeState(Challenge challenge,long progress,boolean completed) { }
    public record AchievementState(Achievement achievement,boolean unlocked) { }
    public record TitleState(String id,String name,boolean unlocked,boolean selected) { }
    private static final java.util.Map<String,String> TITLES=java.util.Map.of(
            "first_quest","Village Helper","first_friend","Friendly Face","party_founder","Party Leader",
            "guild_founder","Guild Founder","property_owner","Homesteader","decorator","Interior Designer",
            "challenge_first","Challenge Seeker");
    public record QuestState(Quest quest,long progress,boolean accepted,boolean completed) {
        public long remaining(){return Math.max(0,quest.target()-progress);}
    }
    private static final List<Achievement> ACHIEVEMENTS=List.of(
            new Achievement("first_quest","First Steps","Complete your first village quest.",Material.WRITABLE_BOOK),
            new Achievement("first_friend","Friendly Face","Accept your first friend.",Material.PLAYER_HEAD),
            new Achievement("party_founder","Adventuring Party","Create your first party.",Material.SHIELD),
            new Achievement("guild_founder","Guild Founder","Create your first guild.",Material.BANNER),
            new Achievement("property_owner","Homeowner","Claim your first property.",Material.OAK_DOOR),
            new Achievement("decorator","Interior Designer","Place your first piece of furniture.",Material.OAK_STAIRS),
            new Achievement("challenge_first","Challenge Accepted","Complete your first rotating challenge.",Material.NETHER_STAR));
    private static final List<Challenge> CHALLENGES=List.of(
            new Challenge("daily_wood","Daily Supplies","Gather ten logs today.","gather_wood","daily",10,40,Material.OAK_LOG),
            new Challenge("weekly_hunter","Weekly Protector","Defeat twenty hostile monsters this week.","monster_hunter","weekly",20,120,Material.IRON_SWORD),
            new Challenge("monthly_angler","Monthly Catch","Catch thirty fish this month.","angler","monthly",30,250,Material.FISHING_ROD));
    private static final List<Quest> QUESTS=List.of(
            new Quest("gather_wood","First Supplies","Gather five logs to prepare the village.",Material.OAK_LOG,5,30),
            new Quest("monster_hunter","Village Protector","Defeat three hostile monsters.",Material.IRON_SWORD,3,50),
            new Quest("angler","Fresh Catch","Catch two fish for the village market.",Material.FISHING_ROD,2,35));
    private record AchievementGrant(String id, Achievement achievement, long previousFlag,
                                     long previousTotal, long previousPoints, ContentId cosmetic,
                                     boolean alreadyOwned) { }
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
        long previous=p.longStatistic("quests."+id+".accepted");p.setLongStatistic("quests."+id+".accepted",1);
        if(!persist(player,p)){p.setLongStatistic("quests."+id+".accepted",previous);return false;}
        player.sendMessage(ChatColor.GREEN+"Quest accepted: "+q.title());return true;
    }
    public boolean abandon(Player player,String id){
        Quest q=find(id);if(q==null)return false;
        PlayerProfile p=profile(player);
        if(p.longStatistic("quests."+id+".completed")==1)return false;
        long oldAccepted=p.longStatistic("quests."+id+".accepted"),oldProgress=p.longStatistic("quests."+id+".progress");
        p.setLongStatistic("quests."+id+".accepted",0);p.setLongStatistic("quests."+id+".progress",0);
        if(!persist(player,p)){p.setLongStatistic("quests."+id+".accepted",oldAccepted);p.setLongStatistic("quests."+id+".progress",oldProgress);return false;}
        player.sendMessage(ChatColor.YELLOW+"Quest abandoned: "+q.title());return true;
    }
    private Quest find(String id){return QUESTS.stream().filter(q->q.id().equals(id)).findFirst().orElse(null);}
    public List<AchievementState> achievements(Player player){
        PlayerProfile p=profile(player);return ACHIEVEMENTS.stream().map(a->new AchievementState(a,p.longStatistic("achievements."+a.id())==1)).toList();
    }
    public List<TitleState> titleStates(Player player){
        PlayerProfile p=profile(player);
        return TITLES.entrySet().stream().map(entry -> new TitleState(entry.getKey(),entry.getValue(),
                p.longStatistic("achievements."+entry.getKey())==1,
                p.longStatistic("titles.selected."+entry.getKey())==1)).toList();
    }
    public boolean selectTitle(Player player,String id){
        if(!TITLES.containsKey(id))return false;
        PlayerProfile p=profile(player);
        if(p.longStatistic("achievements."+id)!=1)return false;
        boolean clearing=p.longStatistic("titles.selected."+id)==1;
        java.util.Map<String,Long> previous=new java.util.LinkedHashMap<>();
        for(String titleId:TITLES.keySet()){
            String key="titles.selected."+titleId;previous.put(key,p.longStatistic(key));p.setLongStatistic(key,!clearing&&titleId.equals(id)?1:0);
        }
        if(!persist(player,p)){previous.forEach(p::setLongStatistic);return false;}
        applySelectedTitle(player,p);
        player.sendMessage(clearing?ChatColor.GRAY+"Title cleared.":ChatColor.GOLD+"Selected title: "+TITLES.get(id));return true;
    }
    private void applySelectedTitle(Player player,PlayerProfile profile){
        String selected=TITLES.entrySet().stream().filter(entry -> profile.longStatistic("titles.selected."+entry.getKey())==1)
                .map(java.util.Map.Entry::getValue).findFirst().orElse(null);
        player.setDisplayName(selected==null?player.getName():ChatColor.GOLD+"["+selected+"] "+ChatColor.RESET+player.getName());
    }
    public List<ContentId> unlockedCosmetics(Player player){
        PlayerProfile p=profile(player);
        return TITLES.keySet().stream().map(id -> ContentId.parse("platinum:cosmetic/"+id))
                .filter(p::ownsContent).toList();
    }
    public List<ChallengeState> challengeStates(Player player){
        PlayerProfile p=profile(player);List<ChallengeState> states=new java.util.ArrayList<>();
        for(Challenge challenge:CHALLENGES){
            long period=currentPeriod(challenge.period());String path="challenges."+challenge.id()+".";
            long stored=p.longStatistic(path+"period"),progress=p.longStatistic(path+"progress"),completed=p.longStatistic(path+"completed");
            if(stored!=period){
                p.setLongStatistic(path+"period",period);p.setLongStatistic(path+"progress",0);p.setLongStatistic(path+"completed",0);
                if(!persist(player,p)){p.setLongStatistic(path+"period",stored);p.setLongStatistic(path+"progress",progress);p.setLongStatistic(path+"completed",completed);}
                else{progress=0;completed=0;}
            }
            states.add(new ChallengeState(challenge,progress,completed==1));
        }
        return List.copyOf(states);
    }
    private long currentPeriod(String period){return ChallengePeriods.key(LocalDate.now(ZoneOffset.UTC),period);}
    private void advanceChallenges(Player player,String objective){
        PlayerProfile p;
        try{p=profile(player);}catch(RuntimeException failure){return;}
        for(Challenge challenge:CHALLENGES){
            if(!challenge.objective().equals(objective))continue;
            String path="challenges."+challenge.id()+".";long period=currentPeriod(challenge.period());
            long oldPeriod=p.longStatistic(path+"period"),oldProgress=p.longStatistic(path+"progress"),oldCompleted=p.longStatistic(path+"completed");
            long progress=oldPeriod==period?oldProgress:0L,completed=oldPeriod==period?oldCompleted:0L;
            p.setLongStatistic(path+"period",period);
            if(oldPeriod!=period){p.setLongStatistic(path+"progress",0);p.setLongStatistic(path+"completed",0);}
            if(completed==1)continue;
            long next=Math.min(challenge.target(),progress+1);
            p.setLongStatistic(path+"progress",next);
            if(next>=challenge.target())p.setLongStatistic(path+"completed",1);
            long oldExperience=p.experience();int oldLevel=p.level();
            if(next>=challenge.target()) {
                try { plugin.getProgressionService().addExperience(p,challenge.rewardXp()); }
                catch (RuntimeException failure) {
                    p.setLongStatistic(path+"period",oldPeriod);p.setLongStatistic(path+"progress",oldProgress);
                    p.setLongStatistic(path+"completed",oldCompleted);p.setExperience(oldExperience);p.setLevel(oldLevel);
                    plugin.getLogger().warning("Challenge XP reward could not be applied: "+failure.getMessage());
                    continue;
                }
            }
            AchievementGrant achievement=next>=challenge.target()?stageAchievement(p,"challenge_first"):null;
            if(!persist(player,p)){
                p.setLongStatistic(path+"period",oldPeriod);p.setLongStatistic(path+"progress",oldProgress);p.setLongStatistic(path+"completed",oldCompleted);
                p.setExperience(oldExperience);p.setLevel(oldLevel);rollbackAchievement(p,achievement);continue;
            }
            if(next>=challenge.target()){
                player.sendMessage(ChatColor.GOLD+"Challenge complete: "+challenge.title()+"! +"+challenge.rewardXp()+" Platinum XP");
                notifyAchievement(player,achievement);
                try{plugin.getCommunityModule().service().awardGuildXp(player,5L);}catch(RuntimeException ignored){}
            }
        }
        try{plugin.getCommunityModule().service().advanceGuildChallenge(player,objective);}catch(RuntimeException ignored){}
    }

    public long achievementPoints(Player player){
        try{return profile(player).longStatistic("achievements.points");}catch(RuntimeException failure){return 0L;}
    }
    private AchievementGrant stageAchievement(PlayerProfile profile,String id){
        Achievement achievement=ACHIEVEMENTS.stream().filter(a->a.id().equals(id)).findFirst().orElse(null);
        if(achievement==null)return null;
        String key="achievements."+id;long previousFlag=profile.longStatistic(key);
        if(previousFlag==1)return null;
        long total=profile.longStatistic("achievements.total"),points=profile.longStatistic("achievements.points");
        ContentId cosmetic=ContentId.parse("platinum:cosmetic/"+id);boolean alreadyOwned=profile.ownsContent(cosmetic);
        profile.setLongStatistic(key,1);profile.setLongStatistic("achievements.total",total+1);
        profile.setLongStatistic("achievements.points",points+10L);profile.ownContent(cosmetic);
        return new AchievementGrant(id,achievement,previousFlag,total,points,cosmetic,alreadyOwned);
    }
    private void rollbackAchievement(PlayerProfile profile,AchievementGrant grant){
        if(grant==null)return;
        profile.setLongStatistic("achievements."+grant.id(),grant.previousFlag());
        profile.setLongStatistic("achievements.total",grant.previousTotal());
        profile.setLongStatistic("achievements.points",grant.previousPoints());
        if(!grant.alreadyOwned())profile.releaseContent(grant.cosmetic());
    }
    private void notifyAchievement(Player player,AchievementGrant grant){
        if(grant==null)return;
        player.sendMessage(ChatColor.LIGHT_PURPLE+"Achievement unlocked: "+grant.achievement().title()+" (+10 points)");
        player.sendMessage(ChatColor.AQUA+"Cosmetic collection unlocked: "+grant.id().replace("_"," ")+" emblem.");
    }
    public void awardAchievement(Player player,String id){
        PlayerProfile p;
        try{p=profile(player);}catch(RuntimeException failure){return;}
        AchievementGrant grant=stageAchievement(p,id);
        if(grant==null)return;
        if(!persist(player,p)){rollbackAchievement(p,grant);return;}
        notifyAchievement(player,grant);
    }
    private boolean persist(Player player,PlayerProfile profile){
        try{profiles.profiles().save(profile);return true;}
        catch(java.io.IOException failure){plugin.getLogger().warning("Quest/achievement profile save failed: "+failure.getMessage());return false;}
    }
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
            }
            long oldExperience=p.experience();int oldLevel=p.level();
            if(next>=q.target()) {
                try { plugin.getProgressionService().addExperience(p,q.rewardXp()); }
                catch (RuntimeException failure) {
                    p.setLongStatistic("quests."+q.id()+".progress",current);
                    p.setLongStatistic("quests."+q.id()+".completed",0);
                    p.setLongStatistic("quests."+q.id()+".accepted",1);
                    p.setExperience(oldExperience);p.setLevel(oldLevel);
                    plugin.getLogger().warning("Quest XP reward could not be applied: "+failure.getMessage());
                    return;
                }
            }
            AchievementGrant achievement=next>=q.target()?stageAchievement(p,"first_quest"):null;
            if(!persist(player,p)){
                p.setLongStatistic("quests."+q.id()+".progress",current);
                if(next>=q.target()){p.setLongStatistic("quests."+q.id()+".completed",0);p.setLongStatistic("quests."+q.id()+".accepted",1);}
                p.setExperience(oldExperience);p.setLevel(oldLevel);rollbackAchievement(p,achievement);
                return;
            }
            if(next>=q.target()){
                player.sendMessage(ChatColor.GOLD+"Quest complete: "+q.title()+"! "+ChatColor.GREEN+"+"+q.rewardXp()+" Platinum XP");
                notifyAchievement(player,achievement);
                try{plugin.getCommunityModule().service().awardGuildXp(player,10L);}catch(RuntimeException ignored){}
            }else player.sendMessage(ChatColor.GRAY+q.title()+": "+next+"/"+q.target());
        }
        advanceChallenges(player,objective);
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
            applySelectedTitle(event.getPlayer(),p);
            if(p.longStatistic("journey.onboarded")==0){
                p.setLongStatistic("journey.onboarded",1);
                if(!persist(event.getPlayer(),p)){p.setLongStatistic("journey.onboarded",0);return;}
                event.getPlayer().sendMessage(ChatColor.GOLD+"Welcome to Platinum Survival!");
                event.getPlayer().sendMessage(ChatColor.GRAY+"Open your Nether Star menu and start with the Player Handbook or Quest Board.");
                try { plugin.getSpawnVillageModule().service().teleportToSpawn(event.getPlayer()); }
                catch (RuntimeException ignored) { }
            }
        }catch(RuntimeException failure){plugin.getLogger().warning("Player journey welcome could not load profile.");}
    }
}
