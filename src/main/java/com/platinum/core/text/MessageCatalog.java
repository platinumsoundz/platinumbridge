package com.platinum.core.text;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import net.kyori.adventure.text.Component;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.logging.Logger;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Small first-party locale catalogue with an English fallback.
 *
 * Translation files are local, bounded YAML data. Missing or invalid locale
 * files never prevent the UI module from starting.
 */
public final class MessageCatalog {
    private static final long MAX_FILE_BYTES = 1024L * 1024L;
    private static final int MAX_MESSAGES = 1024;
    private static final int MAX_LOCALE_FILES = 32;
    private static final Pattern KEY = Pattern.compile("[a-z0-9][a-z0-9_.-]{0,127}");
    private static final Pattern LOCALE = Pattern.compile("[a-z]{2}(?:_[a-z]{2})?");
    private static final Map<String, String> DEFAULTS = Map.ofEntries(
            Map.entry("menu.tabs.player", "Player"),
            Map.entry("menu.tabs.progression", "Progress"),
            Map.entry("menu.tabs.world", "World"),
            Map.entry("menu.tabs.community", "Community"),
            Map.entry("menu.tabs.economy", "Economy"),
            Map.entry("menu.tabs.settings", "Settings"),
            Map.entry("menu.tabs.admin", "Admin"),
            Map.entry("menu.category.current", "Current category"),
            Map.entry("menu.category.switch_to", "Switch to {category}"),
            Map.entry("menu.close.title", "Close Menu"),
            Map.entry("menu.close.description", "Close the Platinum menu."),
            Map.entry("onboarding.profile.title", "Review your profile"),
            Map.entry("onboarding.profile.description", "Check your profile and privacy preferences."),
            Map.entry("onboarding.controls.title", "Explore your controls"),
            Map.entry("onboarding.controls.description", "Learn the menu and available player controls."),
            Map.entry("onboarding.world.title", "Explore the world"),
            Map.entry("onboarding.world.description", "Find the atlas, spawn hub and safe places."),
            Map.entry("onboarding.community.title", "Meet the community"),
            Map.entry("onboarding.community.description", "Review friends, parties, guilds and player safety."),
            Map.entry("onboarding.progression.title", "Understand progression"),
            Map.entry("onboarding.progression.description", "Review skills, professions and progression."),
            Map.entry("onboarding.safety.title", "Review safety and recovery"),
            Map.entry("onboarding.safety.description", "Learn about claims, reports and permanent tombstones.")
    );

    private final Path directory;
    private final Logger logger;
    private volatile Map<String, Map<String, String>> catalogues = Map.of("en_us", DEFAULTS);

    public MessageCatalog(JavaPlugin plugin) {
        Objects.requireNonNull(plugin, "plugin");
        directory = plugin.getDataFolder().toPath().resolve("messages");
        logger = plugin.getLogger();
        reload(plugin);
    }

    /** Reloads local translations; the bundled English strings always remain available. */
    public synchronized void reload(JavaPlugin plugin) {
        try {
            ensureSafeDirectory();
            Path english = directory.resolve("en_us.yml");
            if (!Files.exists(english, LinkOption.NOFOLLOW_LINKS)) {
                try (InputStream bundled = plugin.getResource("messages/en_us.yml")) {
                    if (bundled != null) Files.copy(bundled, english);
                }
            }

            Map<String, Map<String, String>> loaded = new TreeMap<>();
            loaded.put("en_us", DEFAULTS);
            try (Stream<Path> files = Files.list(directory)) {
                for (Path file : files.filter(candidate -> candidate.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".yml"))
                        .sorted().limit(MAX_LOCALE_FILES).toList()) {
                    String filename = file.getFileName().toString().toLowerCase(Locale.ROOT);
                    if (!filename.endsWith(".yml")) continue;
                    String locale = filename.substring(0, filename.length() - 4);
                    if (!LOCALE.matcher(locale).matches()) continue;
                    try {
                        if (Files.isSymbolicLink(file)
                                || !Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)
                                || Files.size(file) > MAX_FILE_BYTES) {
                            logger.warning("[UI] Ignored unsafe or oversized message catalogue: " + filename);
                            continue;
                        }
                        Map<String, String> messages = readMessages(file);
                        if (!messages.isEmpty()) loaded.put(locale, Map.copyOf(messages));
                    } catch (IOException invalidLocale) {
                        logger.warning("[UI] Ignored invalid message catalogue " + filename + ": "
                                + invalidLocale.getClass().getSimpleName());
                    }
                }
            }
            catalogues = Map.copyOf(loaded);
        } catch (IOException | RuntimeException failure) {
            logger.warning("[UI] Message catalogues could not be loaded; using built-in English fallback: "
                    + failure.getClass().getSimpleName());
            catalogues = Map.of("en_us", DEFAULTS);
        }
    }

    public String text(Player player, String key) {
        return text(player, key, Map.of());
    }

    public String text(Player player, String key, Map<String, String> placeholders) {
        if (key == null || !KEY.matcher(key).matches()) return "";
        String locale = normalizeLocale(player == null ? null : player.locale().toString().replace('-', '_'));
        Map<String, String> selected = catalogues.getOrDefault(locale, Map.of());
        String template = selected.get(key);
        if (template == null && locale.contains("_")) {
            template = catalogues.getOrDefault(locale.substring(0, 2), Map.of()).get(key);
        }
        if (template == null) template = catalogues.getOrDefault("en_us", DEFAULTS).get(key);
        if (template == null) template = DEFAULTS.getOrDefault(key, key);
        return interpolate(template, placeholders);
    }

    public Component component(Player player, String key) {
        return Component.text(text(player, key));
    }

    public Set<String> availableLocales() {
        return catalogues.keySet();
    }

    static String normalizeLocale(String raw) {
        if (raw == null || raw.isBlank()) return "en_us";
        String normalized = raw.trim().toLowerCase(Locale.ROOT).replace('-', '_');
        return LOCALE.matcher(normalized).matches() ? normalized : "en_us";
    }

    static String interpolate(String template, Map<String, String> placeholders) {
        String result = Objects.requireNonNullElse(template, "");
        if (placeholders == null || placeholders.isEmpty()) return result;
        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            String key = entry.getKey();
            if (key == null || !key.matches("[a-zA-Z0-9_]{1,32}")) continue;
            String value = Objects.requireNonNullElse(entry.getValue(), "");
            if (value.length() > 256) value = value.substring(0, 256);
            result = result.replace("{" + key + "}", value);
        }
        return result;
    }

    private Map<String, String> readMessages(Path file) throws IOException {
        if (Files.size(file) > MAX_FILE_BYTES) throw new IOException("Message catalogue exceeds 1 MiB.");
        YamlConfiguration yaml = new YamlConfiguration();
        try {
            yaml.load(file.toFile());
        } catch (InvalidConfigurationException invalid) {
            throw new IOException("Invalid message catalogue YAML: " + file.getFileName(), invalid);
        }
        ConfigurationSection section = yaml.getConfigurationSection("messages");
        if (section == null) throw new IOException("Message catalogue has no messages section.");
        Map<String, String> values = new LinkedHashMap<>();
        for (String key : section.getKeys(true)) {
            if (section.isConfigurationSection(key)) continue;
            Object raw = section.get(key);
            if (!(raw instanceof String value) || !KEY.matcher(key).matches()
                    || value.length() > 512) continue;
            values.put(key, value);
            if (values.size() >= MAX_MESSAGES) break;
        }
        return values;
    }

    private void ensureSafeDirectory() throws IOException {
        Path current = directory.toAbsolutePath().normalize();
        for (Path path = current; path != null; path = path.getParent()) {
            if (Files.isSymbolicLink(path)) throw new IOException("Message directory contains a symbolic link.");
            if (Files.exists(path, LinkOption.NOFOLLOW_LINKS)
                    && !Files.isDirectory(path, LinkOption.NOFOLLOW_LINKS)) {
                throw new IOException("Message directory path is not a directory.");
            }
        }
        Files.createDirectories(directory);
        if (Files.isSymbolicLink(directory)) throw new IOException("Message directory became a symbolic link.");
    }
}
