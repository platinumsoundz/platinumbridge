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

import java.util.Comparator;
import java.time.Duration;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Single owner for Platinum-managed display channels.
 *
 * Boss bars are owner-scoped requests. The highest-priority unexpired request
 * is displayed; when it expires or is cleared, the next valid request returns.
 * Only Platinum-created boss bars are touched.
 */
public final class UIService implements AutoCloseable {

    private final JavaPlugin plugin;
    private final Map<UUID, Map<UIChannel, Entry>> entries = new HashMap<>();
    private final Map<UUID, BossBar> bossBars = new HashMap<>();
    private final Map<UUID, Map<String, BossRequest>> bossRequests = new HashMap<>();
    private final BukkitTask expiryTask;
    private boolean closed;

    public UIService(JavaPlugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        this.expiryTask = Bukkit.getScheduler().runTaskTimer(plugin, this::expire, 5L, 5L);
    }

    public boolean actionBar(Player player, String text, int priority, long durationTicks) {
        return put(player, UIChannel.ACTION_BAR, text, priority, durationTicks);
    }

    public boolean title(Player player, String title, String subtitle,
                         int priority, long durationTicks) {
        String payload = Objects.requireNonNullElse(title, "") + "\n"
                + Objects.requireNonNullElse(subtitle, "");
        boolean accepted = put(player, UIChannel.TITLE, payload, priority, durationTicks);
        if (accepted) {
            LegacyComponentSerializer legacy = LegacyComponentSerializer.legacySection();
            player.showTitle(Title.title(
                    legacy.deserialize(Objects.requireNonNullElse(title, "")),
                    legacy.deserialize(Objects.requireNonNullElse(subtitle, "")),
                    Title.Times.times(Duration.ofMillis(250), Duration.ofMillis(1_500), Duration.ofMillis(500))));
        }
        return accepted;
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
                || !plugin.getConfig().getBoolean("core.hud.boss-bars.enabled", true)) return false;
        Objects.requireNonNull(text, "text");
        Objects.requireNonNull(color, "color");
        Objects.requireNonNull(style, "style");
        long now = System.nanoTime();
        long expiresAt = now + durationTicks * 50_000_000L;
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

    public void clear(Player player, UIChannel channel) {
        requirePrimaryThread();
        if (player == null || channel == null) return;
        if (channel == UIChannel.BOSS_BAR) {
            bossRequests.remove(player.getUniqueId());
            removeBossBar(player.getUniqueId());
            return;
        }
        Map<UIChannel, Entry> playerEntries = entries.get(player.getUniqueId());
        if (playerEntries != null) {
            playerEntries.remove(channel);
            if (playerEntries.isEmpty()) entries.remove(player.getUniqueId());
        }
        if (channel == UIChannel.ACTION_BAR) player.sendActionBar(Component.empty());
        else if (channel == UIChannel.TITLE) player.clearTitle();
    }

    public void clearPlayer(UUID playerId) {
        requirePrimaryThread();
        entries.remove(playerId);
        bossRequests.remove(playerId);
        removeBossBar(playerId);
    }

    public int activeChannels(UUID playerId) {
        requirePrimaryThread();
        int count = entries.getOrDefault(playerId, Map.of()).size();
        if (!bossRequests.getOrDefault(playerId, Map.of()).isEmpty()) count++;
        return count;
    }

    private static Component legacyComponent(String text) {
        return LegacyComponentSerializer.legacySection().deserialize(text == null ? "" : text);
    }

    private boolean put(Player player, UIChannel channel, String text,
                        int priority, long durationTicks) {
        requirePrimaryThread();
        if (closed || player == null || !player.isOnline() || durationTicks < 1) return false;
        Objects.requireNonNull(channel, "channel");
        Objects.requireNonNull(text, "text");
        long now = System.nanoTime();
        long expiresAt = now + durationTicks * 50_000_000L;
        Map<UIChannel, Entry> playerEntries =
                entries.computeIfAbsent(player.getUniqueId(), ignored -> new EnumMap<>(UIChannel.class));
        Entry current = playerEntries.get(channel);
        if (current != null && current.expiresAtNanos > now && current.priority > priority) return false;
        playerEntries.put(channel, new Entry(text, priority, expiresAt));
        if (channel == UIChannel.ACTION_BAR) player.sendActionBar(legacyComponent(text));
        return true;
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
                        .thenComparingLong(BossRequest::createdAtNanos))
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
        if (!plugin.getConfig().getBoolean("core.hud.enabled", true)
                || !plugin.getConfig().getBoolean("core.hud.boss-bars.enabled", true)) {
            bossRequests.clear();
            for (UUID id : bossBars.keySet().toArray(UUID[]::new)) removeBossBar(id);
        }
        long now = System.nanoTime();
        for (UUID playerId : bossRequests.keySet().toArray(UUID[]::new)) {
            Map<String, BossRequest> requests = bossRequests.get(playerId);
            if (requests != null && requests.values().removeIf(request -> request.expiresAtNanos <= now)) {
                if (requests.isEmpty()) bossRequests.remove(playerId);
                renderBossBar(playerId);
            }
        }
        for (UUID playerId : entries.keySet().toArray(UUID[]::new)) {
            Map<UIChannel, Entry> playerEntries = entries.get(playerId);
            if (playerEntries == null) continue;
            for (UIChannel channel : playerEntries.keySet().toArray(UIChannel[]::new)) {
                Entry entry = playerEntries.get(channel);
                if (entry != null && entry.expiresAtNanos <= now) {
                    playerEntries.remove(channel);
                    Player player = Bukkit.getPlayer(playerId);
                    if (player != null) {
                        switch (channel) {
                            case ACTION_BAR -> player.sendActionBar(Component.empty());
                            case TITLE -> player.clearTitle();
                            case BOSS_BAR -> { /* Boss bars use owner-scoped requests above. */ }
                        }
                    }
                }
            }
            if (playerEntries.isEmpty()) entries.remove(playerId);
        }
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
        bossBars.values().forEach(bar -> {
            bar.removeAll();
            bar.setVisible(false);
        });
        bossBars.clear();
        bossRequests.clear();
        entries.clear();
    }

    private record Entry(String text, int priority, long expiresAtNanos) { }
    private record BossRequest(String ownerId, String text, double progress,
                               BarColor color, BarStyle style, int priority,
                               long expiresAtNanos, long createdAtNanos) { }
}
