package com.platinum.core.module;

import java.util.List;

/**
 * A self-contained feature area owned by PlatinumBridge.
 *
 * Modules must release their own non-Bukkit resources in disable().
 * Bukkit listeners and scheduled tasks registered through ModuleContext
 * are automatically cleaned up when the module is disabled or fails to enable.
 */
public interface PlatinumModule {

    /**
     * Stable lowercase identifier, for example "profiles" or "movement".
     */
    String id();

    /** Required modules that must be enabled before this module can start. */
    default List<String> dependencies() {
        return List.of();
    }

    /** Independently configurable feature declarations owned by this module. */
    default List<FeatureRegistry.Definition> features() {
        return List.of();
    }

    /**
     * Human-readable module name for diagnostics.
     */
    default String displayName() {
        return id();
    }

    /**
     * Start this module. If this method throws, the registry rolls back
     * resources registered through the supplied context.
     */
    void enable(ModuleContext context) throws Exception;

    /**
     * Stop this module and release resources it created outside ModuleContext.
     */
    default void disable() throws Exception {
        // Optional for modules without external resources.
    }
}
