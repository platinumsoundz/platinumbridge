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
    public java.util.List<com.platinum.core.module.FeatureRegistry.Definition> features() {
        return java.util.List.of(
                new com.platinum.core.module.FeatureRegistry.Definition(
                        "shop.spawners", "core.shop.spawners.enabled", java.util.List.of(), true),
                new com.platinum.core.module.FeatureRegistry.Definition(
                        "shop.auto-sell-chest", "core.shop.auto-sell-chest.enabled", java.util.List.of(), true)
        );
    }

    @Override
    public void enable(ModuleContext context) {
        Platinum plugin = (Platinum) context.plugin();
        if (context.storageScope().isTest()) {
            plugin.getLogger().warning("[Shop] Disabled in Test Mode until wallets, inventories, item delivery, auto-sell chest state and transaction recovery are fully isolated.");
            return;
        }
        service = new ShopService(plugin, context.storageScope());
        context.registerListener(service);
        if (!plugin.getConfig().getBoolean("core.modules.shop.enabled", true)) return;
        if (context.isFeatureEnabled("shop.spawners")) {
            spawners = new NativeSpawnerService(plugin);
            context.registerListener(spawners);
        }
        if (context.isFeatureEnabled("shop.auto-sell-chest")) {
            autoSellChests = new AutoSellChestService(plugin, service, plugin.getItemModule().identities());
            context.registerListener(autoSellChests);
            long intervalSeconds = Math.max(10L,
                    plugin.getConfig().getLong("core.shop.auto-sell-chest.interval-seconds", 60L));
            long intervalTicks = intervalSeconds * 20L;
            context.runTaskTimer(autoSellChests::tick, intervalTicks, intervalTicks);
            context.track(() -> org.bukkit.Bukkit.removeRecipe(
                    com.platinum.core.persistence.PersistentDataKeys.key("auto_sell_chest")));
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
