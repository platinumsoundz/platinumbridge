package com.platinum.core.integration;

import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginDescriptionFile;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.ServicesManager;
import org.bukkit.permissions.Permission;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Discovers every plugin visible to Bukkit using public metadata only.
 *
 * This service deliberately does not load third-party classes, invoke plugin
 * APIs, alter service registrations, or disable/replace plugins. Unknown
 * plugins are still catalogued; compatibility requires a separate verified
 * adapter and explicit feature-level handover.
 */
public final class PluginInventoryService {
    private final PluginManager pluginManager;
    private final ServicesManager servicesManager;

    public PluginInventoryService(PluginManager pluginManager, ServicesManager servicesManager) {
        this.pluginManager = Objects.requireNonNull(pluginManager, "pluginManager");
        this.servicesManager = Objects.requireNonNull(servicesManager, "servicesManager");
    }

    public List<PluginInventoryEntry> scan() {
        Map<String, List<String>> providedServices = discoverServices();
        return Arrays.stream(pluginManager.getPlugins())
                .filter(Objects::nonNull)
                .map(plugin -> inspect(plugin, providedServices))
                .sorted(Comparator.comparing(PluginInventoryEntry::name,
                        String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    private PluginInventoryEntry inspect(Plugin plugin, Map<String, List<String>> services) {
        String name = safe(plugin.getName(), "unknown-plugin");
        boolean enabled = false;
        try {
            enabled = plugin.isEnabled();
            var metadata = plugin.getPluginMeta();
            List<String> commands = metadata instanceof PluginDescriptionFile description
                    && description.getCommands() != null
                    ? new ArrayList<>(description.getCommands().keySet()) : List.of();
            List<String> permissions = metadata.getPermissions() == null
                    ? List.of() : metadata.getPermissions().stream()
                    .filter(Objects::nonNull).map(Permission::getName).toList();
            return new PluginInventoryEntry(
                    name,
                    metadata.getVersion(),
                    enabled,
                    metadata.getMainClass(),
                    safeList(metadata.getPluginDependencies()),
                    safeList(metadata.getPluginSoftDependencies()),
                    safeList(metadata.getLoadBeforePlugins()),
                    commands,
                    permissions,
                    services.getOrDefault(name.toLowerCase(java.util.Locale.ROOT), List.of()),
                    "");
        } catch (RuntimeException | LinkageError failure) {
            return new PluginInventoryEntry(name, "", enabled, "", List.of(), List.of(),
                    List.of(), List.of(), List.of(),
                    services.getOrDefault(name.toLowerCase(java.util.Locale.ROOT), List.of()),
                    failure.getClass().getSimpleName());
        }
    }

    private Map<String, List<String>> discoverServices() {
        Map<String, List<String>> result = new HashMap<>();
        try {
            for (Class<?> serviceType : servicesManager.getKnownServices()) {
                if (serviceType != null) collectService(serviceType, result);
            }
        } catch (RuntimeException | LinkageError ignored) {
            // Service metadata is optional; plugin metadata remains available.
        }
        Map<String, List<String>> immutable = new HashMap<>();
        result.forEach((plugin, names) -> immutable.put(plugin, names.stream().distinct().sorted().toList()));
        return Map.copyOf(immutable);
    }

    private <T> void collectService(Class<T> serviceType, Map<String, List<String>> result) {
        try {
            for (RegisteredServiceProvider<T> registration : servicesManager.getRegistrations(serviceType)) {
                Plugin provider = registration.getPlugin();
                if (provider == null) continue;
                String key = provider.getName().toLowerCase(java.util.Locale.ROOT);
                result.computeIfAbsent(key, ignored -> new ArrayList<>()).add(serviceType.getName());
            }
        } catch (RuntimeException | LinkageError ignored) {
            // A broken service provider must not hide other plugins from the inventory.
        }
    }

    private static List<String> safeList(List<String> values) {
        return values == null ? List.of() : values;
    }

    private static String safe(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value.trim();
    }
}
