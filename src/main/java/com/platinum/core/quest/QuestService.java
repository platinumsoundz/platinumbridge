package com.platinum.core.quest;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import io.papermc.paper.event.player.AsyncChatEvent;

import com.platinum.Platinum;
import com.platinum.core.module.ModuleContext;
import com.platinum.core.audit.PostCommitAudit;
import com.platinum.core.profile.PlayerProfile;
import com.platinum.core.content.ContentId;
import com.platinum.core.profile.PlayerProfileModule;
import com.platinum.core.profile.PlayerProfileService;
import org.bukkit.Bukkit;
import com.platinum.api.event.PlatinumQuestCompletedEvent;
import com.platinum.api.event.PlatinumChallengeCompletedEvent;
import com.platinum.api.event.PlatinumBossDefeatedEvent;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.block.BlockFormEvent;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerBedLeaveEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerAdvancementDoneEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.persistence.PersistentDataType;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.LinkedHashSet;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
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
    public record QuestState(Quest quest,long progress,boolean accepted,boolean completed,boolean available) {
        public long remaining(){return Math.max(0,quest.target()-progress);}
    }
    private static final List<Achievement> ACHIEVEMENTS=List.of(
            new Achievement("first_quest","First Steps","Complete your first village quest.",Material.WRITABLE_BOOK),
            new Achievement("first_friend","Friendly Face","Accept your first friend.",Material.PLAYER_HEAD),
            new Achievement("party_founder","Adventuring Party","Create your first party.",Material.SHIELD),
            new Achievement("guild_founder","Guild Founder","Create your first guild.",Material.WHITE_BANNER),
            new Achievement("property_owner","Homeowner","Claim your first property.",Material.OAK_DOOR),
            new Achievement("decorator","Interior Designer","Place your first piece of furniture.",Material.OAK_STAIRS),
            new Achievement("challenge_first","Challenge Accepted","Complete your first rotating challenge.",Material.NETHER_STAR));
    private static final List<Challenge> CHALLENGES=List.of(
            new Challenge("daily_wood","Daily Supplies","Gather ten logs today.","gather_wood","daily",10,40,Material.OAK_LOG),
            new Challenge("weekly_hunter","Weekly Bounty","Defeat twenty hostile monsters this week.","monster_hunter","weekly",20,120,Material.IRON_SWORD),
            new Challenge("monthly_angler","Monthly Catch","Catch thirty fish this month.","angler","monthly",30,250,Material.FISHING_ROD),
            new Challenge("weekly_angler","Weekly Fishing Trial","Catch ten fish this week.","angler","weekly",10,90,Material.FISHING_ROD),
            new Challenge("weekly_marksman","Weekly Marksman","Land fifteen arrow hits on hostile monsters this week.","archery_hit","weekly",15,120,Material.BOW),
            new Challenge("weekly_bullseye","Weekly Bullseye","Hit target blocks with twenty player-fired arrows this week.","target_hit","weekly",20,110,Material.TARGET),
            new Challenge("weekly_parkour","Weekly Trailblazer","Complete three configured parkour courses this week.","complete_parkour","weekly",3,150,Material.FEATHER),
            new Challenge("weekly_puzzler","Weekly Puzzle Solver","Solve two configured marker-sequence puzzles this week.","complete_puzzle","weekly",2,140,Material.LEVER),
            new Challenge("weekly_night_watch","Weekly Night Watch","Sleep through three nights this week.","survive_night","weekly",3,100,Material.RED_BED),
            new Challenge("weekly_racer","Weekly Racer","Complete three marked minecart races this week.","complete_race","weekly",3,150,Material.MINECART),
            new Challenge("weekly_dungeoneer","Dungeon Delver","Complete two cooperative dungeon expeditions this week.","complete_dungeon","weekly",2,180,Material.CHEST),
            new Challenge("daily_miner","Daily Miner","Mine ten ore blocks today.","mine_ore","daily",10,60,Material.IRON_PICKAXE),
            new Challenge("weekly_explorer","Weekly Explorer","Discover ten new biomes this week.","explore_biome","weekly",10,150,Material.COMPASS),
            new Challenge("daily_crafter","Daily Artisan","Complete ten crafting actions today.","craft_item","daily",10,80,Material.CRAFTING_TABLE),
            new Challenge("weekly_event","Community Helper","Contribute to three world events this week.","event_participant","weekly",3,100,Material.CLOCK),
            new Challenge("weekly_boss_hunter","Boss Hunter","Help defeat two bosses this week.","boss_hunter","weekly",2,220,Material.DRAGON_HEAD),
            new Challenge("weekly_archaeology","Careful Excavator","Investigate five suspicious sand or gravel sites this week.","archaeology","weekly",5,120,Material.BRUSH),
            new Challenge("weekly_treasure","Treasure Seeker","Discover two buried treasure chests this week.","discover_structure","weekly",2,140,Material.CHEST),
            new Challenge("weekly_landmarks","Landmark Explorer","Discover two new vanilla landmarks this week.","discover_landmark","weekly",2,160,Material.COMPASS),
            new Challenge("weekly_courier","Community Courier","Send five messages through the Platinum Mailbox this week.","deliver_item","weekly",5,75,Material.PAPER));
    private static final List<Quest> QUESTS=List.of(
            new Quest("gather_wood","First Supplies","Gather five logs to prepare the village.",Material.OAK_LOG,5,30),
            new Quest("monster_hunter","Village Protector","Defeat three hostile monsters.",Material.IRON_SWORD,3,50),
            new Quest("angler","Fresh Catch","Catch two fish for the village market.",Material.FISHING_ROD,2,35),
            new Quest("mine_ore","Into the Deep","Mine five ore blocks.",Material.IRON_ORE,5,55),
            new Quest("craft_item","Village Artisan","Complete five crafting actions at a crafting table.",Material.CRAFTING_TABLE,5,45),
            new Quest("explore_biome","Far and Wide","Discover three different biomes.",Material.FILLED_MAP,3,70),
            new Quest("complete_dungeon","Dungeon Delver","Complete a cooperative dungeon run.",Material.IRON_SWORD,1,150),
            new Quest("boss_hunter","Endgame Champion","Contribute to the defeat of a world boss.",Material.DRAGON_HEAD,1,180),
            new Quest("event_participant","Community Spirit","Contribute to a world event.",Material.CLOCK,1,60),
            new Quest("interact_npc","Meet the Locals","Speak with a village resident.",Material.EMERALD,1,25),
            new Quest("survive_night","A Safe Night","Rest through a night in a bed.",Material.RED_BED,1,35),
            new Quest("archaeology","Careful Excavation","Investigate three suspicious sand or gravel sites.",Material.BRUSH,3,80),
            new Quest("treasure_hunter","Buried Secrets","Discover a buried treasure chest.",Material.CHEST,1,100),
            new Quest("deliver_item","Message Runner","Send a message through the Platinum Mailbox.",Material.PAPER,1,45));
    private record AchievementGrant(String id, Achievement achievement, long previousFlag,
                                     long previousTotal, long previousPoints, ContentId cosmetic,
                                     boolean alreadyOwned) { }
    private static final DialogueGraph GUIDE_DIALOGUE = new DialogueGraph("welcome", List.of(
            new DialogueGraph.Node("welcome", "Village Guide: Welcome, traveller. What would you like to know?", List.of(
                    new DialogueGraph.Choice("quests", "How do I find work?", "quests", null, "guide.quests"),
                    new DialogueGraph.Choice("explore", "Where should I explore?", "exploration", null, "guide.exploration"),
                    new DialogueGraph.Choice("dungeons", "Tell me about expeditions.", "dungeons", null, "guide.dungeons"),
                    new DialogueGraph.Choice("leave", "Goodbye.", null, null, null))),
            new DialogueGraph.Node("quests", "Open the Nether Star and choose Activity Board. Accept a quest, then complete its objective to earn Platinum XP.", List.of(
                    new DialogueGraph.Choice("back", "Ask something else", "welcome", null, null),
                    new DialogueGraph.Choice("leave", "Goodbye", null, null, null))),
            new DialogueGraph.Node("exploration", "Visit new biomes, mine ores, craft supplies and speak with villagers. Your discoveries and accepted objectives are saved to your profile.", List.of(
                    new DialogueGraph.Choice("back", "Ask something else", "welcome", null, null),
                    new DialogueGraph.Choice("leave", "Goodbye", null, null, null))),
            new DialogueGraph.Node("dungeons", "The Activity Board offers the Forgotten Crypt and Arena Trial. Bring your nearby online party; clear all three waves before the session expires.", List.of(
                    new DialogueGraph.Choice("back", "Ask something else", "welcome", null, null),
                    new DialogueGraph.Choice("leave", "Goodbye", null, null, null)))));
    private static final int MAXIMUM_DIALOGUE_SESSIONS = 500;
    private static final long DIALOGUE_TIMEOUT_MILLIS = 30_000L;
    private static final class DialogueSession {
        private String nodeId = "welcome";
        private final long expiresAt = System.currentTimeMillis() + DIALOGUE_TIMEOUT_MILLIS;
        private final Set<String> flags = new LinkedHashSet<>();
    }
    private final Map<UUID, DialogueSession> dialogueSessions = new ConcurrentHashMap<>();
    private static final String LEGACY_GOLD = "§6";
    private static final String LEGACY_GREEN = "§a";
    private static final String LEGACY_GRAY = "§7";
    private static final String LEGACY_YELLOW = "§e";
    private static final String LEGACY_RESET = "§r";
    private static final String LEGACY_LIGHT_PURPLE = "§d";
    private static final String LEGACY_AQUA = "§b";
    private static final String LEGACY_WHITE = "§f";
    private static final String LEGACY_RED = "§c";

    private final Platinum plugin;
    private final ModuleContext moduleContext;
    private final PlayerProfileModule profiles;
    private final PlayerChallengeGovernance playerChallenges;
    private NamespacedKey spawnerMobKey;
    public QuestService(ModuleContext moduleContext, PlayerProfileModule profiles,
                        PlayerChallengeGovernance playerChallenges) {
        this.moduleContext = java.util.Objects.requireNonNull(moduleContext, "moduleContext");
        this.plugin = (Platinum) moduleContext.plugin();
        this.profiles = java.util.Objects.requireNonNull(profiles, "profiles");
        this.playerChallenges = playerChallenges;
        this.spawnerMobKey = new NamespacedKey(plugin, "quest_spawner_mob");
    }
    private List<Challenge> challengeDefinitions() {
        List<Challenge> values = new java.util.ArrayList<>(CHALLENGES);
        if (playerChallenges != null) values.addAll(playerChallenges.approvedChallenges());
        values.removeIf(challenge -> !activityAvailable(challenge.objective()));
        return List.copyOf(values);
    }
    private boolean activityAvailable(String objective) {
        var config = plugin.getConfig();
        return QuestChallengeAvailabilityRules.isAvailable(objective,
                config.getBoolean("core.dungeons.enabled", false),
                config.getBoolean("core.dungeons.parkour.enabled", false),
                !config.getMapList("core.dungeons.parkour.courses").isEmpty(),
                config.getBoolean("core.dungeons.puzzles.enabled", false),
                !config.getMapList("core.dungeons.puzzles.courses").isEmpty(),
                config.getBoolean("core.vehicles.racing.enabled", false));
    }

    public List<QuestState> states(Player player){
        PlayerProfile profile=profile(player);
        return QUESTS.stream().map(q->new QuestState(q,profile.longStatistic("quests."+q.id()+".progress"),
                profile.longStatistic("quests."+q.id()+".accepted")==1,
                profile.longStatistic("quests."+q.id()+".completed")==1,
                prerequisitesMet(profile,q.id()))).toList();
    }
    public boolean accept(Player player,String id){
        Quest q=find(id);if(q==null)return false;
        PlayerProfile p=profile(player);
        if(p.longStatistic("quests."+id+".completed")==1 || !prerequisitesMet(p,id))return false;
        String acceptedKey="quests."+id+".accepted",progressKey="quests."+id+".progress";
        long previousAccepted=p.longStatistic(acceptedKey),previousProgress=p.longStatistic(progressKey);
        long carried=Math.min(q.target(),Math.max(previousProgress,historicalProgress(p,id)));
        p.setLongStatistic(acceptedKey,1L);
        p.setLongStatistic(progressKey,carried);
        if(carried>=q.target()){
            p.setLongStatistic(acceptedKey,0L);
            var reward=commitReward(player,p,"quests."+id+".completed",q.rewardXp(),"first_quest");
            if(!reward.committed()){
                p.setLongStatistic(acceptedKey,previousAccepted);
                p.setLongStatistic(progressKey,previousProgress);
                return false;
            }
            Bukkit.getPluginManager().callEvent(
                    new PlatinumQuestCompletedEvent(player, q.id(), q.title(), q.rewardXp()));
            player.sendMessage(LEGACY_GOLD+"Quest complete: "+q.title()+"! "+LEGACY_GREEN+"+"+q.rewardXp()+" Platinum XP");
            notifyAchievement(player,reward.stagedValue());
            try{plugin.getCommunityModule().service().awardGuildXp(player,10L);}catch(RuntimeException ignored){}
            return true;
        }
        if(!persist(player,p)){
            p.setLongStatistic(acceptedKey,previousAccepted);
            p.setLongStatistic(progressKey,previousProgress);
            return false;
        }
        player.sendMessage(LEGACY_GREEN+"Quest accepted: "+q.title());
        if(carried>previousProgress)player.sendMessage(LEGACY_GRAY+"Previously recorded discoveries carried forward: "+carried+"/"+q.target());
        return true;
    }
    private long historicalProgress(PlayerProfile profile,String questId) {
        String key = switch (questId) {
            case "explore_biome" -> "quests.exploration.discovered";
            case "archaeology" -> "quests.archaeology.discovered";
            case "treasure_hunter" -> "quests.treasure.discovered";
            case "event_participant" -> "quests.events.discovered";
            default -> "quests." + questId + ".progress";
        };
        return Math.max(0L, profile.longStatistic(key));
    }
    public boolean abandon(Player player,String id){
        Quest q=find(id);if(q==null)return false;
        PlayerProfile p=profile(player);
        if(p.longStatistic("quests."+id+".completed")==1)return false;
        long oldAccepted=p.longStatistic("quests."+id+".accepted"),oldProgress=p.longStatistic("quests."+id+".progress");
        p.setLongStatistic("quests."+id+".accepted",0);p.setLongStatistic("quests."+id+".progress",0);
        if(!persist(player,p)){p.setLongStatistic("quests."+id+".accepted",oldAccepted);p.setLongStatistic("quests."+id+".progress",oldProgress);return false;}
        player.sendMessage(LEGACY_YELLOW+"Quest abandoned: "+q.title());return true;
    }
    private Quest find(String id){return QUESTS.stream().filter(q->q.id().equals(id)).findFirst().orElse(null);}
    private boolean prerequisitesMet(PlayerProfile profile,String questId) {
        return QuestPrerequisiteRules.isAvailable(questId,
                id -> profile.longStatistic("quests." + id + ".completed") == 1L);
    }
    public List<String> prerequisites(String questId) {
        return QuestPrerequisiteRules.prerequisites(questId);
    }
    public List<AchievementState> achievements(Player player){
        PlayerProfile p=profile(player);return ACHIEVEMENTS.stream().map(a->new AchievementState(a,p.longStatistic("achievements."+a.id())==1)).toList();
    }
    public List<TitleState> titleStates(Player player){
        PlayerProfile p=profile(player);
        return TITLES.entrySet().stream().map(entry -> new TitleState(entry.getKey(),entry.getValue(),
                p.longStatistic("achievements."+entry.getKey())==1,
                p.longStatistic("titles.selected."+entry.getKey())==1)).toList();
    }
    public boolean selectTitle(Player player,String id){        if(!TITLES.containsKey(id))return false;
        PlayerProfile p=profile(player);
        if(p.longStatistic("achievements."+id)!=1)return false;
        boolean clearing=p.longStatistic("titles.selected."+id)==1;
        java.util.Map<String,Long> previous=new java.util.LinkedHashMap<>();
        for(String titleId:TITLES.keySet()){
            String key="titles.selected."+titleId;previous.put(key,p.longStatistic(key));p.setLongStatistic(key,!clearing&&titleId.equals(id)?1:0);
        }
        if(!persist(player,p)){previous.forEach(p::setLongStatistic);return false;}
        applySelectedTitle(player,p);
        player.sendMessage(clearing?LEGACY_GRAY+"Title cleared.":LEGACY_GOLD+"Selected title: "+TITLES.get(id));return true;
    }
    private void applySelectedTitle(Player player,PlayerProfile profile){
        String selected=TITLES.entrySet().stream().filter(entry -> profile.longStatistic("titles.selected."+entry.getKey())==1)
                .map(java.util.Map.Entry::getValue).findFirst().orElse(null);
        player.displayName(selected == null ? Component.text(player.getName())
                : Component.text("[" + selected + "] ", NamedTextColor.GOLD)
                .append(Component.text(player.getName(), NamedTextColor.WHITE)));
    }
    public List<ContentId> unlockedCosmetics(Player player){
        PlayerProfile p=profile(player);
        return TITLES.keySet().stream().map(id -> ContentId.parse("platinum:cosmetic/"+id))
                .filter(p::ownsContent).toList();
    }
    public List<ChallengeState> challengeStates(Player player){
        PlayerProfile p=profile(player);List<ChallengeState> states=new java.util.ArrayList<>();
        for(Challenge challenge:challengeDefinitions()){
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
        advanceChallenges(player, objective, null);
    }
    /**
     * Advances all matching challenges except one already included in an
     * atomic unique-activity transaction.
     */
    private void advanceChallenges(Player player,String objective,String excludedChallengeId){
        PlayerProfile p;
        try{p=profile(player);}catch(RuntimeException failure){return;}
        for(Challenge challenge:challengeDefinitions()){
            if(!QuestChallengeProgressRules.shouldAdvance(
                    challenge.id(), challenge.objective(), objective, excludedChallengeId))continue;
            String path="challenges."+challenge.id()+".";long period=currentPeriod(challenge.period());
            long oldPeriod=p.longStatistic(path+"period"),oldProgress=p.longStatistic(path+"progress"),oldCompleted=p.longStatistic(path+"completed");
            long progress=oldPeriod==period?oldProgress:0L,completed=oldPeriod==period?oldCompleted:0L;
            p.setLongStatistic(path+"period",period);
            if(oldPeriod!=period){p.setLongStatistic(path+"progress",0);p.setLongStatistic(path+"completed",0);}
            if(completed==1)continue;
            long next=QuestObjectiveRules.nextProgress(progress,challenge.target(),1L);
            p.setLongStatistic(path+"progress",next);
            ProfileRewardTransaction.Result<AchievementGrant> reward = null;
            if(next>=challenge.target()) {
                reward = commitReward(player,p,path+"completed",challenge.rewardXp(),"challenge_first");
                if(!reward.committed()) {
                    p.setLongStatistic(path+"period",oldPeriod);p.setLongStatistic(path+"progress",oldProgress);
                    p.setLongStatistic(path+"completed",oldCompleted);
                    continue;
                }
            } else if(!persist(player,p)) {
                p.setLongStatistic(path+"period",oldPeriod);p.setLongStatistic(path+"progress",oldProgress);
                p.setLongStatistic(path+"completed",oldCompleted);
                continue;
            }
            AchievementGrant achievement=reward==null?null:reward.stagedValue();
            if(next>=challenge.target()){
                Bukkit.getPluginManager().callEvent(new PlatinumChallengeCompletedEvent(
                        player, challenge.id(), challenge.title(), challenge.period(), challenge.rewardXp()));
                player.sendMessage(LEGACY_GOLD+"Challenge complete: "+challenge.title()+"! +"+challenge.rewardXp()+" Platinum XP");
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
        long nextTotal=Math.addExact(total,1L),nextPoints=Math.addExact(points,10L);
        ContentId cosmetic=ContentId.parse("platinum:cosmetic/"+id);boolean alreadyOwned=profile.ownsContent(cosmetic);
        profile.setLongStatistic(key,1);profile.setLongStatistic("achievements.total",nextTotal);
        profile.setLongStatistic("achievements.points",nextPoints);profile.ownContent(cosmetic);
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
        player.sendMessage(LEGACY_LIGHT_PURPLE+"Achievement unlocked: "+grant.achievement().title()+" (+10 points)");
        player.sendMessage(LEGACY_AQUA+"Cosmetic collection unlocked: "+grant.id().replace("_"," ")+" emblem.");
    }
    public void awardAchievement(Player player,String id){
        PlayerProfile p;
        try{p=profile(player);}catch(RuntimeException failure){return;}
        AchievementGrant grant=stageAchievement(p,id);
        if(grant==null)return;
        if(!persist(player,p)){rollbackAchievement(p,grant);return;}
        notifyAchievement(player,grant);
    }
    private ProfileRewardTransaction.Result<AchievementGrant> commitReward(
            Player player, PlayerProfile profile, String claimKey, long rewardXp, String achievementId) {
        ProfileRewardTransaction.Result<AchievementGrant> result = ProfileRewardTransaction.commit(
                profile, claimKey, rewardXp, plugin.getProgressionService(),
                () -> stageAchievement(profile, achievementId),
                grant -> rollbackAchievement(profile, grant),
                () -> persist(player, profile));
        if (result.committed() && plugin.getAuditModule() != null) {
            PostCommitAudit.record(
                    () -> plugin.getAuditModule().audit().record(player.getName(), player.getUniqueId(),
                            "quest.reward.commit", claimKey, "SUCCESS",
                            "xp=" + rewardXp + ", achievement=" + achievementId),
                    message -> plugin.getLogger().warning("[Quest] " + message));
        }
        return result;
    }
    private boolean persist(Player player,PlayerProfile profile){
        try{profiles.profiles().save(profile.playerId());return true;}
        catch(java.io.IOException failure){plugin.getLogger().warning("Quest/achievement profile save failed: "+failure.getMessage());return false;}
    }
    private PlayerProfile profile(Player player){
        try { return profiles.profiles().getOrLoad(player.getUniqueId()); }
        catch (java.io.IOException failure) {
            throw new PlayerProfileService.ProfileStorageException("Could not load quest profile.", failure);
        }
    }
    /** Public adapter point for dungeon, event, delivery and future activity modules. */
    public void recordActivity(Player player, String objective) {
        if (!plugin.getConfig().getBoolean("core.quests.enabled", true)
                || !QuestObjectiveRules.isSupported(objective)) return;
        advance(player, QuestObjectiveRules.normalize(objective));
    }

    /** Records one boss contribution per defeated boss entity for online contributors. */
    public boolean recordBossParticipation(Player player, UUID bossEntityId) {
        if (player == null || !player.isOnline() || bossEntityId == null
                || !plugin.getConfig().getBoolean("core.quests.enabled", true)) return false;
        String id = bossEntityId.toString().replace("-", "");
        try {
            return recordUniqueActivity(player, "quests.bosses.ids." + id,
                    "quests.bosses.defeated", 256L, "weekly_boss_hunter", "boss_hunter");
        } catch (RuntimeException failure) {
            plugin.getLogger().warning("Boss participation objective could not be saved: " + failure.getMessage());
            return false;
        }
    }

    @EventHandler
    public void onBossDefeated(PlatinumBossDefeatedEvent event) {
        if (event == null || event.getContributions().isEmpty()) return;
        for (UUID contributor : event.getContributions().keySet()) {
            Player player = Bukkit.getPlayer(contributor);
            if (player != null && player.isOnline()) {
                recordBossParticipation(player, event.getEntityId());
            }
        }
    }

    /** Records one successful contribution per unique event, not per action/cooldown tick. */
    public boolean recordEventParticipation(Player player, String eventId) {
        if (player == null || !player.isOnline()
                || !plugin.getConfig().getBoolean("core.quests.enabled", true)
                || eventId == null) return false;
        String id = eventId.trim().toLowerCase(java.util.Locale.ROOT);
        if (!id.matches("[a-z0-9][a-z0-9._-]{0,63}")) return false;
        try {
            return recordUniqueActivity(player, "quests.events.ids." + id,
                    "quests.events.discovered", 256L, "weekly_event", "event_participant");
        } catch (RuntimeException failure) {
            plugin.getLogger().warning("Event participation objective could not be saved: " + failure.getMessage());
            return false;
        }
    }

    private void advance(Player player,String objective){
        if(!plugin.getConfig().getBoolean("core.quests.enabled", true)
                || player==null||!player.isOnline() || !QuestObjectiveRules.isSupported(objective))return;
        PlayerProfile profile;
        try{profile=profile(player);}catch(RuntimeException failure){plugin.getLogger().warning("Quest progress could not load player profile.");return;}
        if(!advanceQuestOnly(player,profile,objective))return;
        advanceChallenges(player,objective);
    }

    /** Advances accepted quest progress without also advancing the challenge layer. */
    private boolean advanceQuestOnly(Player player,PlayerProfile profile,String objective){
        String questId = QuestObjectiveRules.questIdForObjective(objective);
        for(Quest quest:QUESTS){
            if(!quest.id().equals(questId)
                    ||profile.longStatistic("quests."+quest.id()+".accepted")!=1
                    ||profile.longStatistic("quests."+quest.id()+".completed")==1)continue;
            long current=profile.longStatistic("quests."+quest.id()+".progress");
            long next=QuestObjectiveRules.nextProgress(current,quest.target(),1L);
            profile.setLongStatistic("quests."+quest.id()+".progress",next);
            if(next>=quest.target())profile.setLongStatistic("quests."+quest.id()+".accepted",0L);
            ProfileRewardTransaction.Result<AchievementGrant> reward=null;
            if(next>=quest.target()){
                reward=commitReward(player,profile,"quests."+quest.id()+".completed",
                        quest.rewardXp(),"first_quest");
                if(!reward.committed()){
                    profile.setLongStatistic("quests."+quest.id()+".progress",current);
                    profile.setLongStatistic("quests."+quest.id()+".completed",0L);
                    profile.setLongStatistic("quests."+quest.id()+".accepted",1L);
                    return false;
                }
            }else if(!persist(player,profile)){
                profile.setLongStatistic("quests."+quest.id()+".progress",current);
                return false;
            }
            if(next>=quest.target()){
                Bukkit.getPluginManager().callEvent(
                        new PlatinumQuestCompletedEvent(player,quest.id(),quest.title(),quest.rewardXp()));
                player.sendMessage(LEGACY_GOLD+"Quest complete: "+quest.title()+"! "+LEGACY_GREEN+"+"+quest.rewardXp()+" Platinum XP");
                notifyAchievement(player,reward==null?null:reward.stagedValue());
                try{plugin.getCommunityModule().service().awardGuildXp(player,10L);}catch(RuntimeException ignored){}
            }else player.sendMessage(LEGACY_GRAY+quest.title()+": "+next+"/"+quest.target());
        }
        return true;
    }
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onSpawnerSpawn(CreatureSpawnEvent event) {
        if (com.platinum.core.world.MobSpawnRewardPolicy.suppressGameplayRewards(event.getSpawnReason().name())) {
            event.getEntity().getPersistentDataContainer()
                    .set(spawnerMobKey, PersistentDataType.BYTE, (byte) 1);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onObjectiveBlockPlace(BlockPlaceEvent event) {
        if (isQuestResourceBlock(event.getBlockPlaced())) {
            plugin.getResourceBlockProvenanceService().mark(event.getBlockPlaced());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onObjectiveBlockForm(BlockFormEvent event) {
        if (isOre(event.getNewState().getType())) {
            plugin.getResourceBlockProvenanceService().mark(event.getBlock());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        Block block = event.getBlock();
        var provenance = plugin.getResourceBlockProvenanceService();
        boolean markedNonNatural = provenance.isMarked(block);
        if (markedNonNatural) provenance.consumeNextTick(block);
        if (!QuestRewardPolicy.shouldAdvanceBlockObjective(markedNonNatural)) return;
        Material type = block.getType();
        String name = type.name();
        if (name.endsWith("_LOG") || name.endsWith("_WOOD") || name.endsWith("_STEM")
                || name.endsWith("_HYPHAE")) {
            advance(event.getPlayer(), "gather_wood");
        }
        if (isOre(type)) advance(event.getPlayer(), "mine_ore");
    }

    private static boolean isOre(Material material) {
        return material.name().endsWith("_ORE") || material == Material.ANCIENT_DEBRIS;
    }

    private static boolean isQuestResourceBlock(Block block) {
        Material type = block.getType();
        String name = type.name();
        return isOre(type) || name.endsWith("_LOG") || name.endsWith("_WOOD")
                || name.endsWith("_STEM") || name.endsWith("_HYPHAE");
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onVillagerInteract(PlayerInteractEntityEvent event) {
        if (!(event.getRightClicked() instanceof Villager) || event.getHand() != org.bukkit.inventory.EquipmentSlot.HAND) return;
        Player player = event.getPlayer();
        advance(player, "interact_npc");
        startGuideDialogue(player);
    }
    private void startGuideDialogue(Player player) {
        if (dialogueSessions.size() >= MAXIMUM_DIALOGUE_SESSIONS) {
            dialogueSessions.entrySet().removeIf(entry -> System.currentTimeMillis() >= entry.getValue().expiresAt);
        }
        if (dialogueSessions.size() >= MAXIMUM_DIALOGUE_SESSIONS) {
            player.sendMessage(LEGACY_GRAY + "The village guide is busy. Try again shortly.");
            return;
        }        DialogueSession session = new DialogueSession();
        dialogueSessions.put(player.getUniqueId(), session);
        renderDialogue(player, session);
        moduleContext.runTaskLater(
                () -> dialogueSessions.remove(player.getUniqueId(), session), 600L);
    }
    private void renderDialogue(Player player, DialogueSession session) {
        DialogueGraph.Node node = GUIDE_DIALOGUE.start();
        // The active node is resolved only through the validated conversation graph.
        player.sendMessage(LEGACY_GOLD + "— Village Guide —");
        player.sendMessage(LEGACY_YELLOW + (session.nodeId.equals("welcome")
                ? node.text() : dialogueText(session.nodeId)));
        DialogueGraph.Node current = dialogueNode(session.nodeId);
        if (current == null || current.choices().isEmpty()) {
            dialogueSessions.remove(player.getUniqueId(), session);
            return;
        }
        for (int index = 0; index < current.choices().size(); index++) {
            player.sendMessage(LEGACY_AQUA + Integer.toString(index + 1) + ". "
                    + LEGACY_WHITE + current.choices().get(index).label());
        }
        player.sendMessage(LEGACY_GRAY + "Reply with a number, or type cancel. Other chat continues normally.");
    }
    private DialogueGraph.Node dialogueNode(String id) {
        if (id.equals("welcome")) return GUIDE_DIALOGUE.start();
        DialogueGraph.Transition first = GUIDE_DIALOGUE.choose("welcome", id.equals("quests") ? "quests"
                : id.equals("exploration") ? "explore" : "dungeons", Set.of());
        return first == null ? null : first.node();
    }
    private String dialogueText(String id) {
        DialogueGraph.Node node = dialogueNode(id);
        return node == null ? "The conversation has ended." : node.text();
    }
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDialogueChat(AsyncChatEvent event) {
        if (event.isCancelled()) return;
        Player senderPlayer = event.getPlayer();
        UUID playerId = senderPlayer.getUniqueId();
        DialogueSession session = dialogueSessions.get(playerId);
        if (session == null) return;

        // While a dialogue is active, its reply belongs to the dialogue and must
        // never leak into public chat, including expired or invalid replies.
        event.setCancelled(true);
        if (System.currentTimeMillis() >= session.expiresAt) {
            dialogueSessions.remove(playerId, session);
            scheduleDialogueTask(playerId,
                    () -> senderPlayer.sendMessage(LEGACY_GRAY + "The conversation has expired."));
            return;
        }
        String message = PlainTextComponentSerializer.plainText().serialize(event.message()).trim();
        if (message.equalsIgnoreCase("cancel")) {
            dialogueSessions.remove(playerId, session);
            scheduleDialogueTask(playerId,
                    () -> senderPlayer.sendMessage(LEGACY_GRAY + "Conversation ended."));
            return;
        }

        DialogueGraph.Node current = dialogueNode(session.nodeId);
        int availableChoices = current == null ? 0 : current.choices().size();
        java.util.OptionalInt choiceIndex = DialogueChoiceRules.parse(message, availableChoices);
        if (choiceIndex.isEmpty()) {
            scheduleDialogueTask(playerId, () -> {
                if (senderPlayer.isOnline()) {
                    senderPlayer.sendMessage(LEGACY_RED + "Choose one of the listed options, or type cancel.");
                    renderDialogue(senderPlayer, session);
                }
            });
            return;
        }
        dialogueSessions.remove(playerId, session);
        scheduleDialogueTask(playerId,
                () -> advanceDialogue(senderPlayer, session, choiceIndex.getAsInt()));
    }
    private void scheduleDialogueTask(UUID playerId, Runnable task) {
        try {
            if (moduleContext == null || !plugin.isEnabled()) {
                dialogueSessions.remove(playerId);
                return;
            }
            moduleContext.runTaskLater(task, 0L);
        } catch (RuntimeException shuttingDown) {
            dialogueSessions.remove(playerId);
        }
    }

    private void advanceDialogue(Player player, DialogueSession session, int choiceIndex) {
        if (!player.isOnline() || System.currentTimeMillis() >= session.expiresAt) {
            player.sendMessage(LEGACY_GRAY + "The conversation has expired.");
            return;
        }
        DialogueGraph.Node current = dialogueNode(session.nodeId);
        if (current == null || choiceIndex < 0 || choiceIndex >= current.choices().size()) {
            dialogueSessions.put(player.getUniqueId(), session);
            player.sendMessage(LEGACY_RED + "Choose one of the listed options.");
            return;
        }
        DialogueGraph.Choice choice = current.choices().get(choiceIndex);
        DialogueGraph.Transition transition = GUIDE_DIALOGUE.choose(session.nodeId, choice.id(), session.flags);
        if (transition == null) {
            dialogueSessions.put(player.getUniqueId(), session);
            player.sendMessage(LEGACY_RED + "That conversation choice is unavailable.");
            return;
        }
        session.flags.clear();
        session.flags.addAll(transition.flags());
        if (transition.ended()) {
            player.sendMessage(LEGACY_GRAY + "Village Guide: Safe travels.");
            return;
        }
        session.nodeId = transition.node().id();
        dialogueSessions.put(player.getUniqueId(), session);
        renderDialogue(player, session);
    }
    @EventHandler
    public void onBedLeave(PlayerBedLeaveEvent event) {
        // A successful overnight sleep advances the world clock into morning.
        if (event.getPlayer().getWorld().getTime() <= 1_000L) {
            advance(event.getPlayer(), "survive_night");
        }
    }
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTargetRangeHit(org.bukkit.event.entity.ProjectileHitEvent event) {
        if (!(event.getEntity() instanceof org.bukkit.entity.Arrow arrow)
                || !(arrow.getShooter() instanceof Player player)) return;
        org.bukkit.block.Block target = event.getHitBlock();
        if (target == null || target.getType() != Material.TARGET) return;
        advance(player, "target_hit");
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onCraft(CraftItemEvent event) {
        if (event.getWhoClicked() instanceof Player player) advance(player, "craft_item");
    }
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBrushSuspiciousBlock(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || event.getClickedBlock() == null
                || event.getItem() == null || event.getItem().getType() != Material.BRUSH) return;
        Material type = event.getClickedBlock().getType();
        if (type != Material.SUSPICIOUS_SAND && type != Material.SUSPICIOUS_GRAVEL) return;
        Player player = event.getPlayer();
        try {
            PlayerProfile profile = profile(player);
            if (profile.longStatistic("quests.archaeology.discovered") >= 128L) return;
            var block = event.getClickedBlock();
            String world = block.getWorld().getUID().toString().replace("-", "");
            String key = "quests.archaeology.blocks." + world + "."
                    + block.getX() + "." + block.getY() + "." + block.getZ();
            if (profile.longStatistic(key) != 0L) return;
            long previous = profile.longStatistic("quests.archaeology.discovered");
            profile.setLongStatistic(key, 1L);
            profile.setLongStatistic("quests.archaeology.discovered", previous + 1L);
            if (!persist(player, profile)) {
                profile.setLongStatistic(key, 0L);
                profile.setLongStatistic("quests.archaeology.discovered", previous);
                return;
            }
            advance(player, "archaeology");
        } catch (RuntimeException failure) {
            plugin.getLogger().warning("Archaeology objective could not be saved: " + failure.getMessage());
        }
    }
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTreasureChestDiscover(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || event.getClickedBlock() == null) return;
        Material type = event.getClickedBlock().getType();
        if (type != Material.CHEST && type != Material.TRAPPED_CHEST) return;
        org.bukkit.block.BlockState state = event.getClickedBlock().getState();
        if (!(state instanceof org.bukkit.loot.Lootable lootable) || lootable.getLootTable() == null
                || !"minecraft".equals(lootable.getLootTable().getKey().getNamespace())
                || !(lootable.getLootTable().getKey().getKey().equals("buried_treasure")
                || lootable.getLootTable().getKey().getKey().endsWith("/buried_treasure"))) return;
        Player player = event.getPlayer();
        try {
            PlayerProfile profile = profile(player);
            if (profile.longStatistic("quests.treasure.discovered") >= 64L) return;
            var block = event.getClickedBlock();
            String world = block.getWorld().getUID().toString().replace("-", "");
            String key = "quests.treasure.blocks." + world + "."
                    + block.getX() + "." + block.getY() + "." + block.getZ();
            if (profile.longStatistic(key) != 0L) return;
            long previous = profile.longStatistic("quests.treasure.discovered");
            profile.setLongStatistic(key, 1L);
            profile.setLongStatistic("quests.treasure.discovered", previous + 1L);
            if (!persist(player, profile)) {
                profile.setLongStatistic(key, 0L);
                profile.setLongStatistic("quests.treasure.discovered", previous);
                return;
            }
            advance(player, "discover_structure");
        } catch (RuntimeException failure) {
            plugin.getLogger().warning("Treasure discovery could not be saved: " + failure.getMessage());
        }
    }
    @EventHandler
    public void onVanillaLandmarkAdvancement(PlayerAdvancementDoneEvent event) {
        String landmark = VanillaStructureDiscoveryRules.landmarkId(
                event.getAdvancement().getKey().toString());
        if (landmark == null || !plugin.getConfig().getBoolean("core.quests.enabled", true)) return;
        try {
            recordVanillaLandmark(event.getPlayer(), landmark);
        } catch (RuntimeException failure) {
            plugin.getLogger().warning("Vanilla landmark discovery could not be saved: " + failure.getMessage());
        }
    }

    private boolean recordVanillaLandmark(Player player, String landmark) {
        return recordUniqueActivity(player, "quests.structures.ids." + landmark,
                "quests.structures.discovered", 64L, "weekly_landmarks", "discover_landmark");
    }

    /**
     * Saves a unique event/landmark marker and its weekly challenge progress
     * in the same profile transaction, so a failed challenge save cannot lose
     * the one-time activity receipt.
     */
    private boolean recordUniqueActivity(Player player, String markerKey, String totalKey,
                                          long maximum, String challengeId, String objective) {
        if (player == null || !player.isOnline()) return false;
        PlayerProfile profile = profile(player);
        if (profile.longStatistic(markerKey) != 0L
                || profile.longStatistic(totalKey) >= maximum) return false;
        if (!advanceQuestOnly(player, profile, objective)) return false;

        Challenge challenge = CHALLENGES.stream()
                .filter(value -> challengeId.equals(value.id()))
                .findFirst().orElse(null);
        String challengePath = challenge == null ? null : "challenges." + challenge.id() + ".";
        long oldMarker = profile.longStatistic(markerKey);
        long oldTotal = profile.longStatistic(totalKey);
        long oldPeriod = challengePath == null ? 0L : profile.longStatistic(challengePath + "period");
        long oldProgress = challengePath == null ? 0L : profile.longStatistic(challengePath + "progress");
        long oldCompleted = challengePath == null ? 0L : profile.longStatistic(challengePath + "completed");
        long period = challenge == null ? 0L : currentPeriod(challenge.period());
        long progress = challenge == null || oldPeriod != period ? 0L : oldProgress;
        long completed = challenge == null || oldPeriod != period ? 0L : oldCompleted;

        profile.setLongStatistic(markerKey, 1L);
        profile.setLongStatistic(totalKey, oldTotal + 1L);
        ProfileRewardTransaction.Result<AchievementGrant> reward = null;
        if (challenge != null) {
            profile.setLongStatistic(challengePath + "period", period);
            if (oldPeriod != period) {
                profile.setLongStatistic(challengePath + "progress", 0L);
                profile.setLongStatistic(challengePath + "completed", 0L);
            }
            if (completed != 1L) {
                long nextProgress = QuestObjectiveRules.nextProgress(progress, challenge.target(), 1L);
                profile.setLongStatistic(challengePath + "progress", nextProgress);
                if (nextProgress >= challenge.target()) {
                    reward = commitReward(player, profile, challengePath + "completed",
                            challenge.rewardXp(), "challenge_first");
                    if (!reward.committed()) {
                        rollbackUniqueActivity(profile, markerKey, totalKey, oldMarker, oldTotal,
                                challengePath, oldPeriod, oldProgress, oldCompleted);
                        return false;
                    }
                } else if (!persist(player, profile)) {
                    rollbackUniqueActivity(profile, markerKey, totalKey, oldMarker, oldTotal,
                            challengePath, oldPeriod, oldProgress, oldCompleted);
                    return false;
                }
            } else if (!persist(player, profile)) {
                rollbackUniqueActivity(profile, markerKey, totalKey, oldMarker, oldTotal,
                        challengePath, oldPeriod, oldProgress, oldCompleted);
                return false;
            }
        } else if (!persist(player, profile)) {
            rollbackUniqueActivity(profile, markerKey, totalKey, oldMarker, oldTotal,
                    null, 0L, 0L, 0L);
            return false;
        }

        if (reward != null && reward.committed()) {            Bukkit.getPluginManager().callEvent(new PlatinumChallengeCompletedEvent(
                    player, challenge.id(), challenge.title(), challenge.period(), challenge.rewardXp()));
            player.sendMessage(LEGACY_GOLD+"Challenge complete: "+challenge.title()+"! +"+challenge.rewardXp()+" Platinum XP");
            notifyAchievement(player, reward.stagedValue());
            try { plugin.getCommunityModule().service().awardGuildXp(player, 5L); }
            catch (RuntimeException ignored) { }
        }
        // The built-in weekly challenge was committed with the unique marker
        // above. Approved player challenges sharing this objective still need
        // their own progress transaction, without double-counting that entry.
        advanceChallenges(player, objective, challengeId);
        try { plugin.getCommunityModule().service().advanceGuildChallenge(player, objective); }
        catch (RuntimeException ignored) { }
        return true;
    }

    private void rollbackUniqueActivity(PlayerProfile profile, String markerKey, String totalKey,
                                        long oldMarker, long oldTotal, String challengePath,
                                        long oldPeriod, long oldProgress, long oldCompleted) {
        profile.setLongStatistic(markerKey, oldMarker);
        profile.setLongStatistic(totalKey, oldTotal);
        if (challengePath != null) {
            profile.setLongStatistic(challengePath + "period", oldPeriod);
            profile.setLongStatistic(challengePath + "progress", oldProgress);
            profile.setLongStatistic(challengePath + "completed", oldCompleted);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBiomeDiscover(PlayerMoveEvent event) {
        if (event.getTo() == null || event.getFrom().getWorld() != event.getTo().getWorld()
                || (event.getFrom().getBlockX() == event.getTo().getBlockX()
                && event.getFrom().getBlockY() == event.getTo().getBlockY()
                && event.getFrom().getBlockZ() == event.getTo().getBlockZ())) return;
        Player player = event.getPlayer();
        String biome = event.getTo().getBlock().getBiome().getKey().getKey().toLowerCase(java.util.Locale.ROOT);
        String key = "quests.exploration.biomes." + biome;
        try {
            PlayerProfile profile = profile(player);
            if (profile.longStatistic(key) != 0L
                    || profile.longStatistic("quests.exploration.discovered") >= 256L) return;
            long before = profile.longStatistic("quests.exploration.discovered");
            profile.setLongStatistic(key, 1L);
            profile.setLongStatistic("quests.exploration.discovered", before + 1L);
            if (!persist(player, profile)) {
                profile.setLongStatistic(key, 0L);
                profile.setLongStatistic("quests.exploration.discovered", before);
                return;
            }
            advance(player, "explore_biome");
        } catch (RuntimeException failure) {
            plugin.getLogger().warning("Quest exploration progress could not be saved: " + failure.getMessage());
        }
    }
    @EventHandler(priority = EventPriority.MONITOR)
    public void onMonsterKill(EntityDeathEvent event) {
        boolean hostileMonster = event.getEntity() instanceof Monster;
        boolean playerKiller = event.getEntity().getKiller() != null;
        boolean spawnerSpawned = event.getEntity().getPersistentDataContainer()
                .has(spawnerMobKey, PersistentDataType.BYTE);
        if (QuestRewardPolicy.shouldAdvanceMonsterObjective(hostileMonster, playerKiller, spawnerSpawned)) {
            advance(event.getEntity().getKiller(), "monster_hunter");
        }
    }
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onFish(PlayerFishEvent event){
        if(event.getState()==PlayerFishEvent.State.CAUGHT_FISH)advance(event.getPlayer(),"angler");
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDungeonArcheryHit(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Projectile projectile)
                || !(projectile instanceof Arrow)
                || !(projectile.getShooter() instanceof Player player)
                || !(event.getEntity() instanceof Monster)
                || event.getFinalDamage() <= 0.0D) return;
        advance(player, "archery_hit");
    }
    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        dialogueSessions.remove(event.getPlayer().getUniqueId());
    }
    @EventHandler
    public void onJoin(PlayerJoinEvent event){
        try{
            PlayerProfile p=profile(event.getPlayer());
            applySelectedTitle(event.getPlayer(),p);
            if(p.longStatistic("journey.onboarded")==0){
                p.setLongStatistic("journey.onboarded",1);
                if(!persist(event.getPlayer(),p)){p.setLongStatistic("journey.onboarded",0);return;}
                event.getPlayer().sendMessage(LEGACY_GOLD+"Welcome to Platinum Survival!");
                event.getPlayer().sendMessage(LEGACY_GRAY+"Open your Nether Star menu and start with the Player Handbook or Quest Board.");
                try { plugin.getSpawnVillageModule().service().teleportToSpawn(event.getPlayer()); }
                catch (RuntimeException ignored) { }
            }
        }catch(RuntimeException failure){plugin.getLogger().warning("Player journey welcome could not load profile.");}
    }
}