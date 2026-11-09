package com.platinum.core.item;

import com.platinum.core.module.ModuleContext;
import com.platinum.core.module.PlatinumModule;

/**
 * Owns stable item metadata services for Platinum custom items.
 */
public final class ItemModule implements PlatinumModule {

    private ItemIdentityService identities;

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
    }

    public ItemIdentityService identities() {
        if (identities == null) {
            throw new IllegalStateException("Item module is not enabled.");
        }
        return identities;
    }
}
