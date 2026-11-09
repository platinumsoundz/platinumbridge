package com.platinum.core.content;

import com.platinum.core.module.ModuleContext;
import com.platinum.core.module.PlatinumModule;

/** Owns canonical, platform-neutral content definitions. */
public final class ContentModule implements PlatinumModule {

    private ContentRegistry registry;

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
    }

    public ContentRegistry registry() {
        if (registry == null) {
            throw new IllegalStateException("Content module is not enabled.");
        }
        return registry;
    }
}
