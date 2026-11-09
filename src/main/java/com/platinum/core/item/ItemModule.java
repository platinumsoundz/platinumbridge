package com.platinum.core.item;

import com.platinum.core.module.ModuleContext;
import com.platinum.core.module.PlatinumModule;

/**
 * Owns stable item metadata services and canonical item creation.
 */
public final class ItemModule implements PlatinumModule {

    private ItemIdentityService identities;
    private PlatinumItemFactory factory;

    @Override
    public String id() {
        return "items";
    }

    @Override
    public String displayName() {
        return "Item Identity";
    }

    @Override
    public void enable(ModuleContext context) {
        identities = new ItemIdentityService(context.plugin());
        factory = new PlatinumItemFactory(identities);
    }

    public ItemIdentityService identities() {
        if (identities == null) {
            throw new IllegalStateException("Item module is not enabled.");
        }
        return identities;
    }

    public PlatinumItemFactory factory() {
        if (factory == null) {
            throw new IllegalStateException("Item module is not enabled.");
        }
        return factory;
    }
}
