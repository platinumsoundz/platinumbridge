package com.platinum.core.sleeve;

import com.platinum.core.module.ModuleContext;
import com.platinum.core.module.PlatinumModule;

/** Owns the five-Sleeve registry and dedicated equipment-slot service. */
public final class SleeveModule implements PlatinumModule {

    private SleeveRegistry registry;
    private SleeveLoadoutService loadouts;
    private SleeveItemFactory items;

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
        items = new SleeveItemFactory(context.plugin());
    }

    public SleeveRegistry registry() {
        if (registry == null) {
            throw new IllegalStateException("Sleeve module is not enabled.");
        }
        return registry;
    }

    public SleeveItemFactory items() {
        if (items == null) {
            throw new IllegalStateException("Sleeve module is not enabled.");
        }
        return items;
    }

    public SleeveLoadoutService loadouts() {
        if (loadouts == null) {
            throw new IllegalStateException("Sleeve module is not enabled.");
        }
        return loadouts;
    }
}
