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
        if (context.storageScope().isTest()) {
            context.markBlocked("Skill progression remains disabled in Test Mode until profile persistence, XP rewards and unlock effects are isolated.");
            return;
        }
        long baseXp = Math.max(1L, plugin.getConfig().getLong("core.skills.base-xp-per-level", 50L));
        long incrementXp = Math.max(0L, plugin.getConfig().getLong("core.skills.increment-per-level", 25L));
        int maximumLevel = Math.max(1, plugin.getConfig().getInt("core.skills.maximum-level", 10000));
        SkillDefinitionCatalog catalogue = SkillDefinitionCatalog.fromConfig(plugin.getConfig());
        service = new SkillProgressionService(catalogue.ordered(), baseXp, incrementXp, maximumLevel);
    }

    public SkillProgressionService service() {
        if (service == null) throw new IllegalStateException("Native skills module is not enabled.");
        return service;
    }
}
