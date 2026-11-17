package com.platinum.core.profile;

import com.platinum.Platinum;
import com.platinum.core.module.ModuleContext;
import com.platinum.core.module.PlatinumModule;

/** Lifecycle boundary for shared character build calculations and choices. */
public final class CharacterBuildModule implements PlatinumModule {
    private final Platinum plugin;
    private CharacterBuildService service;
    private CharacterStatProvider statProvider;
    private CharacterBuildGameplayEffects gameplayEffects;

    public CharacterBuildModule(Platinum plugin) { this.plugin = plugin; }

    @Override public String id() { return "character-build"; }
    @Override public String displayName() { return "Character Builds and Derived Attributes"; }
    @Override public java.util.List<String> dependencies() {
        return java.util.List.of("profiles", "skills");
    }

    @Override public java.util.List<com.platinum.core.module.FeatureRegistry.Definition> features() {
        return java.util.List.of(new com.platinum.core.module.FeatureRegistry.Definition(
                "character-build.gameplay", "core.progression.character-build-gameplay.enabled",
                java.util.List.of(), false));
    }

    @Override public void enable(ModuleContext context) {
        if (context.storageScope().isTest()) {
            context.markBlocked("Character builds remain disabled in Test Mode until profile persistence, equipment state and unlock effects are isolated.");
            return;
        }
        int maximumLevel = Math.max(1, plugin.getProgressionService().maximumLevel());
        int levelsPerPoint = Math.max(1, Math.min(25,
                plugin.getConfig().getInt("core.progression.build.levels-per-point", 5)));
        var skillDefinitions = plugin.getSkillProgressionModule().service().definitions().values();
        service = new CharacterBuildService(maximumLevel, levelsPerPoint,
                CharacterBuildCatalog.fromConfig(plugin.getConfig().getConfigurationSection("core.progression.build")),
                skillDefinitions);
        statProvider = new CharacterStatProvider(service);
        gameplayEffects = new CharacterBuildGameplayEffects(plugin);
        context.track(gameplayEffects);
        context.registerListener(gameplayEffects);
        context.runTaskTimer(gameplayEffects::refreshOnlinePlayers, 20L, 20L);
    }

    public CharacterStatProvider statProvider() {
        if (statProvider == null) throw new IllegalStateException("Character stat provider is not enabled.");
        return statProvider;
    }

    public CharacterBuildService service() {
        if (service == null) throw new IllegalStateException("Character build module is not enabled.");
        return service;
    }
}
