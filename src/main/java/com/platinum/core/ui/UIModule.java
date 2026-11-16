package com.platinum.core.ui;

import com.platinum.core.module.ModuleContext;
import com.platinum.core.module.PlatinumModule;
import com.platinum.core.text.MessageCatalog;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

/**
 * Owns all Platinum-managed transient UI channels.
 */
public final class UIModule implements PlatinumModule {

    private UIService service;
    private MessageCatalog messages;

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
        if (context.storageScope().isTest()) {
            context.markBlocked("UI coordination remains disabled in Test Mode until player UI state, interaction callbacks and platform-specific delivery are session-safe.");
            return;
        }
        service = context.track(new UIService(context.plugin()));
        messages = new MessageCatalog(context.plugin());
        context.registerListener(new Listener() {
            @EventHandler
            public void onQuit(PlayerQuitEvent event) {
                service.clearPlayer(event.getPlayer().getUniqueId());
            }
        });
    }

    public MessageCatalog messages() {
        if (messages == null) throw new IllegalStateException("Message catalogue is not enabled.");
        return messages;
    }

    public UIService service() {
        if (service == null) {
            throw new IllegalStateException("UI module is not enabled.");
        }
        return service;
    }
}
