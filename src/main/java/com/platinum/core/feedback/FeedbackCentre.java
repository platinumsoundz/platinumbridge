package com.platinum.core.feedback;

import com.platinum.Platinum;
import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Player-facing, persistent feedback inbox. Submissions are private to staff. */
public final class FeedbackCentre implements Listener {
    private static final int MAX_MESSAGE_LENGTH = 500;
    private static final int MAX_DAILY_ENTRIES = 2_000;
    private static final long MAX_DAILY_FILE_BYTES = 2_000_000L;
    private static final DateTimeFormatter DAY = DateTimeFormatter.ISO_LOCAL_DATE;
    private final Platinum plugin;
    private final Map<UUID, Boolean> awaitingMessage = new ConcurrentHashMap<>();
    private final Map<UUID, Long> lastSubmissionAt = new ConcurrentHashMap<>();

    public FeedbackCentre(Platinum plugin) {
        this.plugin = plugin;
    }

    public void begin(Player player) {
        if (player == null || !player.isOnline()) return;
        awaitingMessage.put(player.getUniqueId(), Boolean.TRUE);
        player.closeInventory();
        player.sendMessage("§6Platinum Feedback Centre");
        player.sendMessage("§eType your review in chat. Start with §a good: §eor §c bad:§e, then your message.");
        player.sendMessage("§7Example: §a good: §7The new survival system is great!");
        player.sendMessage("§7Type §ccancel §7to leave without submitting.");
    }

    @EventHandler
    public void onFeedbackChat(AsyncChatEvent event) {
        UUID playerId = event.getPlayer().getUniqueId();
        if (!awaitingMessage.remove(playerId, Boolean.TRUE)) return;
        event.setCancelled(true);
        String raw = PlainTextComponentSerializer.plainText().serialize(event.message()).trim();
        Bukkit.getScheduler().runTask(plugin, () -> {
            Player player = Bukkit.getPlayer(playerId);
            if (player == null || !player.isOnline()) return;
            if (raw.equalsIgnoreCase("cancel")) {
                player.sendMessage("§7Feedback submission cancelled.");
                return;
            }
            String[] parsed = parse(raw);
            if (parsed == null) {
                player.sendMessage("§cPlease start with 'good:' or 'bad:' followed by your review. You can try again with /feedback.");
                return;
            }
            submit(player, parsed[0], parsed[1]);
        });
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        awaitingMessage.remove(event.getPlayer().getUniqueId());
    }

    public boolean handleCommand(CommandSender sender, String[] args) {
        if (args.length == 0) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage("Use /feedback good <message> or /feedback bad <message> from the console.");
                return true;
            }
            begin(player);
            return true;
        }
        String action = args[0].toLowerCase(Locale.ROOT);
        if ("review".equals(action) || "recent".equals(action)) {
            if (!sender.hasPermission("platinum.feedback.review")
                    && !sender.hasPermission("platinum.admin")
                    && !sender.hasPermission("platinum.developer")) {
                sender.sendMessage("§cYou do not have permission to review player feedback.");
                return true;
            }
            reviewRecent(sender);
            return true;
        }
        if (!"good".equals(action) && !"bad".equals(action)) {
            sender.sendMessage("§eUsage: /feedback good <message> | /feedback bad <message>");
            return true;
        }
        if (args.length < 2) {
            sender.sendMessage("§cPlease include a message after 'good' or 'bad'.");
            return true;
        }
        String message = String.join(" ", java.util.Arrays.copyOfRange(args, 1, args.length)).trim();
        if (!(sender instanceof Player player)) {
            sender.sendMessage("§cOnly an in-game player can submit feedback.");
            return true;
        }
        submit(player, action, message);
        return true;
    }

    private String[] parse(String raw) {
        String lower = raw.toLowerCase(Locale.ROOT);
        if (lower.startsWith("good:")) return new String[]{"good", raw.substring(5).trim()};
        if (lower.startsWith("bad:")) return new String[]{"bad", raw.substring(4).trim()};
        if (lower.startsWith("good ")) return new String[]{"good", raw.substring(5).trim()};
        if (lower.startsWith("bad ")) return new String[]{"bad", raw.substring(4).trim()};
        return null;
    }

    private void submit(Player player, String type, String message) {
        String safe = message == null ? "" : message.strip()
                .replace("§", "").replace("\\n", " ").replace("\\r", " ");
        if (safe.isBlank()) {
            player.sendMessage("§cYour feedback cannot be empty.");
            return;
        }
        if (safe.length() > MAX_MESSAGE_LENGTH) {
            player.sendMessage("§cPlease keep feedback to " + MAX_MESSAGE_LENGTH + " characters or fewer.");
            return;
        }
        long now = System.currentTimeMillis();
        long previous = lastSubmissionAt.getOrDefault(player.getUniqueId(), 0L);
        if (now - previous < 30_000L) {
            player.sendMessage("§ePlease wait a little before sending another feedback message.");
            return;
        }
        try {
            append(player.getUniqueId(), player.getName(), type, safe);
            lastSubmissionAt.put(player.getUniqueId(), now);
            player.sendMessage("§aThank you. Your " + type + " feedback has been saved for the Platinum team.");
        } catch (IOException | RuntimeException failure) {
            plugin.getLogger().warning("[Feedback] Could not save a player submission: " + failure.getMessage());
            player.sendMessage("§cFeedback could not be saved right now. Please try again later.");
        }
    }

    private synchronized void append(UUID playerId, String playerName, String type, String message) throws IOException {
        Path directory = plugin.getDataFolder().toPath().resolve("feedback").normalize();
        if (!directory.startsWith(plugin.getDataFolder().toPath().normalize())) throw new IOException("Invalid feedback path.");
        if (Files.exists(directory, LinkOption.NOFOLLOW_LINKS)
                && (Files.isSymbolicLink(directory) || !Files.isDirectory(directory, LinkOption.NOFOLLOW_LINKS))) {
            throw new IOException("Feedback storage path is not a normal directory.");
        }
        Files.createDirectories(directory);
        String day = LocalDate.now(ZoneOffset.UTC).format(DAY);
        Path file = directory.resolve("feedback-" + day + ".log");
        if (Files.exists(file, LinkOption.NOFOLLOW_LINKS)
                && (Files.isSymbolicLink(file) || !Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS))) {
            throw new IOException("Feedback file is not a regular file.");
        }
        long bytes = Files.exists(file) ? Files.size(file) : 0L;
        if (bytes >= MAX_DAILY_FILE_BYTES) throw new IOException("Daily feedback storage limit reached.");
        long count = 0L;
        if (Files.exists(file)) {
            try (var lines = Files.lines(file, StandardCharsets.UTF_8)) {
                count = lines.limit(MAX_DAILY_ENTRIES).count();
            }
        }
        if (count >= MAX_DAILY_ENTRIES) throw new IOException("Daily feedback entry limit reached.");
        String encoded = Base64.getEncoder().encodeToString(message.getBytes(StandardCharsets.UTF_8));
        String line = Instant.now().toString() + "|" + type + "|" + playerId + "|"
                + playerName.replace("|", "_") + "|" + encoded + System.lineSeparator();
        byte[] data = line.getBytes(StandardCharsets.UTF_8);
        if (bytes + data.length > MAX_DAILY_FILE_BYTES) throw new IOException("Daily feedback storage limit reached.");
        Files.write(file, data, StandardOpenOption.CREATE, StandardOpenOption.WRITE, StandardOpenOption.APPEND);
    }

    private void reviewRecent(CommandSender sender) {
        Path directory = plugin.getDataFolder().toPath().resolve("feedback");
        if (!Files.isDirectory(directory, LinkOption.NOFOLLOW_LINKS) || Files.isSymbolicLink(directory)) {
            sender.sendMessage("§7No feedback has been received yet.");
            return;
        }
        try (var files = Files.list(directory)) {
            List<Path> logs = files.filter(path -> path.getFileName().toString().matches("feedback-[0-9]{4}-[0-9]{2}-[0-9]{2}\\.log"))
                    .sorted(java.util.Comparator.reverseOrder()).limit(7).toList();
            List<String> recent = new ArrayList<>();
            for (Path log : logs) {
                if (Files.isSymbolicLink(log) || !Files.isRegularFile(log, LinkOption.NOFOLLOW_LINKS)) continue;
                List<String> lines = Files.readAllLines(log, StandardCharsets.UTF_8);
                for (int i = lines.size() - 1; i >= 0 && recent.size() < 10; i--) recent.add(lines.get(i));
                if (recent.size() >= 10) break;
            }
            if (recent.isEmpty()) {
                sender.sendMessage("§7No feedback has been received yet.");
                return;
            }
            sender.sendMessage("§6Recent Platinum Feedback (newest first)");
            for (String line : recent) {
                String[] parts = line.split("\\|", 5);
                if (parts.length != 5) continue;
                String message;
                try { message = new String(Base64.getDecoder().decode(parts[4]), StandardCharsets.UTF_8); }
                catch (IllegalArgumentException invalid) { message = "[unreadable feedback entry]"; }
                sender.sendMessage(("bad".equals(parts[1]) ? "§c[ISSUE] " : "§a[PRAISE] ")
                        + "§f" + parts[3] + " §8• §7" + parts[0] + " §8— §f" + message);
            }
        } catch (IOException | RuntimeException failure) {
            plugin.getLogger().warning("[Feedback] Could not read recent submissions: " + failure.getMessage());
            sender.sendMessage("§cFeedback review is temporarily unavailable.");
        }
    }
}
