package com.platinum.core.ability;

import com.platinum.core.module.ModuleContext;
import com.platinum.core.module.PlatinumModule;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

/**
 * Owns the shared ability registry and per-player cooldown lifecycle.
 */
public final class AbilityModule implements PlatinumModule {

    private AbilityService service;

    @Override
    public String id() {
        return "abilities";
    }

    @Override
    public String displayName() {
        return "Ability Engine";
    }

    @Override
    public java.util.List<String> dependencies() {
        return java.util.List.of("character-build", "profiles");
    }

    @Override
    public void enable(ModuleContext context) {
        if (context.storageScope().isTest()) {
            context.markBlocked("Ability cooldowns and player ability listeners remain disabled in Test Mode until player state and unlock effects are isolated.");
            return;
        }
        service = new AbilityService(context.plugin());
        context.registerListener(new Listener() {
            @EventHandler
            public void onQuit(PlayerQuitEvent event) {
                service.clearPlayer(event.getPlayer().getUniqueId());
            }
        });
    }

    public AbilityService service() {
        if (service == null) {
            throw new IllegalStateException("Ability module is not enabled.");
        }
        return service;
    }
}
