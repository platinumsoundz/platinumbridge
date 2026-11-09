package com.platinum.manager;

import com.platinum.Platinum;
import com.platinum.api.RewardProvider;
import com.platinum.bridge.placeholders.PlatinumBridgeExpansion;
import com.platinum.integration.*;
import me.clip.placeholderapi.PlaceholderAPI;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import java.util.ArrayList;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;

public class BridgeManager {

    public record BridgeSnapshot(String id, String implementation, String state, String lastError) { }

    private final Map<String, BridgeSnapshot> bridgeStates = new LinkedHashMap<>();

    private final Platinum plugin;
    private final List<ServerBridge> activeBridges = new ArrayList<>();
    private PlatinumBridgeExpansion placeholderExpansion;

    public BridgeManager(Platinum plugin) {
        this.plugin = plugin;
    }

    public String getPlaceholderValue(Player player, String placeholder) {
        if (plugin.getServer().getPluginManager().getPlugin("PlaceholderAPI") != null) {
            return PlaceholderAPI.setPlaceholders(player, placeholder);
        }
        return "0";
    }

    public void reload() {
        shutdown();
        init();
    }

    public void init() {
        // All these bridges are now RewardProviders that auto-register
        // with plugin.getRewardsManager() during their init() call
        ServerBridge[] bridges = {
                new AuraSkillsBridge(plugin),
                new CelestCombatBridge(plugin),
                new EconomyShopGUIBridge(plugin),
                new EliteMobsBridge(plugin),
                new EssentialsXBridge(plugin),
                new HereNavyBridge(plugin),
                new LevelledMobsBridge(plugin),
                new MiningBoostBridge(plugin),
                new QuestAcceptBridge(plugin),
                new QuestCompleteBridge(plugin),
                new RPGToolsBridge(plugin),
                new SimpleSurvivalRPGBridge(plugin),
                new SkillTreeBridge(plugin),
                new TreeChopperBridge(plugin),
                new VeinMinerBridge(plugin)
        };

        for (ServerBridge bridge : bridges) {
            String id = bridge.getClass().getSimpleName();
            bridgeStates.put(id, new BridgeSnapshot(id, bridge.getClass().getName(), "STARTING", ""));
            try {
                bridge.init();
                activeBridges.add(bridge);
                bridgeStates.put(id, new BridgeSnapshot(id, bridge.getClass().getName(), "ACTIVE", ""));
            } catch (Exception | LinkageError failure) {
                String message = safeMessage(failure);
                bridgeStates.put(id, new BridgeSnapshot(id, bridge.getClass().getName(), "FAILED", message));
                plugin.getLogger().severe("[Platinum] Failed to initialize bridge " + id + ": " + message);
                try {
                    bridge.disable();
                } catch (Exception | LinkageError cleanupFailure) {
                    plugin.getLogger().warning("[Platinum] Partial bridge cleanup failed for " + id + ": "
                            + safeMessage(cleanupFailure));
                } finally {
                    cleanupBridgeRegistrations(bridge);
                }
            }
        }

        if (plugin.getServer().getPluginManager().getPlugin("PlaceholderAPI") != null) {
            if (placeholderExpansion != null) {
                placeholderExpansion.unregister();
            }
            placeholderExpansion = new PlatinumBridgeExpansion(plugin);
            if (placeholderExpansion.register()) {
                plugin.getLogger().info("[Platinum] PlaceholderAPI expansion registered.");
            } else {
                plugin.getLogger().warning("[Platinum] PlaceholderAPI expansion could not be registered.");
            }
        }
    }

    public List<BridgeSnapshot> snapshots() {
        return List.copyOf(bridgeStates.values());
    }

    public void shutdown() {
        if (placeholderExpansion != null) {
            placeholderExpansion.unregister();
            placeholderExpansion = null;
        }
        for (ServerBridge bridge : activeBridges) {
            String id = bridge.getClass().getSimpleName();
            try {
                bridge.disable();
                bridgeStates.put(id, new BridgeSnapshot(id, bridge.getClass().getName(), "STOPPED", ""));
            } catch (Exception | LinkageError failure) {
                String message = safeMessage(failure);
                bridgeStates.put(id, new BridgeSnapshot(id, bridge.getClass().getName(), "STOP_FAILED", message));
                plugin.getLogger().warning("[Platinum] Error disabling bridge " + id + ": " + message);
            } finally {
                cleanupBridgeRegistrations(bridge);
            }
        }
        activeBridges.clear();
    }

    private void cleanupBridgeRegistrations(ServerBridge bridge) {
        if (bridge instanceof Listener listener) {
            HandlerList.unregisterAll(listener);
        }
        if (bridge instanceof RewardProvider provider && plugin.getRewardsManager() != null) {
            plugin.getRewardsManager().unregisterProvider(provider);
        }
    }

    private static String safeMessage(Throwable failure) {
        String message = failure.getMessage();
        if (message == null || message.isBlank()) message = failure.getClass().getSimpleName();
        return message.length() > 240 ? message.substring(0, 240) : message;
    }
}