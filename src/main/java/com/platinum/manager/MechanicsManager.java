package com.platinum.manager;

import com.platinum.Platinum;
import com.platinum.mechanics.*;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;

import java.util.ArrayList;
import java.util.List;

public class MechanicsManager {
    private final Platinum plugin;
    private StepCounterHandler stepCounterHandler;
    private final List<Listener> registeredListeners = new ArrayList<>();
    private boolean initialized;

    public MechanicsManager(Platinum plugin) {
        this.plugin = java.util.Objects.requireNonNull(plugin, "plugin");
        if (this.plugin.storageScope().isTest()) {
            throw new IllegalStateException(
                    "Legacy mechanics cannot be constructed in Test Mode until their listeners and effects are isolated.");
        }
    }

    public void init() {
        if (initialized) return;
        if (plugin.getModuleRegistry() != null
                && plugin.getModuleRegistry().storageScope().isTest()) {
            plugin.getLogger().warning("[Test Mode] Legacy mechanics are disabled until their listeners and effects are isolated.");
            return;
        }
        try {
            FileConfiguration config = plugin.getConfig();

            // The opt-in ability-engine migration replaces these three legacy
            // listeners as a group. All other legacy mechanics remain untouched.
            boolean useAbilityMovement = config.getBoolean("mechanics.ability-engine-movement.enabled", false);

            if (!useAbilityMovement && config.getBoolean("mechanics.double-jump.enabled", true)) {
                register(new BackDashHandler(plugin));
            }
            if (!useAbilityMovement && config.getBoolean("mechanics.air-dash.enabled", true)) {
                register(new AirDashHandler(plugin));
            }
            if (!useAbilityMovement && config.getBoolean("mechanics.floor-slide.enabled", true)) {
                register(new FloorSlideHandler(plugin));
            }
            if (config.getBoolean("mechanics.grapple.enabled", true)) {
                register(new GrappleHandler(plugin));
            }
            if (!useAbilityMovement && config.getBoolean("mechanics.combat-roll.enabled", true)) {
                register(new CombatRollHandler(plugin));
            }
            if (config.getBoolean("mechanics.attack.enabled", true)) {
                register(new AttackHandler(plugin));
            }
            if (config.getBoolean("mechanics.crossbow-gun.enabled", true)) {
                register(new CrossbowGunHandler(plugin));
            }
            if (config.getBoolean("mechanics.step-counter.enabled", true)) {
                this.stepCounterHandler = new StepCounterHandler(plugin);
                register(this.stepCounterHandler);
            }
            initialized = true;
        } catch (RuntimeException | LinkageError failure) {
            shutdown();
            throw failure;
        }
    }

    private void register(Listener listener) {
        try {
            Bukkit.getPluginManager().registerEvents(listener, plugin);
            registeredListeners.add(listener);
        } catch (RuntimeException | LinkageError failure) {
            HandlerList.unregisterAll(listener);
            throw failure;
        }
    }

    public StepCounterHandler getStepCounterHandler() {
        return this.stepCounterHandler;
    }

    public void shutdown() {
        for (Listener listener : List.copyOf(registeredListeners)) {
            HandlerList.unregisterAll(listener);
        }
        registeredListeners.clear();
        stepCounterHandler = null;
        initialized = false;
    }
}