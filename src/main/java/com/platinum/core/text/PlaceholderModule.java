package com.platinum.core.text;

import com.platinum.Platinum;
import com.platinum.core.module.ModuleContext;
import com.platinum.core.module.PlatinumModule;

/** Lifecycle-managed native text placeholder module. */
public final class PlaceholderModule implements PlatinumModule {

    private PlaceholderService service;

    @Override
    public String id() {
        return "placeholders";
    }

    @Override
    public String displayName() {
        return "Native Placeholders";
    }

    @Override
    public void enable(ModuleContext context) {
        if (context.storageScope().isTest()) {
            context.markBlocked("Native placeholders remain disabled in Test Mode until profile, economy and player-derived data exposure are isolated.");
            return;
        }
        service = new PlaceholderService((Platinum) context.plugin());
    }

    public PlaceholderService service() {
        if (service == null) throw new IllegalStateException("Placeholder module is not enabled.");
        return service;
    }
}
