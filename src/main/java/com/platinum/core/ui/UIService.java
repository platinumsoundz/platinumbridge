package com.platinum.core.ui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.time.Duration;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Canonical owner for Platinum-managed transient display channels.
 *
 * Action bars and titles use owner-scoped, expiring requests. Boss bars use
 * the same ownership model with a single visible priority-arbitrated bar.
 * Only Platinum-created display objects are touched.
 */
public final class UIService implements AutoCloseable {

    private static final int MAX_TRANSIENT_OWNERS_PER_CHANNEL = 32;
    private static final long MAX_TRANSIENT_LEASE_TICKS = 12_000L;

    private final JavaPlugin plugin;
    private final Map<UUID, Map<UIChannel, Map<String, UIRequestRules.Request>>> entries = new HashMap<>();
    private final Map<UUID, BossBar> bossBars = new HashMap<>();
    private final Map<UUID, Map<String, BossRequest>> bossRequests = new HashMap<>();
    private final BukkitTask expiryTask;
    private boolean closed;

    public UIService(JavaPlugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        this.expiryTask = Bukkit.getScheduler().runTaskTimer(plugin, this::expire, 5L, 5L);
    }

    /** Backwards-compatible entry point using the reserved legacy owner. */
    public boolean actionBar(Player player, String text, int priority, long durationTicks) {
        return actionBarOwned(player, "legacy", text, priority, durationTicks);
    }

    public boolean actionBarOwned(Player player, String ownerId, String text,
                                  int priority, long durationTicks) {
        if (!plugin.getConfig().getBoolean("core.hud.action-bars.enabled", true)
                || !featureEnabled("hud.action-bars")) return false;
        return put(player, UIChannel.ACTION_BAR, ownerId, text, "", priority, durationTicks);
    }

    /** Backwards-compatible entry point using the reserved legacy owner. */
    public boolean title(Player player, String title, String subtitle,
                         int priority, long durationTicks) {
        return titleOwned(player, "legacy", title, subtitle, priority, durationTicks);
    }

    public boolean titleOwned(Player player, String ownerId, String title, String subtitle,
                              int priority, long durationTicks) {
        if (!plugin.getConfig().getBoolean("core.hud.titles.enabled", true)
                || !featureEnabled("hud.titles")) return false;
        return put(player, UIChannel.TITLE, ownerId,
                Objects.requireNonNullElse(title, ""),
                Objects.requireNonNullElse(subtitle, ""), priority, durationTicks);
    }

    /** Backwards-compatible single-owner boss-bar entry point. */
    public boolean bossBar(Player player, String text, double progress,
                           BarColor color, BarStyle style, int priority, long durationTicks) {
        return bossBarOwned(player, "legacy", text, progress, color, style, priority, durationTicks);
    }

    public boolean bossBarOwned(Player player, String ownerId, String text, double progress,
                                BarColor color, BarStyle style, int priority, long durationTicks) {
        requirePrimaryThread();
        if (closed || player == null || !player.isOnline() || durationTicks < 1
                || ownerId == null || ownerId.isBlank()
                || !plugin.getConfig().getBoolean("core.hud.enabled", true)
                || !plugin.getConfig().getBoolean("core.hud.boss-bars.enabled", true)
                || !featureEnabled("hud.boss-bars")) return false;
        Objects.requireNonNull(text, "text");
        Objects.requireNonNull(color, "color");
        Objects.requireNonNull(style, "style");
        long now = System.nanoTime();
        long expiresAt = now + Math.min(durationTicks, MAX_TRANSIENT_LEASE_TICKS) * 50_000_000L;
        BossRequest request = new BossRequest(ownerId, text,
                Math.max(0.0D, Math.min(1.0D, progress)), color, style, priority, expiresAt, now);
        Map<String, BossRequest> requests = bossRequests.computeIfAbsent(
                player.getUniqueId(), ignored -> new LinkedHashMap<>());
        if (!plugin.getConfig().getBoolean("core.hud.boss-bars.arbitration", true)) {
            requests.clear();
        }
        requests.put(ownerId, request);
        renderBossBar(player.getUniqueId());
        return true;
    }

    public void clearBossBar(Player player, String ownerId) {
        requirePrimaryThread();
        if (player == null || ownerId == null) return;
        Map<String, BossRequest> requests = bossRequests.get(player.getUniqueId());
        if (requests != null) {
            requests.remove(ownerId);
            if (requests.isEmpty()) bossRequests.remove(player.getUniqueId());
        }
        renderBossBar(player.getUniqueId());
    }

    /** Removes one owner's request without disturbing another owner's request. */
    public void clearOwned(Player player, UIChannel channel, String ownerId) {
        requirePrimaryThread();
        if (player == null || channel == null || ownerId == null) return;
        if (channel == UIChannel.BOSS_BAR) {
            clearBossBar(player, ownerId);
            return;
        }
        Map<UIChannel, Map<String, UIRequestRules.Request>> playerEntries = entries.get(player.getUniqueId());
        if (playerEntries == null) return;
        Map<String, UIRequestRules.Request> requests = playerEntries.get(channel);
        if (requests == null) return;
        requests.remove(ownerId);
        renderTransient(player.getUniqueId(), channel);
    }

    /** Removes one owner's requests from every viewer without disturbing other owners. */
    public void clearOwned(UIChannel channel, String ownerId) {
        requirePrimaryThread();
        if (channel == null || ownerId == null) return;
        if (channel == UIChannel.BOSS_BAR) {
            for (UUID playerId : bossRequests.keySet().toArray(UUID[]::new)) {
                Map<String, BossRequest> requests = bossRequests.get(playerId);
                if (requests != null) {
                    requests.remove(ownerId);
                    if (requests.isEmpty()) bossRequests.remove(playerId);
                }
                renderBossBar(playerId);
            }
            return;
        }
        for (UUID playerId : entries.keySet().toArray(UUID[]::new)) {
            Map<UIChannel, Map<String, UIRequestRules.Request>> playerEntries = entries.get(playerId);
            Map<String, UIRequestRules.Request> requests =
                    playerEntries == null ? null : playerEntries.get(channel);
            if (requests != null) {
                requests.remove(ownerId);
                renderTransient(playerId, channel);
            }
        }
    }

    /** Compatibility clear: removes every Platinum request for this channel. */
    public void clear(Player player, UIChannel channel) {
        requirePrimaryThread();
        if (player == null || channel == null) return;
        if (channel == UIChannel.BOSS_BAR) {
            bossRequests.remove(player.getUniqueId());
            removeBossBar(player.getUniqueId());
            return;
        }
        Map<UIChannel, Map<String, UIRequestRules.Request>> playerEntries = entries.get(player.getUniqueId());
        if (playerEntries != null) {
            playerEntries.remove(channel);
            if (playerEntries.isEmpty()) entries.remove(player.getUniqueId());
        }
        clearVisible(player, channel);
    }

    public void clearPlayer(UUID playerId) {
        requirePrimaryThread();
        if (playerId == null) return;
        entries.remove(playerId);
        bossRequests.remove(playerId);
        Player player = Bukkit.getPlayer(playerId);
        if (player != null) {
            player.sendActionBar(Component.empty());
            player.clearTitle();
        }
        removeBossBar(playerId);
    }

    public int activeChannels(UUID playerId) {
        requirePrimaryThread();
        int count = 0;
        Map<UIChannel, Map<String, UIRequestRules.Request>> playerEntries = entries.get(playerId);
        if (playerEntries != null) {
            for (Map<String, UIRequestRules.Request> requests : playerEntries.values()) {
                if (requests != null && !requests.isEmpty()) count++;
            }
        }
        if (!bossRequests.getOrDefault(playerId, Map.of()).isEmpty()) count++;
        return count;
    }

    private boolean put(Player player, UIChannel channel, String ownerId, String text,
                        String subtitle, int priority, long durationTicks) {
        requirePrimaryThread();
        if (closed || player == null || !player.isOnline() || durationTicks < 1
                || ownerId == null || ownerId.isBlank() || ownerId.length() > 64
                || !plugin.getConfig().getBoolean("core.hud.enabled", true)) return false;
        Objects.requireNonNull(channel, "channel");
        Objects.requireNonNull(text, "text");
        long now = System.nanoTime();
        long expiresAt = now + Math.min(durationTicks, MAX_TRANSIENT_LEASE_TICKS) * 50_000_000L;
        Map<UIChannel, Map<String, UIRequestRules.Request>> playerEntries =
                entries.computeIfAbsent(player.getUniqueId(), ignored -> new EnumMap<>(UIChannel.class));
        Map<String, UIRequestRules.Request> requests =
                playerEntries.computeIfAbsent(channel, ignored -> new LinkedHashMap<>());
        if (!requests.containsKey(ownerId) && requests.size() >= MAX_TRANSIENT_OWNERS_PER_CHANNEL) return false;
        requests.put(ownerId, new UIRequestRules.Request(ownerId, text, subtitle,
                priority, expiresAt, now));
        renderTransient(player.getUniqueId(), channel);
        return true;
    }

    private void renderTransient(UUID playerId, UIChannel channel) {
        Map<UIChannel, Map<String, UIRequestRules.Request>> playerEntries = entries.get(playerId);
        Map<String, UIRequestRules.Request> requests =
                playerEntries == null ? null : playerEntries.get(channel);
        long now = System.nanoTime();
        if (requests != null) requests.values().removeIf(request -> request.expiresAtNanos() <= now);
        UIRequestRules.Request selected = requests == null ? null
                : UIRequestRules.select(requests.values(), now).orElse(null);
        Player player = Bukkit.getPlayer(playerId);
        if (selected == null) {
            if (playerEntries != null) {
                playerEntries.remove(channel);
                if (playerEntries.isEmpty()) entries.remove(playerId);
            }
            if (player != null) clearVisible(player, channel);
            return;
        }
        if (player == null || !player.isOnline()) return;
        if (channel == UIChannel.ACTION_BAR) {
            player.sendActionBar(legacyComponent(selected.text()));
        } else if (channel == UIChannel.TITLE) {
            LegacyComponentSerializer legacy = LegacyComponentSerializer.legacySection();
            player.showTitle(Title.title(
                    legacy.deserialize(selected.text()),
                    legacy.deserialize(selected.subtitle()),
                    Title.Times.times(Duration.ofMillis(250), Duration.ofMillis(1_500), Duration.ofMillis(500))));
        }
    }

    private static void clearVisible(Player player, UIChannel channel) {
        if (channel == UIChannel.ACTION_BAR) player.sendActionBar(Component.empty());
        else if (channel == UIChannel.TITLE) player.clearTitle();
    }

    private boolean featureEnabled(String featureId) {
        if (plugin instanceof com.platinum.Platinum platinum
                && platinum.getModuleRegistry() != null) {
            return platinum.getModuleRegistry().isFeatureEnabled(featureId);
        }
        return true;
    }

    private static Component legacyComponent(String text) {
        return LegacyComponentSerializer.legacySection().deserialize(text == null ? "" : text);
    }

    private void renderBossBar(UUID playerId) {
        requirePrimaryThread();
        long now = System.nanoTime();
        Map<String, BossRequest> requests = bossRequests.get(playerId);
        if (requests != null) {
            requests.values().removeIf(request -> request.expiresAtNanos <= now);
            if (requests.isEmpty()) {
                bossRequests.remove(playerId);
                requests = null;
            }
        }
        if (requests == null) {
            removeBossBar(playerId);
            return;
        }
        BossRequest selected = requests.values().stream()
                .max(Comparator.comparingInt(BossRequest::priority)
                        .thenComparingLong(BossRequest::createdAtNanos)
                        .thenComparing(BossRequest::ownerId))
                .orElse(null);
        if (selected == null) {
            removeBossBar(playerId);
            return;
        }
        Player player = Bukkit.getPlayer(playerId);
        if (player == null || !player.isOnline()) {
            removeBossBar(playerId);
            return;
        }
        BossBar bar = bossBars.computeIfAbsent(playerId,
                ignored -> Bukkit.createBossBar(selected.text, selected.color, selected.style));
        bar.setTitle(selected.text);
        bar.setColor(selected.color);
        bar.setStyle(selected.style);
        bar.setProgress(selected.progress);
        if (!bar.getPlayers().contains(player)) bar.addPlayer(player);
        bar.setVisible(true);
    }

    private void expire() {
        if (closed) return;
        if (!plugin.getConfig().getBoolean("core.hud.enabled", true)) {
            for (UUID id : entries.keySet().toArray(UUID[]::new)) clearPlayer(id);
            for (UUID id : bossBars.keySet().toArray(UUID[]::new)) removeBossBar(id);
            bossRequests.clear();
            return;
        }
        if (!plugin.getConfig().getBoolean("core.hud.boss-bars.enabled", true)) {
            bossRequests.clear();
            for (UUID id : bossBars.keySet().toArray(UUID[]::new)) removeBossBar(id);
        }
        if (!plugin.getConfig().getBoolean("core.hud.action-bars.enabled", true)) {
            for (UUID id : entries.keySet().toArray(UUID[]::new)) clearTransientChannel(id, UIChannel.ACTION_BAR);
        }
        if (!plugin.getConfig().getBoolean("core.hud.titles.enabled", true)) {
            for (UUID id : entries.keySet().toArray(UUID[]::new)) clearTransientChannel(id, UIChannel.TITLE);
        }
        long now = System.nanoTime();
        for (UUID playerId : entries.keySet().toArray(UUID[]::new)) {
            Map<UIChannel, Map<String, UIRequestRules.Request>> playerEntries = entries.get(playerId);
            if (playerEntries == null) continue;
            for (UIChannel channel : playerEntries.keySet().toArray(UIChannel[]::new)) {
                Map<String, UIRequestRules.Request> requests = playerEntries.get(channel);
                if (requests != null && requests.values().removeIf(request -> request.expiresAtNanos() <= now)) {
                    renderTransient(playerId, channel);
                }
            }
        }
        for (UUID playerId : bossRequests.keySet().toArray(UUID[]::new)) {
            Map<String, BossRequest> requests = bossRequests.get(playerId);
            if (requests != null && requests.values().removeIf(request -> request.expiresAtNanos <= now)) {
                if (requests.isEmpty()) bossRequests.remove(playerId);
                renderBossBar(playerId);
            }
        }
    }

    private void clearTransientChannel(UUID playerId, UIChannel channel) {
        Map<UIChannel, Map<String, UIRequestRules.Request>> playerEntries = entries.get(playerId);
        if (playerEntries != null) {
            playerEntries.remove(channel);
            if (playerEntries.isEmpty()) entries.remove(playerId);
        }
        Player player = Bukkit.getPlayer(playerId);
        if (player != null) clearVisible(player, channel);
    }

    private void removeBossBar(UUID playerId) {
        BossBar bar = bossBars.remove(playerId);
        if (bar != null) {
            bar.removeAll();
            bar.setVisible(false);
        }
    }

    private void requirePrimaryThread() {
        if (!Bukkit.isPrimaryThread()) {
            throw new IllegalStateException("UI service must be accessed on the server thread.");
        }
    }

    @Override
    public void close() {
        requirePrimaryThread();
        if (closed) return;
        closed = true;
        expiryTask.cancel();
        for (UUID playerId : entries.keySet().toArray(UUID[]::new)) {
            Player player = Bukkit.getPlayer(playerId);
            if (player != null) {
                player.sendActionBar(Component.empty());
                player.clearTitle();
            }
        }
        entries.clear();
        bossBars.values().forEach(bar -> {
            bar.removeAll();
            bar.setVisible(false);
        });
        bossBars.clear();
        bossRequests.clear();
    }

    private record BossRequest(String ownerId, String text, double progress,
                               BarColor color, BarStyle style, int priority,
                               long expiresAtNanos, long createdAtNanos) { }
}
