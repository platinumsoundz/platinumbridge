package com.platinum.core.ui;

import com.platinum.Platinum;
import com.platinum.core.profile.PlayerProfile;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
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
import org.bukkit.scheduler.BukkitTask;
import net.kyori.adventure.text.Component;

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

    @Override public String displayName() { return "Unified HUD and Player Nameplates"; }

    @Override
    public void enable(com.platinum.core.module.ModuleContext context) {
        plugin = (Platinum) context.plugin();
        enabled = plugin.getConfig().getBoolean("core.hud.enabled", true);
        sidebarPreferenceKey = new NamespacedKey(plugin, "hud_sidebar_enabled");
        nameplatePreferenceKey = new NamespacedKey(plugin, "hud_nameplates_enabled");
        healthPreferenceKey = new NamespacedKey(plugin, "hud_health_enabled");
        mobTrackerPreferenceKey = new NamespacedKey(plugin, "hud_mob_tracker_enabled");
        context.registerListener(this);
        if (!enabled) return;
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

    public boolean sidebarEnabled(Player player) {
        Byte value = player.getPersistentDataContainer().get(sidebarPreferenceKey, PersistentDataType.BYTE);
        return value == null ? plugin.getConfig().getBoolean("core.hud.sidebar.enabled", true) : value == (byte) 1;
    }

    public boolean nameplatesEnabled(Player player) {
        Byte value = player.getPersistentDataContainer().get(nameplatePreferenceKey, PersistentDataType.BYTE);
        return value == null ? plugin.getConfig().getBoolean("core.hud.nameplates.players", true) : value == (byte) 1;
    }

    public boolean healthEnabled(Player player) {
        Byte value = player.getPersistentDataContainer().get(healthPreferenceKey, PersistentDataType.BYTE);
        return value == null ? plugin.getConfig().getBoolean("core.hud.health.players-below-name", true) : value == (byte) 1;
    }

    public boolean mobTrackerEnabled(Player player) {
        Byte value = player.getPersistentDataContainer().get(mobTrackerPreferenceKey, PersistentDataType.BYTE);
        return value == null ? plugin.getConfig().getBoolean("core.hud.mob-tracker.enabled", true) : value == (byte) 1;
    }

    public boolean toggleMobTracker(Player player) {
        boolean next = !mobTrackerEnabled(player);
        player.getPersistentDataContainer().set(mobTrackerPreferenceKey, PersistentDataType.BYTE, (byte) (next ? 1 : 0));
        if (!next) removeOwnedBossBar(player, "mob-tracker");
        return next;
    }

    public boolean toggleHealth(Player player) {
        boolean next = !healthEnabled(player);
        player.getPersistentDataContainer().set(healthPreferenceKey, PersistentDataType.BYTE, (byte) (next ? 1 : 0));
        refresh(player);
        return next;
    }

    public boolean toggleSidebar(Player player) {
        boolean next = !sidebarEnabled(player);
        player.getPersistentDataContainer().set(sidebarPreferenceKey, PersistentDataType.BYTE, (byte) (next ? 1 : 0));
        lastFrames.remove(player.getUniqueId());
        refresh(player);
        return next;
    }

    public boolean toggleNameplates(Player player) {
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
        if (!enabled || !plugin.getConfig().getBoolean("core.hud.boss-bars.enabled", true)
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
        if (!enabled || !plugin.getConfig().getBoolean("core.hud.action-bars.enabled", true)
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
                || (!plugin.getConfig().getBoolean("core.hud.sidebar.enabled", true)
                && !plugin.getConfig().getBoolean("core.hud.nameplates.players", true)
                && !plugin.getConfig().getBoolean("core.hud.health.players-below-name", true))) return;
        var manager = Bukkit.getScoreboardManager();
        if (manager == null || player.getScoreboard() != manager.getMainScoreboard()) return;
        Scoreboard mainBoard = manager.getMainScoreboard();
        if (!mainBoard.getObjectives().isEmpty() || !mainBoard.getTeams().isEmpty()) return;
        Scoreboard board = manager.getNewScoreboard();
        ownedBoards.put(player.getUniqueId(), board);
        player.setScoreboard(board);
        if (plugin.getConfig().getBoolean("core.hud.sidebar.enabled", true)) {
            Objective objective = board.registerNewObjective("platinum_hud", "dummy",
                    ChatColor.DARK_PURPLE + "" + ChatColor.BOLD + "PLATINUM");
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
            objective = board.registerNewObjective("platinum_hud", "dummy", ChatColor.DARK_PURPLE + "" + ChatColor.BOLD + "PLATINUM");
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
        // Resource bars stay visible on every page; vanilla hearts and hunger remain native.
        var survival = plugin.getSurvivalModule();
        if (survival == null || survival.isFeatureEnabled("thirst")) {
            lines.add(resourceLine("Water", statValue(profile, "survival.thirst", 100), ChatColor.AQUA));
        }
        if (survival == null || survival.isFeatureEnabled("stamina")) {
            lines.add(resourceLine("Stamina", statValue(profile, "survival.stamina", 100), ChatColor.GREEN));
        }

        int rotateSeconds = Math.max(5, Math.min(300,
                plugin.getConfig().getInt("core.hud.sidebar.rotate-seconds", 10)));
        int panel = (int) ((System.currentTimeMillis() / 1_000L / rotateSeconds) % 4L);
        lines.add(ChatColor.DARK_GRAY + "----------------");
        switch (panel) {
            case 0 -> {
                lines.add(ChatColor.DARK_AQUA + "PLAYER");
                if (plugin.getConfig().getBoolean("core.hud.sidebar.show-level", true)) {
                    lines.add(ChatColor.GRAY + "Level: " + ChatColor.WHITE + level);
                    lines.add(ChatColor.GRAY + "XP: " + ChatColor.WHITE + xp);
                }
                if (plugin.getConfig().getBoolean("core.hud.sidebar.show-balance", true)) {
                    lines.add(ChatColor.GRAY + "Cash: " + ChatColor.GREEN + balance.toPlainString());
                }
                lines.add(ChatColor.GRAY + "Agility: " + ChatColor.WHITE + skillLevel(profile, "agility"));
            }
            case 1 -> {
                lines.add(ChatColor.DARK_AQUA + "SKILLS");
                if (profile == null) {
                    lines.add(ChatColor.GRAY + "Skills loading...");
                } else {
                    List<String> skillIds = new ArrayList<>(plugin.getSkillProgressionModule().service().skills());
                    skillIds.sort((first, second) -> Integer.compare(
                            skillLevel(profile, second), skillLevel(profile, first)));
                    int shown = 0;
                    for (String skillId : skillIds) {
                        if (shown >= 3) break;
                        var snapshot = plugin.getSkillProgressionModule().service().snapshot(profile, skillId);
                        lines.add(ChatColor.GRAY + titleCase(skillId) + ": " + ChatColor.WHITE
                                + snapshot.level() + ChatColor.DARK_GRAY + " • "
                                + ChatColor.YELLOW + String.format(java.util.Locale.ROOT, "%.0f%%", snapshot.percentComplete()));
                        shown++;
                    }
                    if (shown == 0) lines.add(ChatColor.GRAY + "No skills configured");
                }
            }
            case 2 -> {
                lines.add(ChatColor.DARK_AQUA + "WORLD");
                var location = player.getLocation();
                var world = player.getWorld();
                lines.add(ChatColor.GRAY + "Biome: " + ChatColor.WHITE
                        + titleCase(location.getBlock().getBiome().name()));
                lines.add(ChatColor.GRAY + "X: " + ChatColor.WHITE + location.getBlockX()
                        + ChatColor.GRAY + " Y: " + ChatColor.WHITE + location.getBlockY());
                lines.add(ChatColor.GRAY + "Z: " + ChatColor.WHITE + location.getBlockZ());
                lines.add(ChatColor.GRAY + "Time: " + ChatColor.WHITE + worldClock(world.getTime()));
                String weather = world.isThundering() ? "Thunder"
                        : world.hasStorm() ? "Rain" : "Clear";
                lines.add(ChatColor.GRAY + "Weather: " + ChatColor.WHITE + weather);
            }
            default -> {
                lines.add(ChatColor.DARK_AQUA + "SURVIVAL");
                if (survival != null && survival.isFeatureEnabled("temperature")) {
                    lines.add(ChatColor.GRAY + "Temp: " + ChatColor.WHITE
                            + String.format(java.util.Locale.ROOT, "%.1f°C",
                            profile == null ? 37.0D : profile.statistic("survival.temperature")));
                }
                if (survival != null && profile != null) {
                    List<String> conditions = new ArrayList<>();
                    if (survival.isFeatureEnabled("injuries")) {
                        addCondition(conditions, profile, "survival.bleeding", "Bleeding");
                        addCondition(conditions, profile, "survival.fracture", "Fracture");
                        addCondition(conditions, profile, "survival.infection", "Infection");
                        addCondition(conditions, profile, "survival.broken_arm", "Broken arm");
                        addCondition(conditions, profile, "survival.sprain", "Sprain");
                        addCondition(conditions, profile, "survival.concussion", "Concussion");
                    }
                    if (survival.isFeatureEnabled("food-illness")) {
                        addCondition(conditions, profile, "survival.food_poisoning", "Food illness");
                    }
                    lines.add(ChatColor.GRAY + "Conditions: " + (conditions.isEmpty()
                            ? ChatColor.GREEN + "None" : ChatColor.RED + String.join(", ", conditions)));
                } else {
                    lines.add(ChatColor.GRAY + "Conditions: " + ChatColor.GREEN + "None");
                }
                lines.add(ChatColor.GRAY + "Hunger: " + ChatColor.WHITE + player.getFoodLevel() + "/20");
                lines.add(ChatColor.GRAY + "Armour: " + ChatColor.WHITE + String.format(
                        java.util.Locale.ROOT, "%.0f", player.getAttribute(org.bukkit.attribute.Attribute.ARMOR) == null
                                ? 0.0D : player.getAttribute(org.bukkit.attribute.Attribute.ARMOR).getValue()));
            }
        }
        lines.add(ChatColor.DARK_PURPLE + "Platinum Survival");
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
            objective = board.registerNewObjective("pl_hp", "health", ChatColor.RED + "❤",
                    org.bukkit.scoreboard.RenderType.HEARTS);
            objective.setDisplaySlot(DisplaySlot.BELOW_NAME);
        } else if (objective.getDisplaySlot() != DisplaySlot.BELOW_NAME) {
            objective.setDisplaySlot(DisplaySlot.BELOW_NAME);
        }
    }

    private double statValue(PlayerProfile profile, String key, double fallback) {
        return profile == null ? fallback : profile.statistic(key);
    }

    private String resourceLine(String label, double rawValue, ChatColor color) {
        int value = (int) Math.max(0, Math.min(100, Math.round(rawValue)));
        int filled = (int) Math.round(value / 10.0D);
        StringBuilder bar = new StringBuilder();
        for (int i = 0; i < 10; i++) {
            bar.append(i < filled ? color + "■" : ChatColor.DARK_GRAY + "■");
        }
        ChatColor valueColor = value <= 20 ? ChatColor.RED : value <= 45 ? ChatColor.YELLOW : color;
        return color + label + ": " + bar + " " + valueColor + value + "%";
    }

    private void addCondition(List<String> conditions, PlayerProfile profile, String key, String label) {
        if (profile.statistic(key) > 0.0D) conditions.add(label);
    }

    private String titleCase(String value) {
        if (value == null || value.isBlank()) return "Unknown";
        String[] words = value.toLowerCase(java.util.Locale.ROOT).replace('_', ' ').split("\\s+");
        StringBuilder result = new StringBuilder();
        for (String word : words) {
            if (word.isBlank()) continue;
            if (!result.isEmpty()) result.append(' ');
            result.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return result.toString();
    }

    private String worldClock(long ticks) {
        long dayTicks = Math.floorMod(ticks + 6_000L, 24_000L);
        long minutes = dayTicks * 1_440L / 24_000L;
        return String.format(java.util.Locale.ROOT, "%02d:%02d", minutes / 60L, minutes % 60L);
    }

    private String formatHealth(double health) {
        return String.format(java.util.Locale.ROOT, "%.1f", Math.max(0.0D, health));
    }

    private ChatColor healthColour(double health, double maximum) {
        double ratio = maximum <= 0.0D ? 0.0D : health / maximum;
        return ratio > 0.6D ? ChatColor.GREEN : ratio > 0.3D ? ChatColor.YELLOW : ChatColor.RED;
    }

    private void updateNameplate(Player player, Scoreboard board) {
        String teamName = "pl_" + player.getUniqueId().toString().replace("-", "").substring(0, 12);
        Team team = board.getTeam(teamName);
        if (team == null) team = board.registerNewTeam(teamName);
        String prefix = ChatColor.GOLD + "[Lv" + profileLevel(player) + "] " + ChatColor.RESET;
        if (!prefix.equals(team.getPrefix())) team.setPrefix(prefix);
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
