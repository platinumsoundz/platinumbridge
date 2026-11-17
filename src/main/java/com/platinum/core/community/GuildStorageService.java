package com.platinum.core.community;

import com.platinum.config.AtomicConfigStore;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.Objects;
import java.util.UUID;

/** Durable, member-scoped shared item storage for each guild. */
public final class GuildStorageService {
    private static final int SCHEMA_VERSION = 1;
    private static final int INVENTORY_SIZE = 54;
    private static final long MAXIMUM_FILE_BYTES = 8L * 1024L * 1024L;

    private final CommunityService community;
    private final File file;

    public GuildStorageService(File dataFolder, CommunityService community) {
        this.community = Objects.requireNonNull(community, "community");
        this.file = new File(Objects.requireNonNull(dataFolder, "dataFolder"),
                "community/guild-storage.yml");
    }

    /** Opens storage only for a current guild member and binds the view to that member. */
    public synchronized Inventory open(Player member) {
        requirePrimaryThread();
        if (member == null) throw new IllegalArgumentException("A guild member is required.");
        CommunityService.GuildInfo guild = community.guildInfo(member.getUniqueId());
        if (guild == null || !GuildRoleRules.canAccessStorage(guild.role())) {
            throw new IllegalStateException("Only current guild members can access guild storage.");
        }
        YamlConfiguration yaml = load();
        Holder holder = new Holder(guild.id(), member.getUniqueId());
        Inventory inventory = Bukkit.createInventory(holder, INVENTORY_SIZE,
                Component.text(guild.name() + " • Shared Storage"));
        holder.inventory = inventory;
        String root = "guilds." + guild.id() + ".slots.";
        for (int slot = 0; slot < INVENTORY_SIZE; slot++) {
            String path = root + slot;
            if (!yaml.contains(path)) continue;
            ItemStack item = yaml.getItemStack(path);
            if (item == null || item.getType().isAir() || item.getAmount() < 1) {
                throw new IllegalStateException("Guild storage contains an invalid item entry; access is held to protect stored items.");
            }
            inventory.setItem(slot, item.clone());
        }
        return inventory;
    }

    /** Rechecks the viewer on every inventory interaction so removed members lose access immediately. */
    public boolean canUse(Player viewer, Holder holder) {
        if (viewer == null || holder == null
                || !viewer.getUniqueId().equals(holder.viewerId)) return false;
        UUID currentGuild = community.guildId(viewer.getUniqueId());
        return holder.guildId.equals(currentGuild);
    }

    /** Saves the exact inventory bound to its original viewer after the inventory closes. */
    public synchronized boolean saveOnClose(Player viewer, Inventory inventory) {
        requirePrimaryThread();
        if (viewer == null || inventory == null
                || !(inventory.getHolder() instanceof Holder holder)
                || !viewer.getUniqueId().equals(holder.viewerId)
                || holder.inventory != inventory || inventory.getSize() != INVENTORY_SIZE) return false;
        YamlConfiguration yaml = load();
        String root = "guilds." + holder.guildId + ".slots";
        yaml.set(root, null);
        for (int slot = 0; slot < INVENTORY_SIZE; slot++) {
            ItemStack item = inventory.getItem(slot);
            if (item == null || item.getType().isAir()) continue;
            yaml.set(root + "." + slot, item.clone());
        }
        yaml.set("schema-version", SCHEMA_VERSION);
        try {
            AtomicConfigStore.save(file, yaml);
            return true;
        } catch (IOException | RuntimeException failure) {
            throw new IllegalStateException("Guild storage could not be saved safely; the previous saved contents were retained.", failure);
        }
    }

    private YamlConfiguration load() {
        Path path = file.toPath().toAbsolutePath().normalize();
        if (!isSafePath(path)) throw new IllegalStateException("Guild storage path is unsafe; access is disabled.");
        YamlConfiguration yaml = new YamlConfiguration();
        if (!Files.exists(path, LinkOption.NOFOLLOW_LINKS)) {
            yaml.set("schema-version", SCHEMA_VERSION);
            return yaml;
        }
        try {
            if (!Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS)
                    || Files.size(path) > MAXIMUM_FILE_BYTES) {
                throw new IOException("Guild storage file is not a bounded regular file.");
            }
            yaml.load(file);
            if (yaml.getInt("schema-version", -1) != SCHEMA_VERSION) {
                throw new IOException("Unsupported guild storage schema version.");
            }
            return yaml;
        } catch (IOException | InvalidConfigurationException failure) {
            throw new IllegalStateException("Guild storage could not be read safely; no changes were saved.", failure);
        }
    }

    private static boolean isSafePath(Path path) {
        Path current = path;
        boolean first = true;
        while (current != null) {
            if (Files.isSymbolicLink(current)) return false;
            if (Files.exists(current, LinkOption.NOFOLLOW_LINKS)) {
                if (first && !Files.isRegularFile(current, LinkOption.NOFOLLOW_LINKS)) return false;
                if (!first && !Files.isDirectory(current, LinkOption.NOFOLLOW_LINKS)) return false;
            }
            first = false;
            current = current.getParent();
        }
        return true;
    }

    private static void requirePrimaryThread() {
        if (!Bukkit.isPrimaryThread()) {
            throw new IllegalStateException("Guild storage inventories must be accessed on the server thread.");
        }
    }

    public static final class Holder implements InventoryHolder {
        private final UUID guildId;
        private final UUID viewerId;
        private Inventory inventory;

        private Holder(UUID guildId, UUID viewerId) {
            this.guildId = guildId;
            this.viewerId = viewerId;
        }

        public UUID guildId() { return guildId; }
        public UUID viewerId() { return viewerId; }

        @Override public Inventory getInventory() { return inventory; }
    }
}
