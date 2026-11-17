package com.platinum.core.feedback;

import com.platinum.Platinum;
import com.platinum.core.persistence.SafeFileIO;
import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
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
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Player-facing, persistent feedback inbox. Submissions are private to staff. */
public final class FeedbackCentre implements Listener, AutoCloseable {
    private static final int MAX_MESSAGE_LENGTH = 500;
    private static final int MAX_DAILY_ENTRIES = 2_000;
    private static final long MAX_DAILY_FILE_BYTES = 2_000_000L;
    private static final int MAX_ACTIVE_COOLDOWNS = 10_000;
    private static final long SUBMISSION_COOLDOWN_MILLIS = 30_000L;
    private static final DateTimeFormatter DAY = DateTimeFormatter.ISO_LOCAL_DATE;
    private final Platinum plugin;
    private final Map<UUID, Boolean> awaitingMessage = new ConcurrentHashMap<>();
    private final Map<UUID, Long> lastSubmissionAt = new ConcurrentHashMap<>();
    private final Object taskLock = new Object();
    private final Set<BukkitTask> pendingTasks = new HashSet<>();
    private volatile boolean closed;

    public FeedbackCentre(Platinum plugin) {
        this.plugin = java.util.Objects.requireNonNull(plugin, "plugin");
        if (this.plugin.storageScope().isTest()) {
            throw new IllegalStateException("The player Feedback Centre is unavailable in Test Mode.");
        }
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
        if (!scheduleTask(() -> {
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
        })) awaitingMessage.remove(playerId);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        awaitingMessage.remove(event.getPlayer().getUniqueId());
    }

    private boolean scheduleTask(Runnable action) {
        synchronized (taskLock) {
            if (closed || !plugin.isEnabled()) return false;
            final BukkitTask[] scheduled = new BukkitTask[1];
            try {
                scheduled[0] = Bukkit.getScheduler().runTask(plugin, () -> {
                    synchronized (taskLock) {
                        if (scheduled[0] != null) pendingTasks.remove(scheduled[0]);
                    }
                    if (!closed && plugin.isEnabled()) action.run();
                });
                if (closed) scheduled[0].cancel();
                else pendingTasks.add(scheduled[0]);
                return !closed;
            } catch (org.bukkit.plugin.IllegalPluginAccessException shuttingDown) {
                if (scheduled[0] != null) scheduled[0].cancel();
                return false;
            }
        }
    }

    @Override
    public void close() {
        synchronized (taskLock) {
            closed = true;
            for (BukkitTask task : Set.copyOf(pendingTasks)) task.cancel();
            pendingTasks.clear();
        }
        awaitingMessage.clear();
        lastSubmissionAt.clear();
        org.bukkit.event.HandlerList.unregisterAll(this);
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
                .replace("§", "").replace('\n', ' ').replace('\r', ' ');
        if (safe.isBlank()) {
            player.sendMessage("§cYour feedback cannot be empty.");
            return;
        }
        if (safe.length() > MAX_MESSAGE_LENGTH) {
            player.sendMessage("§cPlease keep feedback to " + MAX_MESSAGE_LENGTH + " characters or fewer.");
            return;
        }
        long now = System.currentTimeMillis();
        lastSubmissionAt.entrySet().removeIf(entry -> now >= entry.getValue()
                && now - entry.getValue() >= SUBMISSION_COOLDOWN_MILLIS);
        Long previous = lastSubmissionAt.get(player.getUniqueId());
        if (previous != null && (now < previous || now - previous < SUBMISSION_COOLDOWN_MILLIS)) {
            player.sendMessage("§ePlease wait a little before sending another feedback message.");
            return;
        }
        if (previous == null && lastSubmissionAt.size() >= MAX_ACTIVE_COOLDOWNS) {
            player.sendMessage("§eFeedback is busy right now. Please try again shortly.");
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
        Path dataFolder = plugin.getDataFolder().toPath().toAbsolutePath().normalize();
        Path directory = dataFolder.resolve("feedback").normalize();
        if (!directory.startsWith(dataFolder)) throw new IOException("Invalid feedback path.");
        requireSafeDirectoryPath(dataFolder);
        Files.createDirectories(directory);
        requireSafeDirectoryPath(directory);
        String day = LocalDate.now(ZoneOffset.UTC).format(DAY);
        Path file = directory.resolve("feedback-" + day + ".log");
        requireSafeFilePath(file);

        byte[] existing = Files.exists(file, LinkOption.NOFOLLOW_LINKS)
                ? SafeFileIO.readRegularFileNoFollow(file, MAX_DAILY_FILE_BYTES) : new byte[0];
        if (existing.length > 0 && existing[existing.length - 1] != '\n') {
            throw new IOException("Feedback log has an incomplete final record; refusing to append.");
        }
        long count = countCompleteRecords(existing);
        if (count >= MAX_DAILY_ENTRIES) throw new IOException("Daily feedback entry limit reached.");

        String encoded = Base64.getEncoder().encodeToString(message.getBytes(StandardCharsets.UTF_8));
        String safeName = playerName == null ? "Unknown" : playerName.replace("|", "_")
                .replace('\n', '_').replace('\r', '_');
        String safeType = "bad".equals(type) ? "bad" : "good";
        String line = Instant.now().toString() + "|" + safeType + "|" + playerId + "|"
                + safeName + "|" + encoded + System.lineSeparator();
        byte[] data = line.getBytes(StandardCharsets.UTF_8);
        if (existing.length + data.length > MAX_DAILY_FILE_BYTES) {
            throw new IOException("Daily feedback storage limit reached.");
        }

        requireSafeFilePath(file);
        try (FileChannel channel = FileChannel.open(file, StandardOpenOption.CREATE,
                StandardOpenOption.WRITE, StandardOpenOption.APPEND, LinkOption.NOFOLLOW_LINKS)) {
            long currentSize = channel.size();
            if (currentSize + data.length > MAX_DAILY_FILE_BYTES) {
                throw new IOException("Daily feedback storage limit reached.");
            }
            ByteBuffer buffer = ByteBuffer.wrap(data);
            while (buffer.hasRemaining()) channel.write(buffer);
            channel.force(true);
        }
    }

    private static void requireSafeDirectoryPath(Path directory) throws IOException {
        Path current = directory.toAbsolutePath().normalize();
        while (current != null) {
            if (Files.isSymbolicLink(current)) {
                throw new IOException("Feedback directory contains a symbolic link.");
            }
            if (Files.exists(current, LinkOption.NOFOLLOW_LINKS)
                    && !Files.isDirectory(current, LinkOption.NOFOLLOW_LINKS)) {
                throw new IOException("Feedback directory contains a non-directory component.");
            }
            current = current.getParent();
        }
    }

    private static void requireSafeFilePath(Path file) throws IOException {
        requireSafeDirectoryPath(file.toAbsolutePath().normalize().getParent());
        if (Files.isSymbolicLink(file)
                || (Files.exists(file, LinkOption.NOFOLLOW_LINKS)
                && !Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS))) {
            throw new IOException("Feedback log path is not a safe regular file.");
        }
    }

    static long countCompleteRecords(byte[] existing) throws IOException {
        if (existing == null || existing.length == 0) return 0L;
        if (existing[existing.length - 1] != '\n') {
            throw new IOException("Feedback log has an incomplete final record.");
        }
        long count = 0L;
        for (byte value : existing) if (value == '\n') count++;
        return count;
    }

    static String decodeUtf8Strict(byte[] bytes) throws IOException {
        try {
            return StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(bytes)).toString();
        } catch (CharacterCodingException malformed) {
            throw new IOException("Feedback log is not valid UTF-8.", malformed);
        }
    }

    private void reviewRecent(CommandSender sender) {
        Path directory = plugin.getDataFolder().toPath().resolve("feedback");
        if (!Files.isDirectory(directory, LinkOption.NOFOLLOW_LINKS) || Files.isSymbolicLink(directory)) {
            sender.sendMessage("§7No feedback has been received yet.");
            return;
        }
        try {
            requireSafeDirectoryPath(directory);
            try (var files = Files.list(directory)) {
            List<Path> logs = files.filter(path -> path.getFileName().toString().matches("feedback-[0-9]{4}-[0-9]{2}-[0-9]{2}\\.log"))
                    .sorted(java.util.Comparator.reverseOrder()).limit(7).toList();
            List<String> recent = new ArrayList<>();
            for (Path log : logs) {
                if (Files.isSymbolicLink(log) || !Files.isRegularFile(log, LinkOption.NOFOLLOW_LINKS)) continue;
                String decoded = decodeUtf8Strict(SafeFileIO.readRegularFileNoFollow(log, MAX_DAILY_FILE_BYTES));
                List<String> lines = decoded.lines().toList();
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
                try { message = decodeUtf8Strict(Base64.getDecoder().decode(parts[4])); }
                catch (IllegalArgumentException | IOException invalid) { message = "[unreadable feedback entry]"; }
                sender.sendMessage(("bad".equals(parts[1]) ? "§c[ISSUE] " : "§a[PRAISE] ")
                        + "§f" + parts[3] + " §8• §7" + parts[0] + " §8— §f" + message);
            }
            }
        } catch (IOException | RuntimeException failure) {
            plugin.getLogger().warning("[Feedback] Could not read recent submissions: " + failure.getMessage());
            sender.sendMessage("§cFeedback review is temporarily unavailable.");
        }
    }
}
