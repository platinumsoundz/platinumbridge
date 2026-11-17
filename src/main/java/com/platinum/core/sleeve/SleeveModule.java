package com.platinum.core.sleeve;

import com.platinum.core.profile.PlayerProfileModule;
import com.platinum.core.module.ModuleContext;
import com.platinum.core.module.PlatinumModule;

/** Owns the five-Sleeve registry and dedicated equipment-slot service. */
public final class SleeveModule implements PlatinumModule {

    private final PlayerProfileModule profileModule;
    private SleeveRegistry registry;
    private SleeveLoadoutService loadouts;
    private SleeveItemFactory items;

    public SleeveModule(PlayerProfileModule profileModule) {
        this.profileModule = java.util.Objects.requireNonNull(profileModule, "profileModule");
    }

    @Override
    public String id() {
        return "sleeves";
    }

    @Override
    public java.util.List<String> dependencies() {
        return java.util.List.of("profiles");
    }

    @Override
    public String displayName() {
        return "The Five Sleeves";
    }

    @Override
    public void enable(ModuleContext context) {
        if (context.storageScope().isTest()) {
            context.markBlocked("Sleeve loadouts and item listeners remain disabled in Test Mode until profile, inventory, item metadata and progression state are isolated.");
            return;
        }
        registry = new SleeveRegistry();
        SleevePrototypeCatalog.register(registry);
        loadouts = new SleeveLoadoutService(registry);
        items = new SleeveItemFactory(context.plugin());
        context.registerListener(new SleeveItemListener(
                profileModule.profiles(), registry, loadouts, items));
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
