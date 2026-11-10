package com.platinum.core.quest;

import com.platinum.Platinum;
import com.platinum.core.module.ModuleContext;
import com.platinum.core.module.PlatinumModule;
import com.platinum.core.dungeon.DungeonRunCoordinator;

/** Owns the starter quest board and player onboarding. */
public final class QuestModule implements PlatinumModule {
    private QuestService service;
    private final DungeonRunCoordinator dungeonRuns = new DungeonRunCoordinator();
    @Override public String id(){return "quests";}
    @Override public String displayName(){return "Quests and Onboarding";}
    @Override public java.util.List<String> dependencies(){return java.util.List.of("profiles");}
    @Override public void enable(ModuleContext context){
        Platinum plugin=(Platinum)context.plugin();
        service=new QuestService(plugin,plugin.getPlayerProfileModule());
        if(plugin.getConfig().getBoolean("core.quests.enabled",true))context.registerListener(service);
    }
    public QuestService service(){if(service==null)throw new IllegalStateException("Quest module unavailable.");return service;}
    public DungeonRunCoordinator dungeonRuns(){return dungeonRuns;}
    @Override public void disable(){dungeonRuns.interruptAll(System.currentTimeMillis());}
}
