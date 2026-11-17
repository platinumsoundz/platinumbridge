package com.platinum.core.ui;

import com.platinum.Platinum;
import com.platinum.config.ConfigReloadParticipant;
import org.bukkit.configuration.ConfigurationSection;
import com.platinum.core.profile.PlayerProfile;
import com.platinum.core.profile.InterfaceProfile;
import org.bukkit.Bukkit;
import org.bukkit.attribute.Attribute;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.NamespacedKey;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;
import org.bukkit.scoreboard.Criteria;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.scheduler.BukkitTask;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.Set;

/**
 * First-party HUD foundation. Platinum only attaches a scoreboard when the
 * player is still using the server main scoreboard; external scoreboards are
 * respected and the Platinum HUD is skipped for that player.
 */
public final class HudModule implements com.platinum.core.module.PlatinumModule, ConfigReloadParticipant, Listener {
    private final Map<UUID, Scoreboard> ownedBoards = new HashMap<>();
    private final Map<UUID, String> lastFrames = new HashMap<>();
    private Platinum plugin;
    private com.platinum.core.module.ModuleContext moduleContext;
    private BukkitTask refreshTask;
    private long refreshIntervalTicks = 20L;
    private boolean enabled;
    private NamespacedKey sidebarPreferenceKey;
    private NamespacedKey nameplatePreferenceKey;
    private NamespacedKey healthPreferenceKey;
    private NamespacedKey mobTrackerPreferenceKey;

    @Override public String id() { return "hud"; }

    @Override
    public java.util.List<String> dependencies() {
        return java.util.List.of("profiles", "economy", "skills", "ui");
    }

    @Override public java.util.List<com.platinum.core.module.FeatureRegistry.Definition> features() {
        return List.of(
                new com.platinum.core.module.FeatureRegistry.Definition(
                        "hud.core", "core.hud.enabled", List.of(), true),
                new com.platinum.core.module.FeatureRegistry.Definition(
                        "hud.sidebar", "core.hud.sidebar.enabled", List.of("hud.core"), true),
                new com.platinum.core.module.FeatureRegistry.Definition(
                        "hud.nameplates", "core.hud.nameplates.players", List.of("hud.core"), true),
                new com.platinum.core.module.FeatureRegistry.Definition(
                        "hud.player-health", "core.hud.health.players-below-name", List.of("hud.core"), true),
                new com.platinum.core.module.FeatureRegistry.Definition(
                        "hud.mob-tracker", "core.hud.mob-tracker.enabled", List.of("hud.core"), true),
                new com.platinum.core.module.FeatureRegistry.Definition(
                        "hud.boss-bars", "core.hud.boss-bars.enabled", List.of("hud.core"), true),
                new com.platinum.core.module.FeatureRegistry.Definition(
                        "hud.action-bars", "core.hud.action-bars.enabled", List.of("hud.core"), true),
                new com.platinum.core.module.FeatureRegistry.Definition(
                        "hud.titles", "core.hud.titles.enabled", List.of("hud.core"), true)
        );
    }

    @Override public String displayName() { return "Unified HUD and Player Nameplates"; }

    @Override
    public void enable(com.platinum.core.module.ModuleContext context) {
        if (context.storageScope().isTest()) {
            context.markBlocked("HUD, scoreboard, nameplate and player preference changes remain disabled in Test Mode until profile, vanilla player PDC and UI state are isolated.");
            return;
        }
        moduleContext = context;
        plugin = (Platinum) context.plugin();
        enabled = context.isFeatureEnabled("hud.core");
        sidebarPreferenceKey = new NamespacedKey(plugin, "hud_sidebar_enabled");
        nameplatePreferenceKey = new NamespacedKey(plugin, "hud_nameplates_enabled");
        healthPreferenceKey = new NamespacedKey(plugin, "hud_health_enabled");
        mobTrackerPreferenceKey = new NamespacedKey(plugin, "hud_mob_tracker_enabled");
        if (!enabled) return;
        context.registerListener(this);
        for (Player player : Bukkit.getOnlinePlayers()) attach(player);
        refreshIntervalTicks = effectiveRefreshInterval(
                plugin.getConfig().getLong("core.hud.update-interval-ticks", 20L));
        refreshTask = context.runTaskTimer(this::refreshAll, refreshIntervalTicks, refreshIntervalTicks);
    }

    @Override
    public String participantId() {
        return "hud-refresh";
    }

    @Override
    public boolean owns(String path) {
        return "core.hud.update-interval-ticks".equals(path);
    }

    @Override
    public PreparedChange prepare(ConfigurationSection current, ConfigurationSection candidate,
                                  Set<String> changedPaths) {
        if (!changedPaths.contains("core.hud.update-interval-ticks") || !enabled || moduleContext == null) {
            throw new IllegalStateException("HUD refresh interval cannot be prepared while the HUD module is unavailable.");
        }
        long previous = refreshIntervalTicks;
        long requested = effectiveRefreshInterval(candidate.getLong("core.hud.update-interval-ticks", 20L));
        return new PreparedChange() {
            private boolean applied;

            @Override
            public void apply() {
                if (requested != previous && !replaceRefreshInterval(requested)) {
                    throw new IllegalStateException("HUD refresh task could not be replaced.");
                }
                applied = true;
            }

            @Override
            public void rollback() {
                if (!applied) return;
                if (requested != previous && !replaceRefreshInterval(previous)) {
                    throw new IllegalStateException("HUD refresh task could not be restored.");
                }
                applied = false;
            }

            @Override
            public boolean verify() {
                return refreshIntervalTicks == requested && refreshTask != null && !refreshTask.isCancelled();
            }
        };
    }

    private static long effectiveRefreshInterval(long requested) {
        return Math.max(10L, Math.min(1_200L, requested));
    }

    private boolean replaceRefreshInterval(long interval) {
        if (!enabled || moduleContext == null) return false;
        final BukkitTask replacement;
        try {
            replacement = moduleContext.runTaskTimer(this::refreshAll, interval, interval);
        } catch (RuntimeException | LinkageError failure) {
            return false;
        }
        BukkitTask previous = refreshTask;
        refreshTask = replacement;
        refreshIntervalTicks = interval;
        if (previous != null) moduleContext.cancelTask(previous);
        return true;
    }

    @EventHandler public void onJoin(PlayerJoinEvent event) {
        if (enabled && moduleContext != null) moduleContext.runTaskLater(() -> attach(event.getPlayer()), 0L);
    }

    @EventHandler public void onQuit(PlayerQuitEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        String teamName = "pl_" + id.toString().replace("-", "").substring(0, 12);
        for (Scoreboard board : ownedBoards.values()) {
            Team team = board.getTeam(teamName);
            if (team != null) team.unregister();
        }
        ownedBoards.remove(id);
        lastFrames.remove(id);
    }

    public boolean isEnabled() { return enabled; }

    public boolean isConfigReloadAvailable() {
        return enabled && moduleContext != null && refreshTask != null && !refreshTask.isCancelled();
    }

    private boolean featureEnabled(String featureId) {
        return plugin != null && plugin.getModuleRegistry() != null
                && plugin.getModuleRegistry().isFeatureEnabled(featureId);
    }

    public boolean sidebarEnabled(Player player) {
        if (!featureEnabled("hud.sidebar")) return false;
        Byte value = player.getPersistentDataContainer().get(sidebarPreferenceKey, PersistentDataType.BYTE);
        return value == null ? plugin.getConfig().getBoolean("core.hud.sidebar.enabled", true)
                && interfaceDefault(player, InterfaceProfile::sidebarDefault) : value == (byte) 1;
    }

    public boolean nameplatesEnabled(Player player) {
        if (!featureEnabled("hud.nameplates")) return false;
        Byte value = player.getPersistentDataContainer().get(nameplatePreferenceKey, PersistentDataType.BYTE);
        return value == null ? plugin.getConfig().getBoolean("core.hud.nameplates.players", true)
                && interfaceDefault(player, InterfaceProfile::nameplatesDefault) : value == (byte) 1;
    }

    public boolean healthEnabled(Player player) {
        if (!featureEnabled("hud.player-health")) return false;
        Byte value = player.getPersistentDataContainer().get(healthPreferenceKey, PersistentDataType.BYTE);
        return value == null ? plugin.getConfig().getBoolean("core.hud.health.players-below-name", true)
                && interfaceDefault(player, InterfaceProfile::healthDefault) : value == (byte) 1;
    }

    public boolean mobTrackerEnabled(Player player) {
        if (!featureEnabled("hud.mob-tracker")) return false;
        Byte value = player.getPersistentDataContainer().get(mobTrackerPreferenceKey, PersistentDataType.BYTE);
        return value == null ? plugin.getConfig().getBoolean("core.hud.mob-tracker.enabled", true)
                && interfaceDefault(player, InterfaceProfile::mobTrackerDefault) : value == (byte) 1;
    }

    private boolean interfaceDefault(Player player, java.util.function.Predicate<InterfaceProfile> setting) {
        try {
            return plugin.getPlayerProfileModule().profiles().get(player.getUniqueId())
                    .map(PlayerProfile::interfaceProfile).map(setting::test).orElse(true);
        } catch (RuntimeException unavailable) {
            return true;
        }
    }

    public boolean toggleMobTracker(Player player) {
        if (!featureEnabled("hud.mob-tracker")) return false;
        boolean next = !mobTrackerEnabled(player);
        player.getPersistentDataContainer().set(mobTrackerPreferenceKey, PersistentDataType.BYTE, (byte) (next ? 1 : 0));
        if (!next) removeOwnedBossBar(player, "mob-tracker");
        return next;
    }

    public boolean toggleHealth(Player player) {
        if (!featureEnabled("hud.player-health")) return false;
        boolean next = !healthEnabled(player);
        player.getPersistentDataContainer().set(healthPreferenceKey, PersistentDataType.BYTE, (byte) (next ? 1 : 0));
        refresh(player);
        return next;
    }

    public boolean toggleSidebar(Player player) {
        if (!featureEnabled("hud.sidebar")) return false;
        boolean next = !sidebarEnabled(player);
        player.getPersistentDataContainer().set(sidebarPreferenceKey, PersistentDataType.BYTE, (byte) (next ? 1 : 0));
        lastFrames.remove(player.getUniqueId());
        refresh(player);
        return next;
    }

    public boolean toggleNameplates(Player player) {
        if (!featureEnabled("hud.nameplates")) return false;
        boolean next = !nameplatesEnabled(player);
        player.getPersistentDataContainer().set(nameplatePreferenceKey, PersistentDataType.BYTE, (byte) (next ? 1 : 0));
        Scoreboard board = ownedBoards.get(player.getUniqueId());
        if (board != null) {
            if (!next) {
                for (Team team : board.getTeams()) {
                    if (team.getName().startsWith("pl_")) {
                        for (String entry : team.getEntries()) team.removeEntry(entry);
                    }
                }
            } else {
                for (Player target : Bukkit.getOnlinePlayers()) updateNameplate(target, board);
            }
        }
        return next;
    }

    /**
     * Compatibility adapter. Transient displays are arbitrated by UIService;
     * HudModule no longer owns a second boss-bar registry.
     */
    public boolean showOwnedBossBar(Player player, String ownerId, String title,
                                    BarColor color, BarStyle style, double progress) {
        if (!enabled || !featureEnabled("hud.boss-bars")
                || !plugin.getConfig().getBoolean("core.hud.boss-bars.enabled", true)
                || player == null || !player.isOnline() || ownerId == null
                || !ownerId.matches("[a-z0-9][a-z0-9_-]{0,31}")
                || title == null || color == null || style == null
                || !Double.isFinite(progress)) return false;
        return plugin.getUiModule().service().bossBarOwned(
                player, ownerId, title, progress, color, style, 15, 40L);
    }

    /**
     * Compatibility adapter for callers migrating to the canonical action-bar
     * owner queue. Existing priority and bounded lease semantics are retained.
     */
    public boolean showOwnedActionBar(Player player, String ownerId, String message,
                                      int priority, long durationTicks) {
        if (!enabled || !featureEnabled("hud.action-bars")
                || !plugin.getConfig().getBoolean("core.hud.action-bars.enabled", true)
                || player == null || !player.isOnline() || ownerId == null || message == null
                || !ownerId.matches("[a-z0-9][a-z0-9_-]{0,31}")
                || priority < 0 || priority > 100 || durationTicks < 1L) return false;
        return plugin.getUiModule().service().actionBarOwned(
                player, ownerId, message, priority, Math.min(100L, durationTicks));
    }

    public void removeOwnedActionBar(Player player, String ownerId) {
        if (player == null || ownerId == null) return;
        plugin.getUiModule().service().clearOwned(player, UIChannel.ACTION_BAR, ownerId);
    }

    public void removeOwnedActionBars(String ownerId) {
        if (ownerId == null) return;
        plugin.getUiModule().service().clearOwned(UIChannel.ACTION_BAR, ownerId);
    }

    public void removeOwnedBossBar(Player player, String ownerId) {
        if (player == null || ownerId == null) return;
        plugin.getUiModule().service().clearOwned(player, UIChannel.BOSS_BAR, ownerId);
    }

    public void removeOwnedBossBars(String ownerId) {
        if (ownerId == null) return;
        plugin.getUiModule().service().clearOwned(UIChannel.BOSS_BAR, ownerId);
    }

    private void attach(Player player) {
        if (!enabled || !player.isOnline()
                || (!sidebarEnabled(player) && !nameplatesEnabled(player) && !healthEnabled(player))) return;
        var manager = Bukkit.getScoreboardManager();
        if (manager == null || player.getScoreboard() != manager.getMainScoreboard()) return;
        Scoreboard mainBoard = manager.getMainScoreboard();
        if (!mainBoard.getObjectives().isEmpty() || !mainBoard.getTeams().isEmpty()) return;
        Scoreboard board = manager.getNewScoreboard();
        ownedBoards.put(player.getUniqueId(), board);
        player.setScoreboard(board);
        if (sidebarEnabled(player)) {
            Objective objective = board.registerNewObjective("platinum_hud", Criteria.DUMMY,
                    Component.text("PLATINUM", NamedTextColor.DARK_PURPLE).decorate(TextDecoration.BOLD));
            objective.setDisplaySlot(DisplaySlot.SIDEBAR);
        }
        refreshHealthObjective(board, player);
        refresh(player);
    }

    private void refreshAll() {
        if (!enabled) return;
        for (Player player : Bukkit.getOnlinePlayers()) {
            Scoreboard current = ownedBoards.get(player.getUniqueId());
            if (current != null && player.getScoreboard() != current) {
                ownedBoards.remove(player.getUniqueId());
                lastFrames.remove(player.getUniqueId());
            }
            if (!ownedBoards.containsKey(player.getUniqueId())) attach(player);
            refresh(player);
        }
    }

    private void refresh(Player player) {
        Scoreboard board = ownedBoards.get(player.getUniqueId());
        if (board == null || player.getScoreboard() != board) return;
        refreshHealthObjective(board, player);
        if (nameplatesEnabled(player)) {
            for (Player target : Bukkit.getOnlinePlayers()) updateNameplate(target, board);
        }
        if (!sidebarEnabled(player)) {
            Objective existing = board.getObjective("platinum_hud");
            if (existing != null) existing.unregister();
            lastFrames.remove(player.getUniqueId());
            return;
        }
        Objective objective = board.getObjective("platinum_hud");
        if (objective == null) {
            objective = board.registerNewObjective("platinum_hud", Criteria.DUMMY,
                    Component.text("PLATINUM", NamedTextColor.DARK_PURPLE).decorate(TextDecoration.BOLD));
            objective.setDisplaySlot(DisplaySlot.SIDEBAR);
            lastFrames.remove(player.getUniqueId());
        }

        PlayerProfile profile = null;
        try {
            profile = plugin.getPlayerProfileModule().profiles().get(player.getUniqueId()).orElse(null);
        } catch (RuntimeException ignored) { }
        int level = profile == null ? 1 : profile.level();
        long xp = profile == null ? 0L : profile.experience();
        BigDecimal balance;
        try { balance = plugin.getEconomyModule().service().balance(player.getUniqueId()); }
        catch (RuntimeException ignored) { balance = BigDecimal.ZERO; }
        if (balance == null) balance = BigDecimal.ZERO;

        List<String> lines = new ArrayList<>();
        // These two custom survival resources stay fixed above the rotating
        // information. Health and hunger remain in Minecraft's native HUD.
        var survival = plugin.getSurvivalModule();
        if (plugin.getConfig().getBoolean("core.hud.sidebar.show-survival", true)) {
            if (survivalResourceVisible(survival != null,
                    survival != null && survival.isFeatureEnabled("thirst"))) {
                lines.add(renderResourceBar("♦", "THIRST",
                        statValue(profile, "survival.thirst", 100.0D), NamedTextColor.AQUA));
            }
            if (survivalResourceVisible(survival != null,
                    survival != null && survival.isFeatureEnabled("stamina"))) {
                lines.add(renderResourceBar("✦", "STAMINA",
                        survival.staminaPercent(profile), NamedTextColor.GREEN));
            }
            if (survivalResourceVisible(survival != null,
                    survival != null && survival.isFeatureEnabled("temperature"))) {
                double temperature = statValue(profile, "survival.temperature", 37.0D);
                double coldThreshold = plugin.getConfig().getDouble(
                        "core.survival.temperature.hypothermia-threshold", 35.0D);
                double hotThreshold = plugin.getConfig().getDouble(
                        "core.survival.temperature.heatstroke-threshold", 39.0D);
                lines.add(renderTemperatureBar(temperature, coldThreshold, hotThreshold));
            }
        }
        lines.add(legacy(NamedTextColor.DARK_GRAY, "----------------"));
        int rotateSeconds = Math.max(5, Math.min(300,
                plugin.getConfig().getInt("core.hud.sidebar.rotate-seconds", 10)));
        int panel = (int) ((System.currentTimeMillis() / 1_000L / rotateSeconds) % 3L);
        lines.add(legacy(NamedTextColor.DARK_AQUA,
                panel == 0 ? "PLAYER" : panel == 1 ? "CHARACTER" : "SURVIVAL"));
        if (panel == 0) {
            if (plugin.getConfig().getBoolean("core.hud.sidebar.show-level", true)) {
                lines.add(legacy(NamedTextColor.GRAY, "Level: ") + legacy(NamedTextColor.WHITE, Integer.toString(level)));
                lines.add(legacy(NamedTextColor.GRAY, "XP: ") + legacy(NamedTextColor.WHITE, Long.toString(xp)));
            }
            if (plugin.getConfig().getBoolean("core.hud.sidebar.show-balance", true)) {
                lines.add(legacy(NamedTextColor.GRAY, "Cash: ") + legacy(NamedTextColor.GREEN, balance.toPlainString()));
            }
        } else if (panel == 1) {
            if (profile != null) {
                String activeJob = "";
                int jobLevel = 1;
                try {
                    var professions = plugin.getProfessionModule();
                    if (professions != null && professions.enabled()) {
                        activeJob = professions.service().activeJob(profile);
                        if (!activeJob.isBlank()) jobLevel = professions.service().snapshot(profile, activeJob).level();
                    }
                } catch (RuntimeException ignored) { }
                String jobLabel = activeJob.isBlank() ? "None"
                        : activeJob.substring(0, 1).toUpperCase(java.util.Locale.ROOT) + activeJob.substring(1)
                        + " Lv" + jobLevel;
                lines.add(legacy(NamedTextColor.GRAY, "Profession: ") + legacy(NamedTextColor.WHITE, jobLabel));
                lines.add(legacy(NamedTextColor.GRAY, "Mining: ") + legacy(NamedTextColor.WHITE, Integer.toString(skillLevel(profile, "mining"))));
                lines.add(legacy(NamedTextColor.GRAY, "Fighting: ") + legacy(NamedTextColor.WHITE, Integer.toString(skillLevel(profile, "fighting"))));
                lines.add(legacy(NamedTextColor.GRAY, "Defence: ") + legacy(NamedTextColor.WHITE, Integer.toString(skillLevel(profile, "defense"))));
                lines.add(legacy(NamedTextColor.GRAY, "Agility: ") + legacy(NamedTextColor.WHITE, Integer.toString(skillLevel(profile, "agility"))));
            }
        } else {
            if (plugin.getConfig().getBoolean("core.hud.sidebar.show-survival", true)) {
                lines.add(legacy(NamedTextColor.GRAY, "Agility: ") + legacy(NamedTextColor.WHITE, Integer.toString(skillLevel(profile, "agility"))));
                if (survival != null && profile != null) {
                    int conditions = 0;
                    if (survival.isFeatureEnabled("injuries")) {
                        for (String key : List.of("survival.bleeding", "survival.fracture", "survival.infection",
                                "survival.broken_arm", "survival.sprain", "survival.concussion")) {
                            if (profile.statistic(key) > 0.0D) conditions++;
                        }
                    }
                    if (survival.isFeatureEnabled("food-illness")
                            && profile.statistic("survival.food_poisoning") > 0.0D) conditions++;
                    if (conditions > 0) lines.add(legacy(NamedTextColor.GRAY, "Conditions: ") + legacy(NamedTextColor.RED, Integer.toString(conditions)));
                }
            }
        }
        lines.add(legacy(NamedTextColor.DARK_PURPLE, "Platinum Survival"));
        String frame = String.join("|", lines);
        if (frame.equals(lastFrames.get(player.getUniqueId()))) return;
        lastFrames.put(player.getUniqueId(), frame);
        for (String entry : objective.getScoreboard().getEntries()) objective.getScoreboard().resetScores(entry);
        int score = lines.size();
        for (String line : lines) objective.getScore(line).setScore(score--);
    }

    private void refreshHealthObjective(Scoreboard board, Player viewer) {
        Objective objective = board.getObjective("pl_hp");
        boolean show = enabled && plugin.getConfig().getBoolean("core.hud.health.players-below-name", true)
                && healthEnabled(viewer);
        if (!show) {
            if (objective != null) objective.unregister();
            return;
        }
        if (objective == null) {
            objective = board.registerNewObjective("pl_hp", Criteria.HEALTH,
                    Component.text("❤", NamedTextColor.RED), org.bukkit.scoreboard.RenderType.HEARTS);
            objective.setDisplaySlot(DisplaySlot.BELOW_NAME);
        } else if (objective.getDisplaySlot() != DisplaySlot.BELOW_NAME) {
            objective.setDisplaySlot(DisplaySlot.BELOW_NAME);
        }
    }

    private static String legacy(NamedTextColor color, String value) {
        String text = value.isEmpty() ? " " : value;
        String serialized = LegacyComponentSerializer.legacySection().serialize(Component.text(text, color));
        return value.isEmpty() ? serialized.substring(0, serialized.length() - 1) : serialized;
    }

    private static double maxHealth(Player player) {
        var attribute = player.getAttribute(Attribute.MAX_HEALTH);
        return attribute == null ? 20.0D : attribute.getValue();
    }

    private String formatHealth(double health) {
        return String.format(java.util.Locale.ROOT, "%.1f", Math.max(0.0D, health));
    }

    private NamedTextColor healthColour(double health, double maximum) {
        double ratio = maximum <= 0.0D ? 0.0D : health / maximum;
        return ratio > 0.6D ? NamedTextColor.GREEN : ratio > 0.3D ? NamedTextColor.YELLOW : NamedTextColor.RED;
    }

    private void updateNameplate(Player player, Scoreboard board) {
        String teamName = "pl_" + player.getUniqueId().toString().replace("-", "").substring(0, 12);
        Team team = board.getTeam(teamName);
        if (team == null) team = board.registerNewTeam(teamName);
        Component prefix = Component.text("[Lv" + profileLevel(player) + "] ", NamedTextColor.GOLD);
        if (!prefix.equals(team.prefix())) team.prefix(prefix);
        if (!team.hasEntry(player.getName())) team.addEntry(player.getName());
    }

    private int profileLevel(Player player) {
        try {
            return plugin.getPlayerProfileModule().profiles().get(player.getUniqueId())
                    .map(PlayerProfile::level).orElse(1);
        } catch (RuntimeException ignored) { return 1; }
    }

    private int skillLevel(PlayerProfile profile, String skill) {
        if (profile == null) return 1;
        try { return plugin.getSkillProgressionModule().service().snapshot(profile, skill).level(); }
        catch (RuntimeException ignored) { return 1; }
    }

    static boolean survivalResourceVisible(boolean survivalModuleAvailable, boolean featureEnabled) {
        return survivalModuleAvailable && featureEnabled;
    }

    static int resourceBarSegments(double rawValue) {
        double value = Double.isFinite(rawValue) ? Math.max(0.0D, Math.min(100.0D, rawValue)) : 0.0D;
        return (int) Math.round(value / 10.0D);
    }

    static NamedTextColor resourceBarColor(double rawValue, NamedTextColor healthyColor) {
        double value = Double.isFinite(rawValue) ? Math.max(0.0D, Math.min(100.0D, rawValue)) : 0.0D;
        return value <= 20.0D ? NamedTextColor.RED
                : value <= 50.0D ? NamedTextColor.YELLOW : healthyColor;
    }

    static String renderResourceBar(String icon, String label, double value, NamedTextColor healthyColor) {
        int filled = resourceBarSegments(value);
        StringBuilder active = new StringBuilder();
        StringBuilder empty = new StringBuilder();
        for (int i = 0; i < 10; i++) {
            if (i < filled) active.append('■');
            else empty.append('□');
        }
        NamedTextColor statusColor = resourceBarColor(value, healthyColor);
        String warning = Double.isFinite(value) && value <= 20.0D
                ? legacy(NamedTextColor.RED, " !") : "";
        return legacy(healthyColor, icon + " " + label + " ")
                + legacy(statusColor, active.toString())
                + legacy(NamedTextColor.DARK_GRAY, empty.toString())
                + warning;
    }

    static double temperatureBarPercent(double rawTemperature) {
        double temperature = Double.isFinite(rawTemperature)
                ? Math.max(20.0D, Math.min(50.0D, rawTemperature)) : 37.0D;
        return (temperature - 20.0D) / 30.0D * 100.0D;
    }

    static NamedTextColor temperatureBarColor(double temperature, double coldThreshold, double hotThreshold) {
        if (!Double.isFinite(temperature)) return NamedTextColor.YELLOW;
        if (temperature <= coldThreshold || temperature >= hotThreshold) return NamedTextColor.RED;
        if (temperature <= coldThreshold + 1.0D || temperature >= hotThreshold - 1.0D) {
            return NamedTextColor.YELLOW;
        }
        return NamedTextColor.GREEN;
    }

    static String renderTemperatureBar(double temperature, double coldThreshold, double hotThreshold) {
        double safeTemperature = Double.isFinite(temperature) ? temperature : 37.0D;
        int filled = resourceBarSegments(temperatureBarPercent(safeTemperature));
        StringBuilder active = new StringBuilder();
        StringBuilder empty = new StringBuilder();
        for (int i = 0; i < 10; i++) {
            if (i < filled) active.append('■');
            else empty.append('□');
        }
        NamedTextColor color = temperatureBarColor(safeTemperature, coldThreshold, hotThreshold);
        String warning = color == NamedTextColor.RED ? legacy(NamedTextColor.RED, " !") : "";
        return legacy(color, "♨ TEMP " + String.format(java.util.Locale.ROOT, "%.1f°C ", safeTemperature))
                + legacy(color, active.toString()) + legacy(NamedTextColor.DARK_GRAY, empty.toString()) + warning;
    }

    private double statValue(PlayerProfile profile, String key, double fallback) {
        if (profile == null) return fallback;
        double value = profile.statistic(key);
        return Double.isFinite(value) ? Math.max(0.0D, Math.min(100.0D, value)) : fallback;
    }

    @Override
    public void disable() {
        if (plugin == null) return;
        var manager = Bukkit.getScoreboardManager();
        for (Map.Entry<UUID, Scoreboard> entry : ownedBoards.entrySet()) {
            Player player = Bukkit.getPlayer(entry.getKey());
            if (player != null && player.getScoreboard() == entry.getValue() && manager != null) {
                player.setScoreboard(manager.getMainScoreboard());
            }
        }
        ownedBoards.clear();
        lastFrames.clear();
    }
}
