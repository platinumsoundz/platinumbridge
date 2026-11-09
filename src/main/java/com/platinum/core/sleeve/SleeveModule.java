package com.platinum.core.sleeve;

import com.platinum.core.module.ModuleContext;
import com.platinum.core.module.PlatinumModule;

/** Owns the five-Sleeve registry and dedicated equipment-slot service. */
public final class SleeveModule implements PlatinumModule {

    private SleeveRegistry registry;
    private SleeveLoadoutService loadouts;

    @Override
    public String id() {
        return "sleeves";
    }

    @Override
    public String displayName() {
        return "The Five Sleeves";
    }

    @Override
    public void enable(ModuleContext context) {
        registry = new SleeveRegistry();
        loadouts = new SleeveLoadoutService(registry);
    }

    public SleeveRegistry registry() {
        if (registry == null) {
            throw new IllegalStateException("Sleeve module is not enabled.");
        }
        return registry;
    }

    public SleeveLoadoutService loadouts() {
        if (loadouts == null) {
            throw new IllegalStateException("Sleeve module is not enabled.");
        }
        return loadouts;
    }
}
