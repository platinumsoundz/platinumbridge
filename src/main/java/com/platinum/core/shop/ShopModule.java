package com.platinum.core.shop;

import com.platinum.Platinum;
import com.platinum.core.module.ModuleContext;
import com.platinum.core.module.PlatinumModule;

/** Lifecycle-managed native shop catalogue. */
public final class ShopModule implements PlatinumModule {

    private ShopService service;

    @Override
    public String id() {
        return "shop";
    }

    @Override
    public String displayName() {
        return "Platinum Shop";
    }

    @Override
    public void enable(ModuleContext context) {
        service = new ShopService((Platinum) context.plugin());
    }

    public ShopService service() {
        if (service == null) throw new IllegalStateException("Shop module is not enabled.");
        return service;
    }
}
