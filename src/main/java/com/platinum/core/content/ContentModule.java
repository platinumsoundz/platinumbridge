package com.platinum.core.content;

import com.platinum.core.module.ModuleContext;
import com.platinum.core.setup.TestModeStoragePaths;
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
        java.nio.file.Path dataFolder = context.plugin().getDataFolder().toPath();
        java.nio.file.Path contentDirectory = TestModeStoragePaths.resolve(
                dataFolder, context.storageScope(), "content");
        java.nio.file.Path contentPackDirectory = TestModeStoragePaths.resolve(
                dataFolder, context.storageScope(), "content-packs");
        try {
            ContentDefinitionLoader.LoadSummary loaded = ContentDefinitionLoader.loadDirectory(
                    contentDirectory, registry, context.plugin().getLogger());
            context.plugin().getLogger().info("[Content] Loaded " + loaded.loaded()
                    + " definition(s); rejected " + loaded.rejected() + " invalid/duplicate file(s).");
        } catch (java.io.IOException failure) {
            context.plugin().getLogger().warning("[Content] Could not scan content definitions: "
                    + failure.getMessage());
        }
        try {
            ContentPackLoader.LoadSummary packs = ContentPackLoader.loadDirectory(
                    contentPackDirectory, registry, context.plugin().getLogger());
            context.plugin().getLogger().info("[Content Packs] Loaded " + packs.packsLoaded()
                    + " pack(s), " + packs.definitionsLoaded() + " definition(s); rejected "
                    + packs.rejectedPacks() + " pack(s) and " + packs.rejectedDefinitions()
                    + " definition(s).");
        } catch (java.io.IOException failure) {
            context.plugin().getLogger().warning("[Content Packs] Pack directory unavailable; "
                    + "built-in and flat content definitions remain active: " + failure.getMessage());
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
