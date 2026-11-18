package com.platinum.core.community;

import com.platinum.Platinum;
import com.platinum.config.AtomicConfigStore;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/** Durable faction membership and leadership foundation. Territory protection is owned by PropertyService. */
public final class FactionService {
    private static final int SCHEMA_VERSION = 1;
    private static final int MAXIMUM_FACTIONS = 10_000;
    private static final int MAXIMUM_MEMBERS = 100;
    private static final long MAXIMUM_FILE_BYTES = 8L * 1024L * 1024L;

    public record FactionInfo(UUID id, String name, UUID owner, String role, int memberCount) { }

    private final Platinum plugin;
    private final File file;

    public FactionService(Platinum plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "community/factions.yml");
    }

    public synchronized FactionInfo factionInfo(UUID member) {
        if (member == null) return null;
        YamlConfiguration yaml = load();
        ConfigurationSection factions = yaml.getConfigurationSection("factions");
        if (factions == null) return null;
        FactionInfo found = null;
        for (String id : factions.getKeys(false)) {
            String path = "factions." + id;
            if (!yaml.getStringList(path + ".members").contains(member.toString())) continue;
            if (found != null) return null;
            try {
                UUID factionId = UUID.fromString(id);
                UUID owner = UUID.fromString(yaml.getString(path + ".owner", ""));
                String role = GuildRoleRules.normalize(yaml.getString(path + ".roles." + member,
                        owner.equals(member) ? "owner" : "member"));
                found = new FactionInfo(factionId, yaml.getString(path + ".name", "Faction"),
                        owner, role, yaml.getStringList(path + ".members").size());
            } catch (IllegalArgumentException corrupt) {
                plugin.getLogger().severe("Faction membership data is invalid for " + id + "; access is denied.");
                return null;
            }
        }
        return found;
    }

    public synchronized List<UUID> allFactionIds() {
        ConfigurationSection factions = load().getConfigurationSection("factions");
        if (factions == null) return List.of();
        List<UUID> result = new ArrayList<>();
        for (String value : factions.getKeys(false))
            try { result.add(UUID.fromString(value)); } catch (IllegalArgumentException ignored) { }
        return List.copyOf(result);
    }

    public synchronized FactionInfo infoById(UUID factionId) {
        if (factionId == null) return null;
        YamlConfiguration yaml = load();
        String root = "factions." + factionId;
        if (!yaml.contains(root + ".owner")) return null;
        try {
            UUID owner = UUID.fromString(yaml.getString(root + ".owner", ""));
            FactionInfo info = factionInfo(owner);
            return info != null && factionId.equals(info.id()) ? info : null;
        } catch (IllegalArgumentException corrupt) {
            return null;
        }
    }

    public synchronized UUID ownerId(UUID factionId) {
        FactionInfo info = infoById(factionId);
        return info == null ? null : info.owner();
    }

    public synchronized String nameById(UUID factionId) {
        FactionInfo info = infoById(factionId);
        return info == null ? null : info.name();
    }

    public synchronized UUID factionId(UUID member) {
        FactionInfo info = factionInfo(member);
        return info == null ? null : info.id();
    }

    public synchronized List<UUID> members(UUID factionId) {
        if (factionId == null) return List.of();
        List<UUID> result = new ArrayList<>();
        for (String value : load().getStringList("factions." + factionId + ".members")) {
            try { result.add(UUID.fromString(value)); }
            catch (IllegalArgumentException corrupt) {
                plugin.getLogger().severe("Invalid faction member ID in " + factionId + "; membership access is held.");
                return List.of();
            }
        }
        return List.copyOf(result);
    }

    public synchronized boolean isMember(UUID factionId, UUID playerId) {
        return factionId != null && playerId != null && members(factionId).contains(playerId);
    }

    public synchronized boolean hasAnyMembership(UUID playerId) {
        if (playerId == null) return false;
        YamlConfiguration yaml = load();
        ConfigurationSection factions = yaml.getConfigurationSection("factions");
        if (factions == null) return false;
        String member = playerId.toString();
        for (String id : factions.getKeys(false))
            if (yaml.getStringList("factions." + id + ".members").contains(member)) return true;
        return false;
    }

    public synchronized boolean create(Player actor, String name) {
        requirePrimaryThread();
        if (actor == null || hasAnyMembership(actor.getUniqueId())) return false;
        String clean = cleanName(name);
        if (clean == null) return false;
        YamlConfiguration yaml = copy();
        ConfigurationSection factions = yaml.getConfigurationSection("factions");
        if (factions != null && factions.getKeys(false).size() >= MAXIMUM_FACTIONS) return false;
        if (factions != null) {
            for (String id : factions.getKeys(false)) {
                if (clean.equalsIgnoreCase(yaml.getString("factions." + id + ".name", ""))) return false;
            }
        }
        String id = UUID.randomUUID().toString();
        String root = "factions." + id;
        yaml.set(root + ".name", clean);
        yaml.set(root + ".owner", actor.getUniqueId().toString());
        yaml.set(root + ".members", List.of(actor.getUniqueId().toString()));
        yaml.set(root + ".roles." + actor.getUniqueId(), "owner");
        return save(yaml, actor, "faction.create", id);
    }

    public synchronized boolean invite(Player inviter, UUID target) {
        requirePrimaryThread();
        if (inviter == null || target == null || target.equals(inviter.getUniqueId())
                || hasAnyMembership(target)) return false;
        FactionInfo faction = factionInfo(inviter.getUniqueId());
        if (faction == null || !GuildRoleRules.canInvite(faction.role())
                || faction.memberCount() >= MAXIMUM_MEMBERS
                || !plugin.getCommunityModule().service().mayInteract(faction.owner(), target)) return false;
        YamlConfiguration yaml = copy();
        String path = "invites." + target;
        List<String> invites = new ArrayList<>(yaml.getStringList(path));
        String id = faction.id().toString();
        if (invites.contains(id) || invites.size() >= 50) return false;
        invites.add(id);
        yaml.set(path, invites);
        return save(yaml, inviter, "faction.invite", target.toString());
    }

    public synchronized List<UUID> pendingInvites(UUID playerId) {
        if (playerId == null || hasAnyMembership(playerId)) return List.of();
        List<UUID> result = new ArrayList<>();
        for (String value : load().getStringList("invites." + playerId)) {
            try {
                UUID factionId=UUID.fromString(value);
                UUID owner=ownerId(factionId);
                if(owner!=null&&plugin.getCommunityModule().service().mayInteract(playerId,owner))
                    result.add(factionId);
            } catch (IllegalArgumentException ignored) { }
        }
        return List.copyOf(result);
    }

    public synchronized boolean acceptInvite(Player actor, UUID factionId) {
        requirePrimaryThread();
        if (actor == null || factionId == null || hasAnyMembership(actor.getUniqueId())
                || !plugin.getCommunityModule().service().mayInteract(actor.getUniqueId(), ownerId(factionId))) return false;
        YamlConfiguration yaml = copy();
        String invitesPath = "invites." + actor.getUniqueId();
        List<String> invites = new ArrayList<>(yaml.getStringList(invitesPath));
        String id = factionId.toString();
        String root = "factions." + id;
        List<String> members = new ArrayList<>(yaml.getStringList(root + ".members"));
        if (!invites.remove(id) || members.isEmpty() || members.contains(actor.getUniqueId().toString())
                || members.size() >= MAXIMUM_MEMBERS || !yaml.contains(root + ".owner")) return false;
        members.add(actor.getUniqueId().toString());
        yaml.set(invitesPath, invites);
        yaml.set(root + ".members", members);
        yaml.set(root + ".roles." + actor.getUniqueId(), "member");
        return save(yaml, actor, "faction.join", id);
    }

    public synchronized boolean setOfficer(Player owner, UUID target) {
        requirePrimaryThread();
        if (owner == null || target == null || target.equals(owner.getUniqueId())) return false;
        FactionInfo faction = factionInfo(owner.getUniqueId());
        if (faction == null || !GuildRoleRules.canManageRanks(faction.role())
                || !isMember(faction.id(), target)) return false;
        YamlConfiguration yaml = copy();
        String path = "factions." + faction.id() + ".roles." + target;
        String role = GuildRoleRules.normalize(yaml.getString(path, "member"));
        yaml.set(path, "officer".equals(role) ? "member" : "officer");
        return save(yaml, owner, "faction.rank", target.toString());
    }

    public synchronized boolean transferLeadership(Player owner, UUID target) {
        return owner != null && transferLeadership(owner, target, factionId(owner.getUniqueId()));
    }

    public synchronized boolean transferLeadership(Player owner, UUID target, UUID expectedFactionId) {
        requirePrimaryThread();
        if (owner == null || target == null || expectedFactionId == null
                || target.equals(owner.getUniqueId())) return false;
        FactionInfo faction = factionInfo(owner.getUniqueId());
        if (faction == null || !expectedFactionId.equals(faction.id())
                || !faction.owner().equals(owner.getUniqueId())
                || !isMember(faction.id(), target)) return false;
        YamlConfiguration yaml = copy();
        String root = "factions." + faction.id();
        List<String> members = new ArrayList<>(yaml.getStringList(root + ".members"));
        if (!members.contains(owner.getUniqueId().toString()) || !members.contains(target.toString())) return false;
        for (String member : members) {
            String role = GuildRoleRules.roleAfterLeadershipTransfer(member,
                    owner.getUniqueId().toString(), target.toString(),
                    yaml.getString(root + ".roles." + member, "member"));
            yaml.set(root + ".roles." + member, role);
        }
        yaml.set(root + ".owner", target.toString());
        return save(yaml, owner, "faction.leadership.transfer", target.toString());
    }

    public synchronized boolean leave(Player actor) {
        return actor != null && leave(actor, factionId(actor.getUniqueId()));
    }

    public synchronized boolean leave(Player actor, UUID expectedFactionId) {
        requirePrimaryThread();
        if (actor == null || expectedFactionId == null) return false;
        FactionInfo faction = factionInfo(actor.getUniqueId());
        if (faction == null || !expectedFactionId.equals(faction.id())) return false;
        YamlConfiguration yaml = copy();
        String root = "factions." + faction.id();
        List<String> members = new ArrayList<>(yaml.getStringList(root + ".members"));
        if (!members.remove(actor.getUniqueId().toString())) return false;
        yaml.set(root + ".roles." + actor.getUniqueId(), null);
        if (members.isEmpty()) {
            if (hasTerritory(faction.id())) return false;
            yaml.set(root, null);
        } else {
            if (faction.owner().equals(actor.getUniqueId())) {
                String successor = members.stream()
                        .filter(id -> "officer".equals(GuildRoleRules.normalize(yaml.getString(root + ".roles." + id, "member"))))
                        .findFirst().orElse(members.get(0));
                yaml.set(root + ".owner", successor);
                yaml.set(root + ".roles." + successor, "owner");
            }
            yaml.set(root + ".members", members);
        }
        return save(yaml, actor, "faction.leave", faction.id().toString());
    }

    /** PropertyService calls this before allowing the final member to disband a faction. */
    public boolean hasTerritory(UUID factionId) {
        try {
            return plugin.getPropertyModule().service().hasFactionTerritory(factionId);
        } catch (RuntimeException unavailable) {
            return true;
        }
    }

    private boolean save(YamlConfiguration yaml, Player actor, String action, String target) {
        yaml.set("schema-version", SCHEMA_VERSION);
        try {
            AtomicConfigStore.save(file, yaml);
        } catch (IOException | RuntimeException failure) {
            plugin.getLogger().severe("Faction data could not be saved; no success was reported: " + failure.getMessage());
            return false;
        }
        try {
            if (plugin.getAuditModule() != null && plugin.getAuditModule().audit() != null) {
                plugin.getAuditModule().audit().record(actor.getName(), actor.getUniqueId(),
                        action, target, "SUCCESS", "Faction data committed.");
            }
        } catch (RuntimeException failure) {
            plugin.getLogger().warning("Faction audit failed after commit: " + failure.getMessage());
        }
        return true;
    }

    private YamlConfiguration copy() {
        YamlConfiguration yaml = load();
        YamlConfiguration copy = new YamlConfiguration();
        try { copy.loadFromString(yaml.saveToString()); }
        catch (InvalidConfigurationException impossible) {
            throw new IllegalStateException("Faction data could not be copied safely.", impossible);
        }
        return copy;
    }

    private YamlConfiguration load() {
        Path path = file.toPath().toAbsolutePath().normalize();
        if (!safePath(path)) throw new IllegalStateException("Faction data path is unsafe; access is disabled.");
        YamlConfiguration yaml = new YamlConfiguration();
        if (!Files.exists(path, LinkOption.NOFOLLOW_LINKS)) {
            yaml.set("schema-version", SCHEMA_VERSION);
            return yaml;
        }
        try {
            if (!Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS)
                    || Files.size(path) > MAXIMUM_FILE_BYTES) throw new IOException("Faction file is not a bounded regular file.");
            yaml.load(file);
            if (yaml.getInt("schema-version", -1) != SCHEMA_VERSION) throw new IOException("Unsupported faction schema.");
            ConfigurationSection factions = yaml.getConfigurationSection("factions");
            if (factions != null && factions.getKeys(false).size() > MAXIMUM_FACTIONS)
                throw new IOException("Faction count exceeds the safety limit.");
            return yaml;
        } catch (IOException | InvalidConfigurationException failure) {
            throw new IllegalStateException("Faction data is invalid; no changes were made.", failure);
        }
    }

    private static boolean safePath(Path path) {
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

    private static String cleanName(String name) {
        if (name == null) return null;
        String clean = name.replaceAll("[\\p{Cntrl}]", " ").trim();
        return clean.isBlank() || clean.length() > 24 ? null : clean;
    }

    private static void requirePrimaryThread() {
        if (!Bukkit.isPrimaryThread()) throw new IllegalStateException("Faction data must be accessed on the server thread.");
    }
}
