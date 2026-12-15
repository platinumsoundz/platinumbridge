package com.platinum.core.profile;

import com.platinum.Platinum;
import com.platinum.core.module.ModuleContext;
import com.platinum.core.module.PlatinumModule;

import java.util.LinkedHashSet;
import java.util.Set;

/** Lifecycle owner for Platinum's independent native skills. */
public final class SkillProgressionModule implements PlatinumModule {

    private final Platinum plugin;
    private SkillProgressionService service;

    public SkillProgressionModule(Platinum plugin) { this.plugin = plugin; }

    @Override public String id() { return "skills"; }
    @Override public String displayName() { return "Native Skills"; }

    @Override
    public void enable(ModuleContext context) {
        Set<String> configured = new LinkedHashSet<>(plugin.getConfig().getStringList("core.skills.catalogue"));
        if (configured.isEmpty()) {
            configured.addAll(Set.of("archery", "fighting", "defense", "farming", "foraging",
                    "mining", "fishing", "excavation", "agility", "alchemy", "enchanting"));
        }
        service = new SkillProgressionService(
                Math.max(1L, plugin.getConfig().getLong("core.skills.base-xp-per-level", 50L)),
                Math.max(0L, plugin.getConfig().getLong("core.skills.increment-per-level", 25L)),
                Math.max(1, plugin.getConfig().getInt("core.skills.maximum-level", 10000)), configured);
    }

    public SkillProgressionService service() {
        if (service == null) throw new IllegalStateException("Native skills module is not enabled.");
        return service;
    }
}
