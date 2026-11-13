package com.platinum.core.content;

import com.platinum.core.module.ModuleContext;
import com.platinum.core.module.PlatinumModule;

/** Owns canonical, platform-neutral content definitions. */
public final class ContentModule implements PlatinumModule {

    private ContentRegistry registry;
    private LegacyContentIdentityRegistry legacyIdentities;

    @Override
    public String id() {
        return "content";
    }

    @Override
    public String displayName() {
        return "Canonical Content";
    }

    @Override
    public void enable(ModuleContext context) {
        registry = new ContentRegistry();
        legacyIdentities = new LegacyContentIdentityRegistry();
        BuiltInContentCatalog.register(registry, legacyIdentities);
        try {
            ContentDefinitionLoader.LoadSummary loaded = ContentDefinitionLoader.loadDirectory(
                    context.plugin().getDataFolder().toPath().resolve("content"), registry,
                    context.plugin().getLogger());
            context.plugin().getLogger().info("[Content] Loaded " + loaded.loaded()
                    + " definition(s); rejected " + loaded.rejected() + " invalid/duplicate file(s).");
        } catch (java.io.IOException failure) {
            context.plugin().getLogger().warning("[Content] Could not scan content definitions: "
                    + failure.getMessage());
        }
        registry.freeze();
    }

    public LegacyContentIdentityRegistry legacyIdentities() {
        if (legacyIdentities == null) {
            throw new IllegalStateException("Content module is not enabled.");
        }
        return legacyIdentities;
    }

    public ContentRegistry registry() {
        if (registry == null) {
            throw new IllegalStateException("Content module is not enabled.");
        }
        return registry;
    }
}
