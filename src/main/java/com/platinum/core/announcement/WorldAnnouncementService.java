package com.platinum.core.announcement;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Locale;
import java.util.Objects;

/** Shared, configurable announcement gateway. No world or economy state is changed. */
public final class WorldAnnouncementService {
    public enum Importance {
        LOW, NORMAL, HIGH, CRITICAL
    }

    private final JavaPlugin plugin;
    private final AnnouncementRules rules = new AnnouncementRules();

    public WorldAnnouncementService(JavaPlugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
    }

    public boolean announceWorld(String category, String eventKey, Importance importance,
                                 String message, World world) {
        if (world == null) return false;
        return announce(category, eventKey, importance, message, world);
    }

    public boolean announceGlobal(String category, String eventKey, Importance importance,
                                  String message) {
        return announce(category, eventKey, importance, message, null);
    }

    public boolean isConfiguredRareDrop(Material material) {
        return material != null && plugin.getConfig().getStringList(
                "core.announcements.categories.rare-drops.materials").stream()
                .anyMatch(value -> value != null && value.trim().equalsIgnoreCase(material.name()));
    }

    public void clearCooldowns() {
        rules.clear();
    }

    private boolean announce(String category, String eventKey, Importance importance,
                             String message, World world) {
        if (category == null || !category.matches("[a-z0-9-]{1,32}")
                || eventKey == null || !eventKey.matches("[a-z0-9._:-]{1,96}")
                || importance == null || message == null || message.isBlank() || message.length() > 512) {
            return false;
        }
        var config = plugin.getConfig();
        if (!config.getBoolean("core.announcements.enabled", false)
                || !config.getBoolean("core.announcements.categories." + category + ".enabled", true)) {
            return false;
        }

        Importance minimum = parseImportance(config.getString(
                "core.announcements.minimum-importance", "NORMAL"));
        if (importance.ordinal() < minimum.ordinal()) return false;

        String audienceKey = world == null ? "global" : world.getUID().toString();
        String cooldownPath = "core.announcements.categories." + category + ".cooldown-seconds";
        long seconds = config.getLong(cooldownPath, defaultCooldownSeconds(category));
        if (seconds < 0L || seconds > 86_400L) seconds = defaultCooldownSeconds(category);
        long cooldownMillis = seconds * 1_000L;

        Iterable<? extends Player> audience = world == null
                ? Bukkit.getOnlinePlayers() : world.getPlayers();
        if (!audience.iterator().hasNext()) return false;

        String key = category + ":" + audienceKey + ":" + eventKey.toLowerCase(Locale.ROOT);
        if (!rules.allow(key, System.currentTimeMillis(), cooldownMillis)) return false;

        String prefix = switch (importance) {
            case LOW -> "§8[Platinum] §7";
            case NORMAL -> "§6[Platinum] §f";
            case HIGH -> "§e[Platinum Alert] §f";
            case CRITICAL -> "§4[PLATINUM ALERT] §c";
        };
        Component component = LegacyComponentSerializer.legacySection().deserialize(prefix + message);
        for (Player player : audience) {
            if (player != null && player.isOnline()) player.sendMessage(component);
        }
        return true;
    }

    private static Importance parseImportance(String raw) {
        if (raw == null) return Importance.NORMAL;
        try {
            return Importance.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException invalid) {
            return Importance.NORMAL;
        }
    }

    private static long defaultCooldownSeconds(String category) {
        return switch (category) {
            case "boss-defeats", "elite-defeats", "community" -> 30L;
            case "rare-drops" -> 60L;
            case "important-drops", "supply-drops", "world-events" -> 120L;
            case "weather" -> 300L;
            default -> 60L;
        };
    }
}
