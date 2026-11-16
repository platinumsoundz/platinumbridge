package com.platinum.core.quest;

import com.platinum.Platinum;
import com.platinum.core.module.ModuleContext;
import com.platinum.core.module.PlatinumModule;
import com.platinum.core.dungeon.DungeonRunCoordinator;
import com.platinum.core.dungeon.DungeonChallengeService;
import com.platinum.core.dungeon.DungeonRunStore;
import com.platinum.core.dungeon.DungeonInstanceReturnStore;

/** Owns the starter quest board and player onboarding. */
public final class QuestModule implements PlatinumModule {
    private QuestService service;
    private final DungeonRunCoordinator dungeonRuns = new DungeonRunCoordinator();
    private DungeonRunStore dungeonRunStore;
    private DungeonInstanceReturnStore dungeonInstanceReturnStore;
    private boolean dungeonRunStorageAvailable;
    private DungeonChallengeService dungeonService;
    private ParkourCourseService parkourService;
    private PuzzleCourseService puzzleService;
    private PlayerChallengeGovernance challengeGovernance;
    private DragonEndgameService dragonEndgameService;
    private WitherEndgameService witherEndgameService;
    @Override public String id(){return "quests";}
    @Override public String displayName(){return "Quests and Onboarding";}
    @Override public java.util.List<String> dependencies(){return java.util.List.of("profiles", "combat", "community", "properties", "spawn-village");}
    @Override public java.util.List<com.platinum.core.module.FeatureRegistry.Definition> features(){
        return java.util.List.of(
                new com.platinum.core.module.FeatureRegistry.Definition("quests.core", "core.quests.enabled", java.util.List.of(), true),
                new com.platinum.core.module.FeatureRegistry.Definition("dungeons.core", "core.dungeons.enabled", java.util.List.of(), false),
                new com.platinum.core.module.FeatureRegistry.Definition("dungeons.arena", "core.dungeons.arena.enabled", java.util.List.of("dungeons.core"), false),
                new com.platinum.core.module.FeatureRegistry.Definition("dungeons.parkour", "core.dungeons.parkour.enabled", java.util.List.of("quests.core"), false),
                new com.platinum.core.module.FeatureRegistry.Definition("dungeons.puzzles", "core.dungeons.puzzles.enabled", java.util.List.of("quests.core"), false),
                new com.platinum.core.module.FeatureRegistry.Definition("endgame.dragon", "core.endgame.dragon.enabled", java.util.List.of(), false),
                new com.platinum.core.module.FeatureRegistry.Definition("endgame.wither", "core.endgame.wither.enabled", java.util.List.of(), false));
    }
    @Override public void enable(ModuleContext context){
        if (context.storageScope().isTest()) {
            context.markBlocked("Quests, dungeons, arenas and endgame remain disabled in Test Mode until profile rewards, challenge moderation, player/world state and restart recovery are isolated.");
            return;
        }
        Platinum plugin=(Platinum)context.plugin();
        try {
            challengeGovernance = new PlayerChallengeGovernance(plugin.getDataFolder().toPath(), context.storageScope());
        } catch (java.io.IOException | RuntimeException failure) {
            challengeGovernance = null;
            plugin.getLogger().severe("[Challenges] Player-created challenge moderation storage is unavailable; submissions and approvals are disabled: "
                    + failure.getMessage());
        }
        service=new QuestService(context,plugin.getPlayerProfileModule(),challengeGovernance);
        dungeonRunStore = new DungeonRunStore(plugin.getDataFolder().toPath(), context.storageScope());
        dungeonInstanceReturnStore = new DungeonInstanceReturnStore(plugin.getDataFolder().toPath(), context.storageScope());
        try {
            dungeonInstanceReturnStore.load();
        } catch (java.io.IOException | RuntimeException failure) {
            dungeonInstanceReturnStore = null;
            plugin.getLogger().severe("[Dungeons] Persistent instance return points are unavailable; isolated dungeon runs will fail closed: "
                    + failure.getMessage());
        }
        try {
            var recoveredRuns = dungeonRunStore.load();
            if (!dungeonRuns.restoreInterrupted(recoveredRuns)) {
                throw new java.io.IOException("Stored dungeon run history failed validation.");
            }
            dungeonRunStore.save(dungeonRuns.allRuns());
            dungeonRunStorageAvailable = true;
        } catch (java.io.IOException | RuntimeException failure) {
            dungeonRunStorageAvailable = false;
            plugin.getLogger().severe("[Dungeons] Durable run state is unavailable; dungeon activities will remain disabled: "
                    + failure.getMessage());
        }
        // Old dungeon entities are never resumed, even when the run store is corrupt or the feature is disabled.
        DungeonChallengeService.cleanupOrphanedEntities();
        if (context.isFeatureEnabled("quests.core")) {
            context.registerListener(service);
        }
        if (context.isFeatureEnabled("endgame.dragon")) {
            dragonEndgameService = context.track(new DragonEndgameService(plugin, context.storageScope()));
            context.registerListener(dragonEndgameService);
        }
        if (context.isFeatureEnabled("endgame.wither")) {
            witherEndgameService = context.track(new WitherEndgameService(plugin, context.storageScope()));
            context.registerListener(witherEndgameService);
        }
        if (context.isFeatureEnabled("dungeons.parkour")) {
            parkourService = context.track(new ParkourCourseService(plugin, plugin.getPlayerProfileModule(), service));
            context.registerListener(parkourService);
        }
        if (context.isFeatureEnabled("dungeons.puzzles")) {
            puzzleService = context.track(new PuzzleCourseService(plugin, plugin.getPlayerProfileModule(), service));
            context.registerListener(puzzleService);
        }
        if (context.isFeatureEnabled("dungeons.core") && dungeonRunStorageAvailable) {
            dungeonService = context.track(new DungeonChallengeService(context, dungeonRuns, service, dungeonRunStore, dungeonInstanceReturnStore));
            context.registerListener(dungeonService);
            context.runTaskTimer(dungeonService::tick, 20L, 20L);
        }
    }
    public QuestService service(){if(service==null)throw new IllegalStateException("Quest module unavailable.");return service;}
    public PlayerChallengeGovernance challengeGovernance(){
        if(challengeGovernance==null)throw new IllegalStateException("Player challenge moderation storage is unavailable.");
        return challengeGovernance;
    }
    public DragonEndgameService dragonEndgameService(){
        if(dragonEndgameService==null)throw new IllegalStateException("Dragon endgame feature is disabled or unavailable.");
        return dragonEndgameService;
    }
    public WitherEndgameService witherEndgameService(){
        if(witherEndgameService==null)throw new IllegalStateException("Wither endgame feature is disabled or unavailable.");
        return witherEndgameService;
    }
    public DungeonRunCoordinator dungeonRuns(){return dungeonRuns;}
    public DungeonChallengeService dungeonService(){
        if(dungeonService==null)throw new IllegalStateException("Dungeon challenge service unavailable.");
        return dungeonService;
    }
    @Override public void disable(){
        if(dungeonService!=null) dungeonService.close();
        if(parkourService!=null) parkourService.close();
        if(puzzleService!=null) puzzleService.close();
        dungeonRuns.interruptAll(System.currentTimeMillis());
    }
}
