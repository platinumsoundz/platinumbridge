package com.platinum.core.ui;

import com.platinum.Platinum;
import com.platinum.core.profile.PlayerProfile;
import org.bukkit.Bukkit;
import org.bukkit.attribute.Attribute;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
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

/**
 * First-party HUD foundation. Platinum only attaches a scoreboard when the
 * player is still using the server main scoreboard; external scoreboards are
 * respected and the Platinum HUD is skipped for that player.
 */
public final class HudModule implements com.platinum.core.module.PlatinumModule, Listener {
    private final Map<UUID, Scoreboard> ownedBoards = new HashMap<>();
    private final Map<UUID, String> lastFrames = new HashMap<>();
    private final Map<UUID, Map<String, BossBar>> ownedBossBars = new HashMap<>();
    private final Map<UUID, ActionBarClaim> actionBarClaims = new HashMap<>();
    private Platinum plugin;
    private BukkitTask refreshTask;
    private boolean enabled;
    private NamespacedKey sidebarPreferenceKey;
    private NamespacedKey nameplatePreferenceKey;
    private NamespacedKey healthPreferenceKey;
    private NamespacedKey mobTrackerPreferenceKey;

    private record ActionBarClaim(String ownerId, int priority, long expiresAtMillis) { }

    @Override public String id() { return "hud"; }

    @Override
    public java.util.List<String> dependencies() {
        return java.util.List.of("profiles", "economy", "skills");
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
                        "hud.action-bars", "core.hud.action-bars.enabled", List.of("hud.core"), true)
        );
    }

    @Override public String displayName() { return "Unified HUD and Player Nameplates"; }

    @Override
    public void enable(com.platinum.core.module.ModuleContext context) {
        plugin = (Platinum) context.plugin();
        enabled = context.isFeatureEnabled("hud.core");
        sidebarPreferenceKey = new NamespacedKey(plugin, "hud_sidebar_enabled");
        nameplatePreferenceKey = new NamespacedKey(plugin, "hud_nameplates_enabled");
        healthPreferenceKey = new NamespacedKey(plugin, "hud_health_enabled");
        mobTrackerPreferenceKey = new NamespacedKey(plugin, "hud_mob_tracker_enabled");
        if (!enabled) return;
        context.registerListener(this);
        for (Player player : Bukkit.getOnlinePlayers()) attach(player);
        long interval = Math.max(10L, plugin.getConfig().getLong("core.hud.update-interval-ticks", 20L));
        refreshTask = context.runTaskTimer(this::refreshAll, interval, interval);
    }

    @EventHandler public void onJoin(PlayerJoinEvent event) {
        if (enabled) Bukkit.getScheduler().runTask(plugin, () -> attach(event.getPlayer()));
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
        removeAllBossBars(event.getPlayer());
        actionBarClaims.remove(id);
    }

    public boolean isEnabled() { return enabled; }

    private boolean featureEnabled(String featureId) {
        return plugin != null && plugin.getModuleRegistry() != null
                && plugin.getModuleRegistry().isFeatureEnabled(featureId);
    }

    public boolean sidebarEnabled(Player player) {
        if (!featureEnabled("hud.sidebar")) return false;
        Byte value = player.getPersistentDataContainer().get(sidebarPreferenceKey, PersistentDataType.BYTE);
        return value == null ? plugin.getConfig().getBoolean("core.hud.sidebar.enabled", true) : value == (byte) 1;
    }

    public boolean nameplatesEnabled(Player player) {
        if (!featureEnabled("hud.nameplates")) return false;
        Byte value = player.getPersistentDataContainer().get(nameplatePreferenceKey, PersistentDataType.BYTE);
        return value == null ? plugin.getConfig().getBoolean("core.hud.nameplates.players", true) : value == (byte) 1;
    }

    public boolean healthEnabled(Player player) {
        if (!featureEnabled("hud.player-health")) return false;
        Byte value = player.getPersistentDataContainer().get(healthPreferenceKey, PersistentDataType.BYTE);
        return value == null ? plugin.getConfig().getBoolean("core.hud.health.players-below-name", true) : value == (byte) 1;
    }

    public boolean mobTrackerEnabled(Player player) {
        if (!featureEnabled("hud.mob-tracker")) return false;
        Byte value = player.getPersistentDataContainer().get(mobTrackerPreferenceKey, PersistentDataType.BYTE);
        return value == null ? plugin.getConfig().getBoolean("core.hud.mob-tracker.enabled", true) : value == (byte) 1;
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
     * Creates or updates a boss bar owned by a named module for one viewer.
     * Owner IDs are isolated so one feature cannot remove another feature's bar.
     * All calls must be made on the server thread.
     */
    public boolean showOwnedBossBar(Player player, String ownerId, String title,
                                    BarColor color, BarStyle style, double progress) {
        if (!enabled || !featureEnabled("hud.boss-bars")
                || !plugin.getConfig().getBoolean("core.hud.boss-bars.enabled", true)
                || player == null || !player.isOnline() || ownerId == null
                || !ownerId.matches("[a-z0-9][a-z0-9_-]{0,31}")
                || title == null || color == null || style == null
                || !Double.isFinite(progress)) return false;
        if (!org.bukkit.Bukkit.isPrimaryThread()) {
            throw new IllegalStateException("HUD boss bars must be updated on the server thread.");
        }
        Map<String, BossBar> bars = ownedBossBars.computeIfAbsent(player.getUniqueId(), ignored -> new HashMap<>());
        BossBar bar = bars.get(ownerId);
        if (bar == null) {
            if (bars.size() >= 8) return false;
            bar = Bukkit.createBossBar(title, color, style);
            bars.put(ownerId, bar);
            bar.addPlayer(player);
        } else {
            bar.setTitle(title);
            bar.setColor(color);
            bar.setStyle(style);
            if (!bar.getPlayers().contains(player)) bar.addPlayer(player);
        }
        bar.setProgress(Math.max(0.0D, Math.min(1.0D, progress)));
        bar.setVisible(true);
        return true;
    }

    /**
     * Sends an action-bar message through a small priority arbiter. Higher
     * priority messages hold the slot until their bounded lease expires;
     * equal-priority and same-owner updates may replace the current message.
     */
    public boolean showOwnedActionBar(Player player, String ownerId, String message,
                                      int priority, long durationTicks) {
        if (!enabled || !featureEnabled("hud.action-bars")
                || !plugin.getConfig().getBoolean("core.hud.action-bars.enabled", true)
                || player == null || !player.isOnline() || ownerId == null || message == null
                || !ownerId.matches("[a-z0-9][a-z0-9_-]{0,31}")
                || priority < 0 || priority > 100 || durationTicks < 1L) return false;
        if (!org.bukkit.Bukkit.isPrimaryThread()) {
            throw new IllegalStateException("HUD action bars must be updated on the server thread.");
        }
        long now = System.currentTimeMillis();
        ActionBarClaim current = actionBarClaims.get(player.getUniqueId());
        if (current != null && current.expiresAtMillis() > now
                && !current.ownerId().equals(ownerId) && priority < current.priority()) return false;
        long boundedTicks = Math.min(100L, durationTicks);
        actionBarClaims.put(player.getUniqueId(),
                new ActionBarClaim(ownerId, priority, now + boundedTicks * 50L));
        player.sendActionBar(Component.text(message));
        return true;
    }

    public void removeOwnedActionBar(Player player, String ownerId) {
        if (player == null || ownerId == null) return;
        if (!org.bukkit.Bukkit.isPrimaryThread()) {
            throw new IllegalStateException("HUD action bars must be updated on the server thread.");
        }
        ActionBarClaim current = actionBarClaims.get(player.getUniqueId());
        if (current != null && current.ownerId().equals(ownerId)) {
            actionBarClaims.remove(player.getUniqueId());
            if (player.isOnline()) player.sendActionBar(Component.empty());
        }
    }

    public void removeOwnedActionBars(String ownerId) {
        if (ownerId == null) return;
        if (!org.bukkit.Bukkit.isPrimaryThread()) {
            throw new IllegalStateException("HUD action bars must be updated on the server thread.");
        }
        for (var entry : new java.util.ArrayList<>(actionBarClaims.entrySet())) {
            if (entry.getValue().ownerId().equals(ownerId)) {
                actionBarClaims.remove(entry.getKey());
                Player player = Bukkit.getPlayer(entry.getKey());
                if (player != null) player.sendActionBar(Component.empty());
            }
        }
    }

    public void removeOwnedBossBar(Player player, String ownerId) {
        if (player == null || ownerId == null) return;
        if (!org.bukkit.Bukkit.isPrimaryThread()) {
            throw new IllegalStateException("HUD boss bars must be updated on the server thread.");
        }
        Map<String, BossBar> bars = ownedBossBars.get(player.getUniqueId());
        if (bars == null) return;
        BossBar removed = bars.remove(ownerId);
        if (removed != null) removed.removeAll();
        if (bars.isEmpty()) ownedBossBars.remove(player.getUniqueId());
    }

    public void removeOwnedBossBars(String ownerId) {
        if (ownerId == null) return;
        if (!org.bukkit.Bukkit.isPrimaryThread()) {
            throw new IllegalStateException("HUD boss bars must be updated on the server thread.");
        }
        for (Map<String, BossBar> bars : ownedBossBars.values()) {
            BossBar removed = bars.remove(ownerId);
            if (removed != null) removed.removeAll();
        }
        ownedBossBars.entrySet().removeIf(entry -> entry.getValue().isEmpty());
    }

    private void removeAllBossBars(Player player) {
        Map<String, BossBar> bars = ownedBossBars.remove(player.getUniqueId());
        if (bars != null) bars.values().forEach(BossBar::removeAll);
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
        // Thirst and stamina are essential survival resources: keep them fixed
        // above the rotating information so players never have to wait for them.
        var survival = plugin.getSurvivalModule();
        if (plugin.getConfig().getBoolean("core.hud.sidebar.show-survival", true)) {
            if (survivalResourceVisible(survival != null,
                    survival != null && survival.isFeatureEnabled("thirst"))) {
                lines.add(legacy(NamedTextColor.AQUA, "Thirst: ")
                        + legacy(NamedTextColor.WHITE, stat(profile, "survival.thirst", 100)));
            }
            if (survivalResourceVisible(survival != null,
                    survival != null && survival.isFeatureEnabled("stamina"))) {
                lines.add(legacy(NamedTextColor.GREEN, "Stamina: ")
                        + legacy(NamedTextColor.WHITE, stat(profile, "survival.stamina", 100)));
            }
        }
        lines.add(legacy(NamedTextColor.DARK_GRAY, "----------------"));
        int rotateSeconds = Math.max(5, Math.min(300,
                plugin.getConfig().getInt("core.hud.sidebar.rotate-seconds", 10)));
        int panel = (int) ((System.currentTimeMillis() / 1_000L / rotateSeconds) % 2L);
        lines.add(legacy(NamedTextColor.DARK_AQUA, panel == 0 ? "PLAYER" : "SURVIVAL"));
        if (panel == 0) {
            if (plugin.getConfig().getBoolean("core.hud.sidebar.show-level", true)) {
                lines.add(legacy(NamedTextColor.GRAY, "Level: ") + legacy(NamedTextColor.WHITE, Integer.toString(level)));
                lines.add(legacy(NamedTextColor.GRAY, "XP: ") + legacy(NamedTextColor.WHITE, Long.toString(xp)));
            }
            if (plugin.getConfig().getBoolean("core.hud.sidebar.show-balance", true)) {
                lines.add(legacy(NamedTextColor.GRAY, "Cash: ") + legacy(NamedTextColor.GREEN, balance.toPlainString()));
            }
            if (plugin.getConfig().getBoolean("core.hud.sidebar.show-health", true) && healthEnabled(player)) {
                lines.add(legacy(NamedTextColor.GRAY, "Health: ") + legacy(healthColour(player.getHealth(), maxHealth(player)), formatHealth(player.getHealth()))
                        + legacy(NamedTextColor.DARK_GRAY, "/") + legacy(NamedTextColor.WHITE, formatHealth(maxHealth(player))));
            }
        } else {
            if (plugin.getConfig().getBoolean("core.hud.sidebar.show-health", true) && healthEnabled(player)) {
                lines.add(legacy(NamedTextColor.GRAY, "Health: ") + legacy(healthColour(player.getHealth(), maxHealth(player)), formatHealth(player.getHealth()))
                        + legacy(NamedTextColor.DARK_GRAY, "/") + legacy(NamedTextColor.WHITE, formatHealth(maxHealth(player))));
            }
            if (plugin.getConfig().getBoolean("core.hud.sidebar.show-survival", true)) {
                lines.add(legacy(NamedTextColor.GRAY, "Agility: ") + legacy(NamedTextColor.WHITE, Integer.toString(skillLevel(profile, "agility"))));
                if (survival != null && survival.isFeatureEnabled("temperature")) {
                    lines.add(legacy(NamedTextColor.GRAY, "Temperature: ") + legacy(NamedTextColor.WHITE, "")
                            + String.format(java.util.Locale.ROOT, "%.1f°C", profile == null ? 37.0D
                            : profile.statistic("survival.temperature")));
                }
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

    private String stat(PlayerProfile profile, String key, int fallback) {
        if (profile == null) return Integer.toString(fallback);
        return Integer.toString((int) Math.round(profile.statistic(key)));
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
        for (Map<String, BossBar> bars : ownedBossBars.values()) {
            bars.values().forEach(BossBar::removeAll);
        }
        ownedBossBars.clear();
        actionBarClaims.clear();
    }
}
