package com.platinum.core.explorer;

import com.platinum.core.module.ModuleContext;
import com.platinum.core.module.PlatinumModule;

/**
 * Owns the safe foundations for Atlas discovery and Explorer's Scope.
 * Scanning and player-facing activation remain disabled until world ownership
 * and staging acceptance are verified.
 */
public final class ExplorerModule implements PlatinumModule {
    private DiscoveryRegistry discoveries;
    private AtlasScanBudget scanBudget;
    private ExplorerScopeService scopeService;

    @Override
    public String id() {
        return "explorer";
    }

    @Override
    public String displayName() {
        return "World Atlas and Explorer's Scope";
    }

    @Override
    public void enable(ModuleContext context) {
        discoveries = new DiscoveryRegistry();
        scanBudget = AtlasScanBudget.conservativeDefaults();
        scopeService = new ExplorerScopeService();
    }

    public DiscoveryRegistry discoveries() {
        if (discoveries == null) throw new IllegalStateException("Explorer module is not enabled.");
        return discoveries;
    }

    public AtlasScanBudget scanBudget() {
        if (scanBudget == null) throw new IllegalStateException("Explorer module is not enabled.");
        return scanBudget;
    }

    public ExplorerScopeService scopeService() {
        if (scopeService == null) throw new IllegalStateException("Explorer module is not enabled.");
        return scopeService;
    }
}
