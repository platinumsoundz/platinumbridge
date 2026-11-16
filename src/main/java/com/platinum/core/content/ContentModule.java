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
        java.util.logging.Logger contentLogger = scopedLogger(context);
        java.nio.file.Path dataFolder = context.plugin().getDataFolder().toPath();
        java.nio.file.Path contentDirectory = TestModeStoragePaths.resolve(
                dataFolder, context.storageScope(), "content");
        java.nio.file.Path contentPackDirectory = TestModeStoragePaths.resolve(
                dataFolder, context.storageScope(), "content-packs");
        try {
            ContentDefinitionLoader.LoadSummary loaded = ContentDefinitionLoader.loadDirectory(
                    contentDirectory, registry, contentLogger);
            contentLogger.info("[Content] Loaded " + loaded.loaded()
                    + " definition(s); rejected " + loaded.rejected() + " invalid/duplicate file(s).");
        } catch (java.io.IOException failure) {
            contentLogger.warning("[Content] Could not scan content definitions: "
                    + failure.getMessage());
        }
        try {
            ContentPackLoader.LoadSummary packs = ContentPackLoader.loadDirectory(
                    contentPackDirectory, registry, contentLogger);
            contentLogger.info("[Content Packs] Loaded " + packs.packsLoaded()
                    + " pack(s), " + packs.definitionsLoaded() + " definition(s); rejected "
                    + packs.rejectedPacks() + " pack(s) and " + packs.rejectedDefinitions()
                    + " definition(s).");
        } catch (java.io.IOException failure) {
            contentLogger.warning("[Content Packs] Pack directory unavailable; "
                    + "built-in and flat content definitions remain active: " + failure.getMessage());
        }
        registry.freeze();
    }

    private static java.util.logging.Logger scopedLogger(ModuleContext context) {
        if (!context.storageScope().isTest()) return context.plugin().getLogger();

        // Content definitions and packs may contain session-specific file names
        // and validation details. Route those messages to the scoped diagnostic
        // report rather than the shared server log.
        java.util.logging.Logger logger = java.util.logging.Logger.getAnonymousLogger();
        logger.setUseParentHandlers(false);
        logger.setLevel(java.util.logging.Level.ALL);
        java.util.logging.Handler handler = new java.util.logging.Handler() {
            {
                setLevel(java.util.logging.Level.ALL);
            }

            @Override
            public void publish(java.util.logging.LogRecord record) {
                if (record == null || !isLoggable(record)) return;
                java.util.logging.Level level = record.getLevel();
                com.platinum.core.diagnostics.DiagnosticSeverity severity =
                        level.intValue() >= java.util.logging.Level.SEVERE.intValue()
                                ? com.platinum.core.diagnostics.DiagnosticSeverity.ERROR
                                : level.intValue() >= java.util.logging.Level.WARNING.intValue()
                                ? com.platinum.core.diagnostics.DiagnosticSeverity.WARNING
                                : com.platinum.core.diagnostics.DiagnosticSeverity.INFO;
                context.diagnostics().record(severity, "content",
                        com.platinum.core.diagnostics.DiagnosticPhase.MODULE_STARTUP,
                        record.getMessage(), record.getThrown());
            }

            @Override public void flush() { }
            @Override public void close() { }
        };
        logger.addHandler(handler);
        return logger;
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
