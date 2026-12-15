package com.platinum.core.platform;

import com.platinum.core.module.ModuleContext;
import com.platinum.core.module.PlatinumModule;

/** Owns provider-neutral client platform detection. */
public final class PlatformModule implements PlatinumModule {

    private ClientPlatformService service;

    @Override
    public String id() {
        return "platform";
    }

    @Override
    public String displayName() {
        return "Cross-Platform Identity";
    }

    @Override
    public void enable(ModuleContext context) {
        service = new ClientPlatformService();
    }

    public ClientPlatformService service() {
        if (service == null) {
            throw new IllegalStateException("Platform module is not enabled.");
        }
        return service;
    }
}
