package com.platinum.core.profile;

import com.platinum.Platinum;
import com.platinum.core.module.ModuleContext;
import com.platinum.core.module.PlatinumModule;

/** Lifecycle boundary for shared character build calculations and choices. */
public final class CharacterBuildModule implements PlatinumModule {
    private final Platinum plugin;
    private CharacterBuildService service;

    public CharacterBuildModule(Platinum plugin) { this.plugin = plugin; }

    @Override public String id() { return "character-build"; }
    @Override public String displayName() { return "Character Builds and Derived Attributes"; }
    @Override public java.util.List<String> dependencies() {
        return java.util.List.of("profiles", "skills");
    }

    @Override public void enable(ModuleContext context) {
        int maximumLevel = Math.max(1, plugin.getProgressionService().maximumLevel());
        int levelsPerPoint = Math.max(1, Math.min(25,
                plugin.getConfig().getInt("core.progression.build.levels-per-point", 5)));
        CharacterBuildCatalog catalog = CharacterBuildCatalog.fromConfig(
                plugin.getConfig().getConfigurationSection("core.progression.build"));
        service = new CharacterBuildService(maximumLevel, levelsPerPoint, catalog);
    }

    public CharacterBuildService service() {
        if (service == null) throw new IllegalStateException("Character build module is not enabled.");
        return service;
    }
}
