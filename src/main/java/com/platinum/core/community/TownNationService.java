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
import java.util.UUID;

/** Durable town membership, nation membership and elected leadership foundation. */
public final class TownNationService {
    private static final int SCHEMA_VERSION = 1;
    private static final int MAXIMUM_TOWNS = 10_000;
    private static final int MAXIMUM_TOWN_MEMBERS = 100;
    private static final int MAXIMUM_NATION_TOWNS = 100;
    private static final long MAXIMUM_FILE_BYTES = 8L * 1024L * 1024L;
    private static final long ELECTION_DURATION_MILLIS = 300_000L;

    public record TownInfo(UUID id, String name, UUID mayor, String role, int memberCount, UUID nationId) { }
    public record NationInfo(UUID id, String name, UUID owner, int townCount, boolean leader) { }

    private final Platinum plugin;
    private final File file;

    public TownNationService(Platinum plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "community/settlements.yml");
    }

    public synchronized TownInfo townInfo(UUID playerId) {
        if (playerId == null) return null;
        YamlConfiguration yaml = load();
        ConfigurationSection towns = yaml.getConfigurationSection("towns");
        if (towns == null) return null;
        TownInfo found = null;
        for (String id : towns.getKeys(false)) {
            String root = "towns." + id;
            if (!yaml.getStringList(root + ".members").contains(playerId.toString())) continue;
            if (found != null) return null;
            try {
                UUID townId = UUID.fromString(id);
                UUID mayor = UUID.fromString(yaml.getString(root + ".mayor", ""));
                if (!yaml.getStringList(root + ".members").contains(mayor.toString())) return null;
                String nationRaw = yaml.getString(root + ".nation-id");
                UUID nationId = nationRaw == null ? null : UUID.fromString(nationRaw);
                String role = GuildRoleRules.normalize(yaml.getString(root + ".roles." + playerId,
                        mayor.equals(playerId) ? "owner" : "member"));
                found = new TownInfo(townId, yaml.getString(root + ".name", "Town"),
                        mayor, role, yaml.getStringList(root + ".members").size(), nationId);
            } catch (IllegalArgumentException corrupt) {
                plugin.getLogger().severe("Town membership is invalid for " + id + "; access is denied.");
                return null;
            }
        }
        return found;
    }

    public synchronized NationInfo nationInfo(UUID playerId) {
        TownInfo town = townInfo(playerId);
        if (town == null || town.nationId() == null) return null;
        NationInfo nation = nationInfoById(town.nationId());
        if (nation == null || !nationTownIdsById(town.nationId()).contains(town.id())) return null;
        return new NationInfo(nation.id(), nation.name(), nation.owner(), nation.townCount(),
                nation.owner().equals(playerId));
    }

    /** Returns a nation only while its owner and at least one linked member town remain valid. */
    public synchronized NationInfo nationInfoById(UUID nationId) {
        if (nationId == null) return null;
        YamlConfiguration yaml = load();
        String root = "nations." + nationId;
        if (!yaml.contains(root + ".owner")) return null;
        try {
            UUID owner = UUID.fromString(yaml.getString(root + ".owner", ""));
            List<String> memberTowns = yaml.getStringList(root + ".towns");
            long validTownCount = memberTowns.stream()
                    .filter(townId -> isValidNationTown(yaml, nationId, townId))
                    .distinct().count();
            if (validTownCount == 0 || !isCurrentNationOwner(yaml, nationId, owner)) return null;
            return new NationInfo(nationId, yaml.getString(root + ".name", "Nation"),
                    owner, Math.toIntExact(validTownCount), false);
        } catch (IllegalArgumentException | ArithmeticException corrupt) {
            plugin.getLogger().severe("Nation ownership data is invalid for " + nationId + ".");
            return null;
        }
    }

    public synchronized List<UUID> allTownIds() {
        ConfigurationSection towns = load().getConfigurationSection("towns");
        if (towns == null) return List.of();
        List<UUID> result = new ArrayList<>();
        for (String value : towns.getKeys(false))
            try { result.add(UUID.fromString(value)); } catch (IllegalArgumentException ignored) { }
        return List.copyOf(result);
    }

    public synchronized List<UUID> allNationIds() {
        ConfigurationSection nations = load().getConfigurationSection("nations");
        if (nations == null) return List.of();
        List<UUID> result = new ArrayList<>();
        for (String value : nations.getKeys(false))
            try { result.add(UUID.fromString(value)); } catch (IllegalArgumentException ignored) { }
        return List.copyOf(result);
    }

    public synchronized List<UUID> nationTownIdsById(UUID nationId) {
        if (nationInfoById(nationId) == null) return List.of();
        YamlConfiguration yaml = load();
        List<UUID> result = new ArrayList<>();
        for (String value : yaml.getStringList("nations." + nationId + ".towns")) {
            if (!isValidNationTown(yaml, nationId, value)) continue;
            try {
                UUID townId = UUID.fromString(value);
                if (!result.contains(townId)) result.add(townId);
            } catch (IllegalArgumentException ignored) { }
        }
        return List.copyOf(result);
    }

    public synchronized List<UUID> townMembersById(UUID townId) {
        if (!isValidTown(townId)) return List.of();
        List<UUID> result = new ArrayList<>();
        for (String value : load().getStringList("towns." + townId + ".members"))
            try {
                UUID member = UUID.fromString(value);
                if (!result.contains(member)) result.add(member);
            } catch (IllegalArgumentException ignored) { }
        return List.copyOf(result);
    }

    public synchronized String townNameById(UUID townId) {
        return townId == null ? null : load().getString("towns." + townId + ".name");
    }

    public synchronized UUID townMayorById(UUID townId) {
        if (townId == null) return null;
        try { return UUID.fromString(load().getString("towns." + townId + ".mayor", "")); }
        catch (IllegalArgumentException invalid) { return null; }
    }

    /** A town is authoritative only while its recorded mayor remains a member. */
    public synchronized boolean isValidTown(UUID townId) {
        if (townId == null) return false;
        YamlConfiguration yaml = load();
        String root = "towns." + townId;
        try {
            UUID mayor = UUID.fromString(yaml.getString(root + ".mayor", ""));
            return yaml.contains(root + ".name") && isValidTownMayor(yaml, townId, mayor);
        } catch (IllegalArgumentException invalid) {
            return false;
        }
    }

    public synchronized List<UUID> nationTownIds(UUID playerId) {
        TownInfo town = townInfo(playerId);
        return town == null || town.nationId() == null ? List.of()
                : List.copyOf(load().getStringList("nations." + town.nationId() + ".towns").stream()
                        .map(value -> { try { return UUID.fromString(value); } catch (IllegalArgumentException ignored) { return null; } })
                        .filter(java.util.Objects::nonNull).toList());
    }

    public synchronized String nationNameById(UUID nationId) {
        return nationId == null ? null : load().getString("nations." + nationId + ".name");
    }

    public synchronized UUID nationOwnerById(UUID nationId) {
        if (nationId == null) return null;
        try { return UUID.fromString(load().getString("nations." + nationId + ".owner", "")); }
        catch (IllegalArgumentException invalid) { return null; }
    }

    public synchronized List<UUID> townMembers(UUID playerId) {
        TownInfo town = townInfo(playerId);
        if (town == null) return List.of();
        List<UUID> result = new ArrayList<>();
        for (String value : load().getStringList("towns." + town.id() + ".members"))
            try { result.add(UUID.fromString(value)); } catch (IllegalArgumentException ignored) { }
        return List.copyOf(result);
    }

    public synchronized List<UUID> nationTownMayors(UUID playerId) {
        TownInfo town = townInfo(playerId);
        if (town == null || town.nationId() == null) return List.of();
        List<UUID> result = new ArrayList<>();
        YamlConfiguration yaml = load();
        for (String townId : yaml.getStringList("nations." + town.nationId() + ".towns")) {
            if (!isValidNationTown(yaml, town.nationId(), townId)) continue;
            try {
                String mayor = yaml.getString("towns." + townId + ".mayor", "");
                result.add(UUID.fromString(mayor));
            } catch (IllegalArgumentException ignored) { }
        }
        return List.copyOf(result);
    }

    public synchronized List<UUID> pendingNationInvites(UUID playerId) {
        TownInfo town = townInfo(playerId);
        if (town == null || !town.mayor().equals(playerId) || town.nationId() != null) return List.of();
        List<UUID> result = new ArrayList<>();
        YamlConfiguration yaml=load();
        for (String value : yaml.getStringList("nation-invites." + town.id())) {
            try {
                UUID nationId=UUID.fromString(value);
                UUID owner=UUID.fromString(yaml.getString("nations."+nationId+".owner",""));
                if(yaml.contains("nations."+nationId+".owner")
                        && isCurrentNationOwner(yaml, nationId, owner)
                        && plugin.getCommunityModule().service().mayInteract(playerId,owner))
                    result.add(nationId);
            } catch (IllegalArgumentException ignored) { }
        }
        return List.copyOf(result);
    }

    public synchronized long townElectionEndsAt(UUID playerId) {
        TownInfo town = townInfo(playerId);
        return town == null ? 0L : load().getLong("towns." + town.id() + ".election.ends-at", 0L);
    }

    public synchronized long nationElectionEndsAt(UUID playerId) {
        TownInfo town = townInfo(playerId);
        return town == null || town.nationId() == null ? 0L
                : load().getLong("nations." + town.nationId() + ".election.ends-at", 0L);
    }

    public synchronized boolean hasAnyTownMembership(UUID playerId) {
        if (playerId == null) return false;
        YamlConfiguration yaml = load();
        ConfigurationSection towns = yaml.getConfigurationSection("towns");
        if (towns == null) return false;
        String member = playerId.toString();
        for (String id : towns.getKeys(false))
            if (yaml.getStringList("towns." + id + ".members").contains(member)) return true;
        return false;
    }

    public synchronized boolean createTown(Player actor, String name) {
        requirePrimaryThread();
        if (actor == null || hasAnyTownMembership(actor.getUniqueId())) return false;
        String clean = cleanName(name);
        if (clean == null) return false;
        YamlConfiguration yaml = copy();
        ConfigurationSection towns = yaml.getConfigurationSection("towns");
        if (towns != null && towns.getKeys(false).size() >= MAXIMUM_TOWNS) return false;
        if (towns != null) for (String id : towns.getKeys(false))
            if (clean.equalsIgnoreCase(yaml.getString("towns." + id + ".name", ""))) return false;
        String id = UUID.randomUUID().toString(), root = "towns." + id;
        yaml.set(root + ".name", clean);
        yaml.set(root + ".mayor", actor.getUniqueId().toString());
        yaml.set(root + ".members", List.of(actor.getUniqueId().toString()));
        yaml.set(root + ".roles." + actor.getUniqueId(), "owner");
        return save(yaml, actor, "town.create", id);
    }

    public synchronized boolean inviteTownMember(Player inviter, UUID target) {
        requirePrimaryThread();
        if (inviter == null || target == null || target.equals(inviter.getUniqueId())
                || hasAnyTownMembership(target)) return false;
        TownInfo town = townInfo(inviter.getUniqueId());
        if (town == null || !GuildRoleRules.canInvite(town.role())
                || town.memberCount() >= MAXIMUM_TOWN_MEMBERS
                || !plugin.getCommunityModule().service().mayInteract(town.mayor(), target)) return false;
        YamlConfiguration yaml = copy();
        String path = "town-invites." + target;
        List<String> invites = new ArrayList<>(yaml.getStringList(path));
        if (invites.contains(town.id().toString()) || invites.size() >= 50) return false;
        invites.add(town.id().toString());
        yaml.set(path, invites);
        return save(yaml, inviter, "town.invite", target.toString());
    }

    public synchronized List<UUID> pendingTownInvites(UUID playerId) {
        if (playerId == null || hasAnyTownMembership(playerId)) return List.of();
        List<UUID> result = new ArrayList<>();
        YamlConfiguration yaml=load();
        for (String value : yaml.getStringList("town-invites." + playerId)) {
            try {
                UUID townId=UUID.fromString(value);
                UUID mayor=UUID.fromString(yaml.getString("towns."+townId+".mayor",""));
                if(yaml.contains("towns."+townId+".mayor")
                        && isValidTownMayor(yaml, townId, mayor)
                        && plugin.getCommunityModule().service().mayInteract(playerId,mayor))
                    result.add(townId);
            } catch (IllegalArgumentException ignored) { }
        }
        return List.copyOf(result);
    }

    public synchronized boolean acceptTownInvite(Player actor, UUID townId) {
        requirePrimaryThread();
        if (actor == null || townId == null || hasAnyTownMembership(actor.getUniqueId())) return false;
        YamlConfiguration yaml = copy();
        String invitePath = "town-invites." + actor.getUniqueId();
        List<String> invites = new ArrayList<>(yaml.getStringList(invitePath));
        String root = "towns." + townId;
        List<String> members = new ArrayList<>(yaml.getStringList(root + ".members"));
        final UUID townMayor;
        try { townMayor = UUID.fromString(yaml.getString(root + ".mayor", "")); }
        catch (IllegalArgumentException invalid) { return false; }
        if (!isValidTownMayor(yaml, townId, townMayor)
                || !plugin.getCommunityModule().service().mayInteract(actor.getUniqueId(), townMayor)) return false;
        if (!invites.remove(townId.toString()) || members.isEmpty()
                || members.contains(actor.getUniqueId().toString())
                || members.size() >= MAXIMUM_TOWN_MEMBERS) return false;
        members.add(actor.getUniqueId().toString());
        yaml.set(invitePath, invites);
        yaml.set(root + ".members", members);
        yaml.set(root + ".roles." + actor.getUniqueId(), "member");
        return save(yaml, actor, "town.join", townId.toString());
    }

    public synchronized boolean leaveTown(Player actor) {
        return leaveTown(actor, null);
    }

    /** Leaves only the town represented by the confirmation snapshot when an expected ID is supplied. */
    public synchronized boolean leaveTown(Player actor, UUID expectedTownId) {
        requirePrimaryThread();
        if (actor == null) return false;
        TownInfo town = townInfo(actor.getUniqueId());
        if (town == null || (expectedTownId != null && !town.id().equals(expectedTownId))) return false;
        YamlConfiguration yaml = copy();
        String root = "towns." + town.id();
        List<String> members = new ArrayList<>(yaml.getStringList(root + ".members"));
        if (!members.remove(actor.getUniqueId().toString())) return false;
        yaml.set(root + ".roles." + actor.getUniqueId(), null);
        if (members.isEmpty()) {
            removeTownFromNation(yaml, town.id(), town.nationId());
            yaml.set(root, null);
        } else {
            if (town.mayor().equals(actor.getUniqueId())) {
                String successor = members.stream()
                        .filter(id -> "officer".equals(GuildRoleRules.normalize(
                                yaml.getString(root + ".roles." + id, "member"))))
                        .findFirst().orElse(members.get(0));
                yaml.set(root + ".mayor", successor);
                yaml.set(root + ".roles." + successor, "owner");
                if (town.nationId() != null
                        && yaml.getString("nations." + town.nationId() + ".owner", "").equals(actor.getUniqueId().toString()))
                    yaml.set("nations." + town.nationId() + ".owner", successor);
            }
            yaml.set(root + ".members", members);
        }
        return save(yaml, actor, "town.leave", town.id().toString());
    }

    public synchronized boolean setTownOfficer(Player mayor, UUID target) {
        requirePrimaryThread();
        if (mayor == null || target == null || target.equals(mayor.getUniqueId())) return false;
        TownInfo town = townInfo(mayor.getUniqueId());
        if (town == null || !town.mayor().equals(mayor.getUniqueId())
                || !yamlMember(town.id(), target)) return false;
        YamlConfiguration yaml = copy();
        String path = "towns." + town.id() + ".roles." + target;
        yaml.set(path, "officer".equals(GuildRoleRules.normalize(yaml.getString(path, "member")))
                ? "member" : "officer");
        return save(yaml, mayor, "town.rank", target.toString());
    }

    public synchronized boolean startTownElection(Player mayor) {
        requirePrimaryThread();
        TownInfo town = mayor == null ? null : townInfo(mayor.getUniqueId());
        if (town == null || !town.mayor().equals(mayor.getUniqueId())) return false;
        YamlConfiguration yaml = copy();
        String root = "towns." + town.id() + ".election";
        if (yaml.getLong(root + ".ends-at", 0L) > System.currentTimeMillis()) return false;
        yaml.set(root + ".ends-at", System.currentTimeMillis() + ELECTION_DURATION_MILLIS);
        yaml.set(root + ".votes", null);
        return save(yaml, mayor, "town.election.start", town.id().toString());
    }

    public synchronized boolean voteTownMayor(Player voter, UUID candidate) {
        requirePrimaryThread();
        if (voter == null || candidate == null) return false;
        TownInfo town = townInfo(voter.getUniqueId());
        if (town == null || !yamlMember(town.id(), candidate)) return false;
        YamlConfiguration yaml = copy();
        String root = "towns." + town.id() + ".election";
        long endsAt = yaml.getLong(root + ".ends-at", 0L);
        if (endsAt <= System.currentTimeMillis()) return false;
        yaml.set(root + ".votes." + voter.getUniqueId(), candidate.toString());
        return save(yaml, voter, "town.election.vote", candidate.toString());
    }

    public synchronized boolean finalizeTownElection(Player actor) {
        requirePrimaryThread();
        TownInfo town = actor == null ? null : townInfo(actor.getUniqueId());
        if (town == null || !CommunityElectionRules.mayFinalizeTownElection(
                actor.getUniqueId(), town.mayor())) return false;
        YamlConfiguration yaml = copy();
        String root = "towns." + town.id() + ".election";
        if (yaml.getLong(root + ".ends-at", 0L) <= 0L
                || System.currentTimeMillis() < yaml.getLong(root + ".ends-at", 0L)) return false;
        ConfigurationSection votes = yaml.getConfigurationSection(root + ".votes");
        if (votes == null || votes.getKeys(false).isEmpty()) {
            yaml.set(root, null);
            return save(yaml, actor, "town.election.no-result", town.id().toString());
        }
        java.util.Map<String, Integer> counts = new java.util.LinkedHashMap<>();
        List<String> currentMembers = yaml.getStringList("towns." + town.id() + ".members");
        for (String voter : votes.getKeys(false)) {
            String candidate = yaml.getString(root + ".votes." + voter, "");
            if (currentMembers.contains(voter) && currentMembers.contains(candidate))
                counts.merge(candidate, 1, Integer::sum);
        }
        String winner = CommunityElectionRules.winner(counts, town.mayor().toString());
        if (!winner.equals(town.mayor().toString()))
            yaml.set("towns." + town.id() + ".roles." + town.mayor(), "officer");
        yaml.set("towns." + town.id() + ".mayor", winner);
        yaml.set("towns." + town.id() + ".roles." + winner, "owner");
        if (town.nationId() != null
                && yaml.getString("nations." + town.nationId() + ".owner", "").equals(town.mayor().toString()))
            yaml.set("nations." + town.nationId() + ".owner", winner);
        yaml.set(root, null);
        return save(yaml, actor, "town.election.result", winner);
    }

    public synchronized boolean createNation(Player mayor, String name) {
        requirePrimaryThread();
        if (mayor == null) return false;
        TownInfo town = townInfo(mayor.getUniqueId());
        String clean = cleanName(name);
        if (town == null || !town.mayor().equals(mayor.getUniqueId())
                || town.nationId() != null || clean == null) return false;
        YamlConfiguration yaml = copy();
        ConfigurationSection nations = yaml.getConfigurationSection("nations");
        if (nations != null) for (String id : nations.getKeys(false))
            if (clean.equalsIgnoreCase(yaml.getString("nations." + id + ".name", ""))) return false;
        String id = UUID.randomUUID().toString(), root = "nations." + id;
        yaml.set(root + ".name", clean);
        yaml.set(root + ".owner", mayor.getUniqueId().toString());
        yaml.set(root + ".towns", List.of(town.id().toString()));
        yaml.set("towns." + town.id() + ".nation-id", id);
        return save(yaml, mayor, "nation.create", id);
    }

    public synchronized boolean inviteTownToNation(Player nationOwner, UUID targetTownId) {
        requirePrimaryThread();
        if (nationOwner == null || targetTownId == null) return false;
        NationInfo nation = nationInfo(nationOwner.getUniqueId());
        if (nation == null || !nation.leader() || nation.id().equals(targetTownId)) return false;
        YamlConfiguration yaml = copy();
        String townRoot = "towns." + targetTownId;
        final UUID targetMayor;
        try { targetMayor = UUID.fromString(yaml.getString(townRoot + ".mayor", "")); }
        catch (IllegalArgumentException invalid) { return false; }
        if (!isValidTownMayor(yaml, targetTownId, targetMayor)
                || !plugin.getCommunityModule().service().mayInteract(nationOwner.getUniqueId(), targetMayor)
                || yaml.getString(townRoot + ".nation-id") != null
                || yaml.getStringList("nations." + nation.id() + ".towns").contains(targetTownId.toString())
                || yaml.getStringList("nations." + nation.id() + ".towns").size() >= MAXIMUM_NATION_TOWNS) return false;
        String path = "nation-invites." + targetTownId;
        List<String> invites = new ArrayList<>(yaml.getStringList(path));
        if (invites.contains(nation.id().toString()) || invites.size() >= 50) return false;
        invites.add(nation.id().toString());
        yaml.set(path, invites);
        return save(yaml, nationOwner, "nation.invite.town", targetTownId.toString());
    }

    public synchronized boolean acceptNationInvite(Player townMayor, UUID nationId) {
        requirePrimaryThread();
        if (townMayor == null || nationId == null) return false;
        TownInfo town = townInfo(townMayor.getUniqueId());
        if (town == null || !town.mayor().equals(townMayor.getUniqueId()) || town.nationId() != null) return false;
        YamlConfiguration yaml = copy();
        String invitesPath = "nation-invites." + town.id();
        List<String> invites = new ArrayList<>(yaml.getStringList(invitesPath));
        String nationRoot = "nations." + nationId;
        final UUID nationOwner;
        try { nationOwner = UUID.fromString(yaml.getString(nationRoot + ".owner", "")); }
        catch (IllegalArgumentException invalid) { return false; }
        if (!yaml.contains(nationRoot + ".owner")
                || !isCurrentNationOwner(yaml, nationId, nationOwner)
                || !plugin.getCommunityModule().service().mayInteract(townMayor.getUniqueId(), nationOwner)) return false;
        List<String> towns = new ArrayList<>(yaml.getStringList(nationRoot + ".towns"));
        if (!invites.remove(nationId.toString()) || towns.isEmpty() || towns.size() >= MAXIMUM_NATION_TOWNS
                || towns.contains(town.id().toString())) return false;
        towns.add(town.id().toString());
        yaml.set(invitesPath, invites);
        yaml.set(nationRoot + ".towns", towns);
        yaml.set("towns." + town.id() + ".nation-id", nationId.toString());
        return save(yaml, townMayor, "nation.join", nationId.toString());
    }

    public synchronized boolean leaveNation(Player townMayor) {
        return leaveNation(townMayor, null);
    }

    /** Leaves only the nation represented by the confirmation snapshot when an expected ID is supplied. */
    public synchronized boolean leaveNation(Player townMayor, UUID expectedNationId) {
        requirePrimaryThread();
        if (townMayor == null) return false;
        TownInfo town = townInfo(townMayor.getUniqueId());
        if (town == null || !town.mayor().equals(townMayor.getUniqueId()) || town.nationId() == null
                || (expectedNationId != null && !town.nationId().equals(expectedNationId))) return false;
        YamlConfiguration yaml = copy();
        removeTownFromNation(yaml, town.id(), town.nationId());
        return save(yaml, townMayor, "nation.leave", town.nationId().toString());
    }

    public synchronized boolean startNationElection(Player nationOwner) {
        requirePrimaryThread();
        TownInfo actorTown = nationOwner == null ? null : townInfo(nationOwner.getUniqueId());
        if (actorTown == null || !actorTown.mayor().equals(nationOwner.getUniqueId())
                || actorTown.nationId() == null) return false;
        YamlConfiguration yaml = copy();
        String nationRoot = "nations." + actorTown.nationId();
        if (!CommunityElectionRules.mayManageNationElection(
                nationOwner.getUniqueId(), yaml.getString(nationRoot + ".owner", ""))) return false;
        String root = nationRoot + ".election";
        if (yaml.getLong(root + ".ends-at", 0L) > System.currentTimeMillis()) return false;
        yaml.set(root + ".ends-at", System.currentTimeMillis() + ELECTION_DURATION_MILLIS);
        yaml.set(root + ".votes", null);
        return save(yaml, nationOwner, "nation.election.start", actorTown.nationId().toString());
    }

    public synchronized boolean voteNationLeader(Player townMayor, UUID candidateTownId) {
        requirePrimaryThread();
        if (townMayor == null || candidateTownId == null) return false;
        TownInfo town = townInfo(townMayor.getUniqueId());
        if (town == null || !town.mayor().equals(townMayor.getUniqueId()) || town.nationId() == null) return false;
        YamlConfiguration yaml = copy();
        String root = "nations." + town.nationId();
        long endsAt = yaml.getLong(root + ".election.ends-at", 0L);
        if (endsAt <= System.currentTimeMillis()
                || !isValidNationTown(yaml, town.nationId(), candidateTownId)) return false;
        yaml.set(root + ".election.votes." + town.id(), candidateTownId.toString());
        return save(yaml, townMayor, "nation.election.vote", candidateTownId.toString());
    }

    public synchronized boolean finalizeNationElection(Player nationOwner) {
        requirePrimaryThread();
        TownInfo actorTown = nationOwner == null ? null : townInfo(nationOwner.getUniqueId());
        if (actorTown == null || !actorTown.mayor().equals(nationOwner.getUniqueId())
                || actorTown.nationId() == null) return false;
        YamlConfiguration yaml = copy();
        String root = "nations." + actorTown.nationId();
        if (!CommunityElectionRules.mayManageNationElection(
                nationOwner.getUniqueId(), yaml.getString(root + ".owner", ""))) return false;
        String election = root + ".election";
        if (yaml.getLong(election + ".ends-at", 0L) <= 0L
                || System.currentTimeMillis() < yaml.getLong(election + ".ends-at", 0L)) return false;
        ConfigurationSection votes = yaml.getConfigurationSection(election + ".votes");
        if (votes == null || votes.getKeys(false).isEmpty()) {
            yaml.set(election, null);
            return save(yaml, nationOwner, "nation.election.no-result", actorTown.nationId().toString());
        }
        java.util.Map<String, Integer> counts = new java.util.LinkedHashMap<>();
        List<String> currentTowns = yaml.getStringList(root + ".towns").stream()
                .filter(townId -> isValidNationTown(yaml, actorTown.nationId(), townId))
                .toList();
        for (String townId : votes.getKeys(false)) {
            String candidate = yaml.getString(election + ".votes." + townId, "");
            if (currentTowns.contains(townId) && currentTowns.contains(candidate))
                counts.merge(candidate, 1, Integer::sum);
        }
        if (currentTowns.isEmpty()) return false;
        String currentOwner = yaml.getString(root + ".owner", "");
        String fallbackTown = currentTowns.stream()
                .filter(townId -> currentOwner.equals(yaml.getString("towns." + townId + ".mayor", "")))
                .findFirst().orElse(currentTowns.get(0));
        String winnerTown = CommunityElectionRules.winner(counts, fallbackTown);
        String newOwner = yaml.getString("towns." + winnerTown + ".mayor", "");
        try { UUID.fromString(newOwner); }
        catch (IllegalArgumentException invalid) { return false; }
        yaml.set(root + ".owner", newOwner);
        yaml.set(election, null);
        return save(yaml, nationOwner, "nation.election.result", winnerTown);
    }

    private static boolean isValidTownMayor(YamlConfiguration yaml, UUID townId, UUID mayorId) {
        if (yaml == null || townId == null || mayorId == null) return false;
        String root = "towns." + townId;
        return yaml.contains(root + ".mayor")
                && mayorId.toString().equals(yaml.getString(root + ".mayor", ""))
                && yaml.getStringList(root + ".members").contains(mayorId.toString());
    }

    private static boolean isValidNationTown(YamlConfiguration yaml, UUID nationId, String townId) {
        if (yaml == null || nationId == null || townId == null) return false;
        String root = "towns." + townId;
        String mayor = yaml.getString(root + ".mayor", "");
        try {
            UUID mayorId = UUID.fromString(mayor);
            return nationId.toString().equals(yaml.getString(root + ".nation-id"))
                    && yaml.getStringList(root + ".members").contains(mayorId.toString());
        } catch (IllegalArgumentException invalid) {
            return false;
        }
    }

    private static boolean isValidNationTown(YamlConfiguration yaml, UUID nationId, UUID townId) {
        return townId != null && isValidNationTown(yaml, nationId, townId.toString());
    }

    private static boolean isCurrentNationOwner(YamlConfiguration yaml, UUID nationId, UUID ownerId) {
        if (yaml == null || nationId == null || ownerId == null) return false;
        String owner = ownerId.toString();
        List<String> townIds = yaml.getStringList("nations." + nationId + ".towns");
        for (String townId : townIds) {
            String townRoot = "towns." + townId;
            if (owner.equals(yaml.getString(townRoot + ".mayor", ""))
                    && nationId.toString().equals(yaml.getString(townRoot + ".nation-id"))
                    && yaml.getStringList(townRoot + ".members").contains(owner)) return true;
        }
        return false;
    }

    private boolean yamlMember(UUID townId, UUID playerId) {
        return load().getStringList("towns." + townId + ".members").contains(playerId.toString());
    }

    private void removeTownFromNation(YamlConfiguration yaml, UUID townId, UUID nationId) {
        if (nationId == null) return;
        String root = "nations." + nationId;
        List<String> towns = new ArrayList<>(yaml.getStringList(root + ".towns"));
        towns.remove(townId.toString());
        yaml.set("towns." + townId + ".nation-id", null);
        if (towns.isEmpty()) {
            yaml.set(root, null);
        } else {
            yaml.set(root + ".towns", towns);
            if (yaml.getString(root + ".owner", "").equals(
                    yaml.getString("towns." + townId + ".mayor", ""))) {
                String nextMayor = yaml.getString("towns." + towns.get(0) + ".mayor", "");
                yaml.set(root + ".owner", nextMayor);
            }
        }
    }

    private boolean save(YamlConfiguration yaml, Player actor, String action, String target) {
        yaml.set("schema-version", SCHEMA_VERSION);
        try { AtomicConfigStore.save(file, yaml); }
        catch (IOException | RuntimeException failure) {
            plugin.getLogger().severe("Town/nation data could not be saved: " + failure.getMessage());
            return false;
        }
        try {
            if (plugin.getAuditModule() != null && plugin.getAuditModule().audit() != null)
                plugin.getAuditModule().audit().record(actor.getName(), actor.getUniqueId(),
                        action, target, "SUCCESS", "Town/nation state committed.");
        } catch (RuntimeException failure) {
            plugin.getLogger().warning("Town/nation audit failed after commit: " + failure.getMessage());
        }
        return true;
    }

    private YamlConfiguration copy() {
        YamlConfiguration source = load(), copy = new YamlConfiguration();
        try { copy.loadFromString(source.saveToString()); }
        catch (InvalidConfigurationException impossible) {
            throw new IllegalStateException("Town/nation data could not be copied safely.", impossible);
        }
        return copy;
    }

    private YamlConfiguration load() {
        Path path = file.toPath().toAbsolutePath().normalize();
        if (!safePath(path)) throw new IllegalStateException("Town/nation data path is unsafe.");
        YamlConfiguration yaml = new YamlConfiguration();
        if (!Files.exists(path, LinkOption.NOFOLLOW_LINKS)) {
            yaml.set("schema-version", SCHEMA_VERSION);
            return yaml;
        }
        try {
            if (!Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS)
                    || Files.size(path) > MAXIMUM_FILE_BYTES) throw new IOException("Settlement file is not a bounded regular file.");
            yaml.load(file);
            if (yaml.getInt("schema-version", -1) != SCHEMA_VERSION) throw new IOException("Unsupported settlement schema.");
            return yaml;
        } catch (IOException | InvalidConfigurationException failure) {
            throw new IllegalStateException("Town/nation data is invalid; no changes were made.", failure);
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
        if (!Bukkit.isPrimaryThread()) throw new IllegalStateException("Town/nation data must be accessed on the server thread.");
    }
}
