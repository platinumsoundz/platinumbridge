package com.platinum.core.shop;

import com.platinum.Platinum;
import com.platinum.core.module.ModuleContext;
import com.platinum.core.module.PlatinumModule;

/** Lifecycle-managed native shop catalogue. */
public final class ShopModule implements PlatinumModule {

    private ShopService service;
    private AutoSellChestService autoSellChests;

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
        Platinum plugin = (Platinum) context.plugin();
        service = new ShopService(plugin);
        if (!plugin.getConfig().getBoolean("core.modules.shop.enabled", true)) return;
        autoSellChests = new AutoSellChestService(plugin, service, plugin.getItemModule().identities());
        context.registerListener(autoSellChests);
        context.runTaskTimer(autoSellChests::tick, 1200L, 1200L);
        context.track(() -> org.bukkit.Bukkit.removeRecipe(
                new org.bukkit.NamespacedKey(plugin, "auto_sell_chest")));
    }

    public AutoSellChestService autoSellChests() {
        if (autoSellChests == null) throw new IllegalStateException("Auto-Sell Chest service is not enabled.");
        return autoSellChests;
    }

    public ShopService service() {
        if (service == null) throw new IllegalStateException("Shop module is not enabled.");
        return service;
    }
}
