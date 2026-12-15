package com.platinum.core.shop;

import com.platinum.Platinum;
import com.platinum.core.module.ModuleContext;
import com.platinum.core.module.PlatinumModule;

/** Lifecycle-managed native shop catalogue. */
public final class ShopModule implements PlatinumModule {

    private ShopService service;
    private AutoSellChestService autoSellChests;
    private NativeSpawnerService spawners;

    @Override
    public String id() {
        return "shop";
    }

    @Override
    public java.util.List<String> dependencies() {
        return java.util.List.of("economy", "items");
    }

    @Override
    public String displayName() {
        return "Platinum Shop";
    }

    @Override
    public void enable(ModuleContext context) {
        Platinum plugin = (Platinum) context.plugin();
        service = new ShopService(plugin);
        context.registerListener(service);
        if (!plugin.getConfig().getBoolean("core.modules.shop.enabled", true)) return;
        if (plugin.getConfig().getBoolean("core.shop.spawners.enabled", true)) {
            spawners = new NativeSpawnerService(plugin);
            context.registerListener(spawners);
        }
        if (plugin.getConfig().getBoolean("core.shop.auto-sell-chest.enabled", true)) {
            autoSellChests = new AutoSellChestService(plugin, service, plugin.getItemModule().identities());
            context.registerListener(autoSellChests);
            long intervalSeconds = Math.max(10L,
                    plugin.getConfig().getLong("core.shop.auto-sell-chest.interval-seconds", 60L));
            long intervalTicks = intervalSeconds * 20L;
            context.runTaskTimer(autoSellChests::tick, intervalTicks, intervalTicks);
            context.track(() -> org.bukkit.Bukkit.removeRecipe(
                    new org.bukkit.NamespacedKey(plugin, "auto_sell_chest")));
        }
    }

    public NativeSpawnerService spawners() {
        if (spawners == null) throw new IllegalStateException("Native spawners are not enabled.");
        return spawners;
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
