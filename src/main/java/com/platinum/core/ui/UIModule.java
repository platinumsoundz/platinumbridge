package com.platinum.core.ui;

import com.platinum.core.module.ModuleContext;
import com.platinum.core.module.PlatinumModule;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

/**
 * Owns all Platinum-managed transient UI channels.
 */
public final class UIModule implements PlatinumModule {

    private UIService service;

    @Override
    public String id() {
        return "ui";
    }

    @Override
    public String displayName() {
        return "UI Coordinator";
    }

    @Override
    public void enable(ModuleContext context) {
        service = context.track(new UIService(context.plugin()));
        context.registerListener(new Listener() {
            @EventHandler
            public void onQuit(PlayerQuitEvent event) {
                service.clearPlayer(event.getPlayer().getUniqueId());
            }
        });
    }

    public UIService service() {
        if (service == null) {
            throw new IllegalStateException("UI module is not enabled.");
        }
        return service;
    }
}
