package com.platinum.core.ui;

import org.bukkit.Bukkit;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Single owner for Platinum-managed player display channels.
 *
 * This service deliberately manages only its own channels and does not
 * replace another plugin's scoreboard or tab list. Priority and expiry
 * prevent transient notifications from permanently occupying a channel.
 */
public final class UIService implements AutoCloseable {

    private final JavaPlugin plugin;
    private final Map<UUID, Map<UIChannel, Entry>> entries = new HashMap<>();
    private final Map<UUID, BossBar> bossBars = new HashMap<>();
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
            player.sendTitle(Objects.requireNonNullElse(title, ""),
                    Objects.requireNonNullElse(subtitle, ""), 5, 30, 10);
        }
        return accepted;
    }

    public boolean bossBar(Player player, String text, double progress,
                           BarColor color, BarStyle style, int priority, long durationTicks) {
        requirePrimaryThread();
        Objects.requireNonNull(color, "color");
        Objects.requireNonNull(style, "style");
        boolean accepted = put(player, UIChannel.BOSS_BAR, text, priority, durationTicks);
        if (!accepted) {
            return false;
        }

        BossBar bar = bossBars.computeIfAbsent(player.getUniqueId(),
                ignored -> Bukkit.createBossBar(text, color, style));
        bar.setTitle(text);
        bar.setColor(color);
        bar.setStyle(style);
        bar.setProgress(Math.max(0.0D, Math.min(1.0D, progress)));
        if (!bar.getPlayers().contains(player)) {
            bar.addPlayer(player);
        }
        bar.setVisible(true);
        return true;
    }

    public void clear(Player player, UIChannel channel) {
        requirePrimaryThread();
        if (player == null || channel == null) {
            return;
        }
        Map<UIChannel, Entry> playerEntries = entries.get(player.getUniqueId());
        if (playerEntries != null) {
            playerEntries.remove(channel);
            if (playerEntries.isEmpty()) {
                entries.remove(player.getUniqueId());
            }
        }
        if (channel == UIChannel.BOSS_BAR) {
            removeBossBar(player.getUniqueId());
        } else if (channel == UIChannel.ACTION_BAR) {
            player.sendActionBar("");
        } else if (channel == UIChannel.TITLE) {
            player.resetTitle();
        }
    }

    public void clearPlayer(UUID playerId) {
        requirePrimaryThread();
        entries.remove(playerId);
        removeBossBar(playerId);
    }

    public int activeChannels(UUID playerId) {
        requirePrimaryThread();
        return entries.getOrDefault(playerId, Map.of()).size();
    }

    private boolean put(Player player, UIChannel channel, String text,
                        int priority, long durationTicks) {
        requirePrimaryThread();
        if (closed || player == null || !player.isOnline() || durationTicks < 1) {
            return false;
        }
        Objects.requireNonNull(channel, "channel");
        Objects.requireNonNull(text, "text");

        long now = System.nanoTime();
        long expiresAt = now + durationTicks * 50_000_000L;
        Map<UIChannel, Entry> playerEntries =
                entries.computeIfAbsent(player.getUniqueId(), ignored -> new EnumMap<>(UIChannel.class));
        Entry current = playerEntries.get(channel);
        if (current != null && current.expiresAtNanos > now && current.priority > priority) {
            return false;
        }
        playerEntries.put(channel, new Entry(text, priority, expiresAt));
        if (channel == UIChannel.ACTION_BAR) {
            player.sendActionBar(text);
        }
        return true;
    }

    private void expire() {
        if (closed) {
            return;
        }
        long now = System.nanoTime();
        for (UUID playerId : entries.keySet().toArray(UUID[]::new)) {
            Map<UIChannel, Entry> playerEntries = entries.get(playerId);
            if (playerEntries == null) {
                continue;
            }
            for (UIChannel channel : playerEntries.keySet().toArray(UIChannel[]::new)) {
                Entry entry = playerEntries.get(channel);
                if (entry != null && entry.expiresAtNanos <= now) {
                    playerEntries.remove(channel);
                    Player player = Bukkit.getPlayer(playerId);
                    if (player != null) {
                        switch (channel) {
                            case ACTION_BAR -> player.sendActionBar("");
                            case TITLE -> player.resetTitle();
                            case BOSS_BAR -> removeBossBar(playerId);
                        }
                    } else if (channel == UIChannel.BOSS_BAR) {
                        removeBossBar(playerId);
                    }
                }
            }
            if (playerEntries.isEmpty()) {
                entries.remove(playerId);
            }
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
        if (closed) {
            return;
        }
        closed = true;
        expiryTask.cancel();
        bossBars.values().forEach(bar -> {
            bar.removeAll();
            bar.setVisible(false);
        });
        bossBars.clear();
        entries.clear();
    }

    private record Entry(String text, int priority, long expiresAtNanos) {
    }
}
