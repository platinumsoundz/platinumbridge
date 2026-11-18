package com.platinum.core.community;

import com.platinum.Platinum;
import com.platinum.config.AtomicConfigStore;
import com.platinum.core.economy.EconomyService;
import com.platinum.core.economy.EconomyTransferResult;
import com.platinum.core.transaction.TransactionId;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.Objects;
import java.util.UUID;

/** Shared diplomacy, settlement tax policy and durable monthly treasury settlement. */
public final class CommunityDiplomacyService {
    private static final int SCHEMA_VERSION = 1;
    private static final int MAXIMUM_FILE_BYTES = 8 * 1024 * 1024;
    private static final int MAXIMUM_TAX_BASIS_POINTS = 2_000;
    private static final BigDecimal MAXIMUM_UPKEEP = new BigDecimal("1000000000.00");
    private static final UUID UPKEEP_SINK = UUID.nameUUIDFromBytes(
            "platinum:settlement-upkeep-sink".getBytes(StandardCharsets.UTF_8));

    public enum GroupType { GUILD, FACTION, TOWN, NATION }
    public enum Relation { NONE, ALLIANCE, WAR, PEACE }
    public record GroupRef(GroupType type, UUID id) {
        public GroupRef {
            Objects.requireNonNull(type, "type");
            Objects.requireNonNull(id, "id");
        }
        public String key() { return type.name().toLowerCase(java.util.Locale.ROOT) + "_" + id; }
    }
    public record TaxCollection(int attempted, int paid, int unpaid, int errors, String period) { }
    public record TreasuryHistoryEntry(String transactionId, GroupRef group, UUID actor,
                                       String action, BigDecimal amount, String status,
                                       long createdAt, boolean receiptLookupSupported,
                                       boolean receiptLookupCompleted, boolean receiptFound) { }
    private static final int MAXIMUM_TREASURY_HISTORY = 500;

    private final Platinum plugin;
    private final CommunityService community;
    private final FactionService factions;
    private final TownNationService settlements;
    private final EconomyService economy;
    private final File file;

    public CommunityDiplomacyService(Platinum plugin, FactionService factions,
                                     TownNationService settlements, EconomyService economy) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        this.community = plugin.getCommunityModule().service();
        this.factions = Objects.requireNonNull(factions, "factions");
        this.settlements = Objects.requireNonNull(settlements, "settlements");
        this.economy = Objects.requireNonNull(economy, "economy");
        this.file = new File(plugin.getDataFolder(), "community/diplomacy.yml");
    }

    public synchronized List<GroupRef> allGroups() {
        List<GroupRef> result = new ArrayList<>();
        for (UUID id : community.allGuildIds()) if (exists(new GroupRef(GroupType.GUILD, id)))
            result.add(new GroupRef(GroupType.GUILD, id));
        for (UUID id : factions.allFactionIds()) if (exists(new GroupRef(GroupType.FACTION, id)))
            result.add(new GroupRef(GroupType.FACTION, id));
        for (UUID id : settlements.allTownIds()) if (exists(new GroupRef(GroupType.TOWN, id)))
            result.add(new GroupRef(GroupType.TOWN, id));
        for (UUID id : settlements.allNationIds()) if (exists(new GroupRef(GroupType.NATION, id)))
            result.add(new GroupRef(GroupType.NATION, id));
        return List.copyOf(result);
    }

    public synchronized List<GroupRef> ledGroups(UUID playerId) {
        if (playerId == null) return List.of();
        return allGroups().stream().filter(group -> isLeader(playerId, group)).toList();
    }

    public synchronized String groupName(GroupRef group) {
        if (group == null) return "Unknown group";
        return switch (group.type()) {
            case GUILD -> community.guildNameById(group.id());
            case FACTION -> factions.nameById(group.id());
            case TOWN -> settlements.townNameById(group.id());
            case NATION -> settlements.nationNameById(group.id());
        };
    }

    public synchronized List<GroupRef> pendingAllianceProposals(GroupRef receivingGroup) {
        if (receivingGroup == null || !exists(receivingGroup)) return List.of();
        List<GroupRef> result = new ArrayList<>();
        YamlConfiguration yaml = load();
        var proposals = yaml.getConfigurationSection("proposals");
        if (proposals == null) return List.of();
        for (String key : proposals.getKeys(false)) {
            if (!receivingGroup.key().equals(yaml.getString("proposals." + key + ".to", ""))) continue;
            GroupRef from = parseGroupKey(yaml.getString("proposals." + key + ".from", ""));
            if (from != null && exists(from) && validPair(receivingGroup, from)
                    && relation(receivingGroup, from) != Relation.ALLIANCE
                    && relation(receivingGroup, from) != Relation.WAR
                    && !sharesMembers(receivingGroup, from)) result.add(from);
        }
        return List.copyOf(result);
    }

    private static GroupRef parseGroupKey(String value) {
        if (value == null) return null;
        int separator = value.indexOf('_');
        if (separator <= 0 || separator == value.length() - 1) return null;
        try {
            GroupType type = GroupType.valueOf(value.substring(0, separator).toUpperCase(java.util.Locale.ROOT));
            UUID id = UUID.fromString(value.substring(separator + 1));
            return new GroupRef(type, id);
        } catch (IllegalArgumentException invalid) {
            return null;
        }
    }

    public synchronized Relation relation(GroupRef first, GroupRef second) {
        if (!validPair(first, second)) return Relation.NONE;
        return relation(load(),first,second);
    }

    /** Immutable, read-only summary of the current relationship and any pending proposal. */
    public record RelationDetails(Relation relation, boolean outgoingProposal, boolean incomingProposal,
                                  long proposalCreatedAt, long startedAt, long updatedAt) {
        public RelationDetails {
            Objects.requireNonNull(relation, "relation");
            if (proposalCreatedAt < 0 || startedAt < 0 || updatedAt < 0)
                throw new IllegalArgumentException("relation timestamps cannot be negative");
            if (outgoingProposal && incomingProposal)
                throw new IllegalArgumentException("a relation cannot have proposals in both directions");
        }
    }

    public synchronized RelationDetails relationDetails(GroupRef first, GroupRef second) {
        if (!validPair(first, second) || !exists(first) || !exists(second)
                || sharesMembers(first, second)) return null;
        YamlConfiguration yaml = load();
        String key = pairKey(first, second);
        String proposalPath = "proposals." + key;
        String from = yaml.getString(proposalPath + ".from", "");
        String to = yaml.getString(proposalPath + ".to", "");
        boolean outgoing = first.key().equals(from) && second.key().equals(to);
        boolean incoming = second.key().equals(from) && first.key().equals(to);
        long proposalCreatedAt = outgoing || incoming ? Math.max(0L, yaml.getLong(proposalPath + ".created-at", 0L)) : 0L;
        String relationPath = "relations." + key;
        return new RelationDetails(relation(yaml, first, second), outgoing, incoming, proposalCreatedAt,
                Math.max(0L, yaml.getLong(relationPath + ".started-at", 0L)),
                Math.max(0L, yaml.getLong(relationPath + ".updated-at", 0L)));
    }

    private Relation relation(YamlConfiguration yaml,GroupRef first,GroupRef second) {
        if(!validPair(first,second))return Relation.NONE;
        try{return Relation.valueOf(yaml.getString("relations."+pairKey(first,second)+".status","NONE"));}
        catch(IllegalArgumentException corrupt){return Relation.WAR;}
    }

    public synchronized boolean proposeAlliance(Player actor, GroupRef source, GroupRef target) {
        requirePrimaryThread();
        if (actor == null || !validPair(source, target) || !isLeader(actor.getUniqueId(), source)
                || !exists(source) || !exists(target) || sharesMembers(source, target)
                || relation(source, target) == Relation.ALLIANCE
                || relation(source, target) == Relation.WAR) return false;
        YamlConfiguration yaml = copy();
        String path = "proposals." + pairKey(source, target);
        if (yaml.contains(path)) return false;
        yaml.set(path + ".from", source.key());
        yaml.set(path + ".to", target.key());
        yaml.set(path + ".created-at", System.currentTimeMillis());
        return save(yaml, actor, "community.diplomacy.alliance.propose", pairKey(source, target));
    }

    public synchronized boolean acceptAlliance(Player actor, GroupRef receivingGroup, GroupRef requestingGroup) {
        requirePrimaryThread();
        if (actor == null || !validPair(receivingGroup, requestingGroup)
                || !exists(receivingGroup) || !exists(requestingGroup)
                || sharesMembers(receivingGroup, requestingGroup)
                || !isLeader(actor.getUniqueId(), receivingGroup)
                || relation(receivingGroup, requestingGroup) == Relation.WAR) return false;
        YamlConfiguration yaml = copy();
        String key = pairKey(receivingGroup, requestingGroup);
        String path = "proposals." + key;
        if (!requestingGroup.key().equals(yaml.getString(path + ".from", ""))
                || !receivingGroup.key().equals(yaml.getString(path + ".to", ""))) return false;
        yaml.set("relations." + key + ".status", Relation.ALLIANCE.name());
        yaml.set("relations." + key + ".updated-at", System.currentTimeMillis());
        yaml.set(path, null);
        return save(yaml, actor, "community.diplomacy.alliance.accept", key);
    }

    public synchronized boolean declareWar(Player actor, GroupRef attacker, GroupRef target) {
        requirePrimaryThread();
        if (actor == null || !validPair(attacker, target) || !isLeader(actor.getUniqueId(), attacker)
                || !exists(attacker) || !exists(target) || relation(attacker, target) == Relation.ALLIANCE
                || relation(attacker, target) == Relation.WAR || sharesMembers(attacker,target)) return false;
        YamlConfiguration yaml = copy();
        String path = "relations." + pairKey(attacker, target);
        yaml.set(path + ".status", Relation.WAR.name());
        yaml.set(path + ".started-at", System.currentTimeMillis());
        yaml.set(path + ".updated-at", System.currentTimeMillis());
        yaml.set("proposals." + pairKey(attacker, target), null);
        return save(yaml, actor, "community.diplomacy.war.declare", pairKey(attacker, target));
    }

    public synchronized boolean makePeace(Player actor, GroupRef first, GroupRef second) {
        requirePrimaryThread();
        if (actor == null || !validPair(first, second) || !exists(first) || !exists(second)
                || relation(first, second) != Relation.WAR
                || (!isLeader(actor.getUniqueId(), first) && !isLeader(actor.getUniqueId(), second))) return false;
        YamlConfiguration yaml = copy();
        String path = "relations." + pairKey(first, second);
        yaml.set(path + ".status", Relation.PEACE.name());
        yaml.set(path + ".updated-at", System.currentTimeMillis());
        return save(yaml, actor, "community.diplomacy.war.peace", pairKey(first, second));
    }

    private static final BigDecimal MAXIMUM_TREASURY_ACTION = new BigDecimal("100000.00");

    /** Any current town/nation member may contribute funds to its shared treasury. */
    public synchronized EconomyTransferResult depositTreasury(Player actor, GroupRef group, BigDecimal amount) {
        requirePrimaryThread();
        BigDecimal normalized=normalizeTreasuryAmount(amount);
        if(actor==null||!isSettlementGroup(group)||!exists(group)||normalized==null
                ||!members(group).contains(actor.getUniqueId()))return null;
        return executeTreasuryTransfer(actor,group,normalized,true);
    }

    /** Only the current town mayor or nation leader may withdraw treasury funds. */
    public synchronized EconomyTransferResult withdrawTreasury(Player actor, GroupRef group, BigDecimal amount) {
        requirePrimaryThread();
        BigDecimal normalized=normalizeTreasuryAmount(amount);
        if(actor==null||!isSettlementGroup(group)||!exists(group)||normalized==null
                ||!isLeader(actor.getUniqueId(),group))return null;
        return executeTreasuryTransfer(actor,group,normalized,false);
    }

    private EconomyTransferResult executeTreasuryTransfer(Player actor,GroupRef group,
                                                            BigDecimal amount,boolean deposit) {
        TransactionId transactionId=TransactionId.random(deposit?"settlement-deposit":"settlement-withdraw");
        UUID sender=deposit?actor.getUniqueId():treasuryAccountId(group);
        UUID recipient=deposit?treasuryAccountId(group):actor.getUniqueId();
        String action=deposit?"DEPOSIT":"WITHDRAW";
        String root="treasury-history."+group.key()+"."+transactionId.value();
        YamlConfiguration intent=copy();
        intent.set(root+".transaction-id",transactionId.toString());
        intent.set(root+".group",group.key());
        intent.set(root+".actor",actor.getUniqueId().toString());
        intent.set(root+".action",action);
        intent.set(root+".amount",amount.toPlainString());
        intent.set(root+".sender",sender.toString());
        intent.set(root+".recipient",recipient.toString());
        intent.set(root+".status","PREPARED");
        intent.set(root+".created-at",System.currentTimeMillis());
        if(!save(intent,actor,"community.treasury.intent",transactionId.toString()))return null;
        EconomyTransferResult result;
        String status;
        try {
            result=economy.transfer(sender,recipient,amount,BigDecimal.ZERO,null,transactionId,
                    "Settlement treasury "+action.toLowerCase(java.util.Locale.ROOT)+" "+group.key());
            TreasuryTransactionRules.Outcome outcome=TreasuryTransactionRules.classify(result);
            if (result!=null && result.status()==EconomyTransferResult.Status.DUPLICATE_TRANSACTION) {
                outcome=exactTransferReceipt(sender,recipient,amount,transactionId)
                        ?TreasuryTransactionRules.Outcome.COMMITTED
                        :TreasuryTransactionRules.Outcome.REVIEW_REQUIRED;
            }
            status=outcome.name();
        } catch(RuntimeException failure) {
            plugin.getLogger().severe("Settlement treasury transfer outcome is ambiguous for "
                    +transactionId+": "+failure.getMessage());
            result=new EconomyTransferResult(EconomyTransferResult.Status.PROVIDER_ERROR,
                    transactionId.toString(),"unknown",amount,BigDecimal.ZERO,
                    null,null,null,"Outcome is ambiguous; inspect treasury history before retrying.");
            status="REVIEW_REQUIRED";
        }
        YamlConfiguration completed=copy();
        completed.set(root+".status",status);
        completed.set(root+".updated-at",System.currentTimeMillis());
        if(!save(completed,actor,"community.treasury."+action.toLowerCase(java.util.Locale.ROOT),transactionId.toString()))
            plugin.getLogger().severe("Settlement treasury transfer receipt could not be written to the history ledger for "
                    +transactionId+"; PREPARED intent remains for staff reconciliation.");
        trimTreasuryHistory(group);
        return result;
    }

    private enum TreasuryIntentResult { READY, ALREADY_COMMITTED, BLOCKED }

    private TreasuryIntentResult prepareTreasuryIntent(GroupRef group, TransactionId id, UUID actor,
                                                        String action, BigDecimal amount,
                                                        UUID sender, UUID recipient) {
        String root = "treasury-history." + group.key() + "." + id.value();
        YamlConfiguration yaml = copy();
        if (!yaml.contains(root)) {
            yaml.set(root + ".transaction-id", id.toString());
            yaml.set(root + ".group", group.key());
            yaml.set(root + ".actor", actor == null ? "" : actor.toString());
            yaml.set(root + ".action", action);
            yaml.set(root + ".amount", amount.toPlainString());
            yaml.set(root + ".sender", sender.toString());
            yaml.set(root + ".recipient", recipient.toString());
            yaml.set(root + ".status", "PREPARED");
            yaml.set(root + ".created-at", System.currentTimeMillis());
            return save(yaml, null, "community.treasury.intent", id.toString())
                    ? TreasuryIntentResult.READY : TreasuryIntentResult.BLOCKED;
        }

        boolean sameIntent = id.toString().equals(yaml.getString(root + ".transaction-id", ""))
                && group.key().equals(yaml.getString(root + ".group", ""))
                && action.equals(yaml.getString(root + ".action", ""))
                && amount.toPlainString().equals(yaml.getString(root + ".amount", ""))
                && sender.toString().equals(yaml.getString(root + ".sender", ""))
                && recipient.toString().equals(yaml.getString(root + ".recipient", ""))
                && (actor == null ? yaml.getString(root + ".actor", "").isBlank()
                : actor.toString().equals(yaml.getString(root + ".actor", "")));
        if (!sameIntent) {
            plugin.getLogger().severe("Treasury transaction ID is already bound to a different intent: " + id);
            return TreasuryIntentResult.BLOCKED;
        }

        String status = yaml.getString(root + ".status", "REVIEW_REQUIRED");
        if ("COMMITTED".equals(status)) return TreasuryIntentResult.ALREADY_COMMITTED;
        if (!"PREPARED".equals(status) && !"REVIEW_REQUIRED".equals(status))
            return TreasuryIntentResult.BLOCKED;

        try {
            if (!economy.supportsDurableTransferReceipts()) return TreasuryIntentResult.BLOCKED;
            boolean receipt = economy.hasProcessedTransfer(sender, recipient, amount,
                    BigDecimal.ZERO, null, id);
            if (receipt) {
                yaml.set(root + ".status", "COMMITTED");
                yaml.set(root + ".updated-at", System.currentTimeMillis());
                return save(yaml, null, "community.treasury.reconcile", id.toString())
                        ? TreasuryIntentResult.ALREADY_COMMITTED : TreasuryIntentResult.BLOCKED;
            }
            // A completed negative receipt lookup permits retry with the SAME deterministic ID.
            return TreasuryIntentResult.READY;
        } catch (RuntimeException unavailable) {
            plugin.getLogger().warning("Treasury intent receipt lookup failed for " + id
                    + "; retry is blocked: " + unavailable.getMessage());
            return TreasuryIntentResult.BLOCKED;
        }
    }

    private void finishTreasuryIntent(GroupRef group, TransactionId id, String status) {
        String root = "treasury-history." + group.key() + "." + id.value();
        YamlConfiguration yaml = copy();
        if (!yaml.contains(root)) return;
        yaml.set(root + ".status", status);
        yaml.set(root + ".updated-at", System.currentTimeMillis());
        if (!save(yaml, null, "community.treasury.status", id.toString())) {
            plugin.getLogger().severe("Settlement treasury history status could not be saved for "
                    + id + "; PREPARED intent remains for reconciliation.");
        }
        trimTreasuryHistory(group);
    }

    private boolean exactTransferReceipt(UUID sender, UUID recipient, BigDecimal amount,
                                          TransactionId id) {
        try {
            return economy.supportsDurableTransferReceipts()
                    && economy.hasProcessedTransfer(sender, recipient, amount, BigDecimal.ZERO, null, id);
        } catch (RuntimeException unavailable) {
            return false;
        }
    }

    private void trimTreasuryHistory(GroupRef group) {
        YamlConfiguration yaml=copy();
        String root="treasury-history."+group.key();
        ConfigurationSection history=yaml.getConfigurationSection(root);
        if(history==null)return;
        List<String> keys=new ArrayList<>(history.getKeys(false));
        if(keys.size()<=MAXIMUM_TREASURY_HISTORY)return;
        keys.sort(Comparator.comparingLong(key->yaml.getLong(root+"."+key+".created-at",0L)));
        int remove=keys.size()-MAXIMUM_TREASURY_HISTORY;
        for(int i=0;i<remove;i++) {
            String key=keys.get(i);
            String status=yaml.getString(root+"."+key+".status","");
            if("PREPARED".equals(status)||"REVIEW_REQUIRED".equals(status))continue;
            yaml.set(root+"."+key,null);
        }
        save(yaml,null,"community.treasury.history.trim",group.key());
    }

    /** Current group members may inspect recent treasury movements and exact provider receipts. */
    public synchronized List<TreasuryHistoryEntry> treasuryHistory(UUID requester,GroupRef group) {
        if(requester==null||!isSettlementGroup(group)||!exists(group)
                ||!members(group).contains(requester))return List.of();
        YamlConfiguration yaml=load();
        String root="treasury-history."+group.key();
        ConfigurationSection history=yaml.getConfigurationSection(root);
        if(history==null)return List.of();
        boolean supported;
        try{supported=economy.supportsDurableTransferReceipts();}
        catch(RuntimeException unavailable){supported=false;}
        List<TreasuryHistoryEntry> result=new ArrayList<>();
        for(String key:history.getKeys(false)){
            String entryRoot=root+"."+key;
            try{
                String transactionRaw=yaml.getString(entryRoot+".transaction-id","");
                TransactionId transactionId=TransactionId.parse(transactionRaw);
                String actorRaw=yaml.getString(entryRoot+".actor","");
                UUID actor=actorRaw==null||actorRaw.isBlank()?null:UUID.fromString(actorRaw);
                UUID sender=UUID.fromString(yaml.getString(entryRoot+".sender",""));
                UUID recipient=UUID.fromString(yaml.getString(entryRoot+".recipient",""));
                BigDecimal amount=new BigDecimal(yaml.getString(entryRoot+".amount",""));
                boolean receipt=false;
                boolean completed=false;
                boolean lookupSupported=supported;
                if(lookupSupported)try{
                    receipt=economy.hasProcessedTransfer(sender,recipient,amount,BigDecimal.ZERO,
                            null,transactionId);
                    completed=true;
                }catch(RuntimeException ignored){completed=false;}
                result.add(new TreasuryHistoryEntry(transactionRaw,group,actor,
                        yaml.getString(entryRoot+".action","UNKNOWN"),amount,
                        yaml.getString(entryRoot+".status","REVIEW_REQUIRED"),
                        yaml.getLong(entryRoot+".created-at",0L),lookupSupported,completed,receipt));
            }catch(RuntimeException corrupt){
                plugin.getLogger().severe("Invalid settlement treasury history entry "+key+"; entry hidden.");
            }
        }
        result.sort(Comparator.comparingLong(TreasuryHistoryEntry::createdAt).reversed());
        return result.stream().limit(20).toList();
    }

    public synchronized boolean canDepositTreasury(UUID playerId, GroupRef group) {
        return playerId!=null&&isSettlementGroup(group)&&exists(group)&&members(group).contains(playerId);
    }

    public synchronized boolean canWithdrawTreasury(UUID playerId, GroupRef group) {
        return playerId!=null&&isSettlementGroup(group)&&exists(group)&&isLeader(playerId,group);
    }

    /** Returns true when any two groups represented by the players are formally at war. */
    public synchronized boolean isAtWar(UUID firstPlayer, UUID secondPlayer) {
        if(firstPlayer==null||secondPlayer==null||firstPlayer.equals(secondPlayer))return false;
        List<GroupRef> first=groupsFor(firstPlayer),second=groupsFor(secondPlayer);
        Set<GroupRef> shared=new HashSet<>(first);
        shared.retainAll(second);
        if(!shared.isEmpty())return false;
        YamlConfiguration relations=load();
        for(GroupRef left:first)for(GroupRef right:second)
            if(!left.equals(right)&&relation(relations,left,right)==Relation.WAR)return true;
        return false;
    }

    /** Returns the player's current group that is formally at war with the supplied defender. */
    public synchronized GroupRef warGroupForPlayer(UUID playerId, GroupRef defender) {
        if(playerId==null||defender==null||!exists(defender))return null;
        List<GroupRef> playerGroups=groupsFor(playerId);
        if(playerGroups.contains(defender))return null;
        YamlConfiguration relations=load();
        for(GroupRef candidate:playerGroups)
            if(!candidate.equals(defender)&&relation(relations,candidate,defender)==Relation.WAR)return candidate;
        return null;
    }

    public synchronized boolean isMemberOfGroup(UUID playerId, GroupRef group) {
        return playerId!=null&&group!=null&&exists(group)&&members(group).contains(playerId);
    }

    /** Nested/overlapping groups cannot be opponents because that would create self-war. */
    private boolean sharesMembers(GroupRef first,GroupRef second) {
        if(first==null||second==null)return true;
        Set<UUID> firstMembers=new HashSet<>(members(first));
        for(UUID member:members(second))if(firstMembers.contains(member))return true;
        return false;
    }

    private List<GroupRef> groupsFor(UUID playerId) {
        List<GroupRef> result=new ArrayList<>();
        UUID guild=community.guildId(playerId);
        if(guild!=null)result.add(new GroupRef(GroupType.GUILD,guild));
        var faction=factions.factionInfo(playerId);
        if(faction!=null)result.add(new GroupRef(GroupType.FACTION,faction.id()));
        var town=settlements.townInfo(playerId);
        if(town!=null){
            result.add(new GroupRef(GroupType.TOWN,town.id()));
            if(town.nationId()!=null && settlements.nationInfoById(town.nationId())!=null)
                result.add(new GroupRef(GroupType.NATION,town.nationId()));
        }
        return List.copyOf(result);
    }

    private static boolean isSettlementGroup(GroupRef group) {
        return group!=null&&(group.type()==GroupType.TOWN||group.type()==GroupType.NATION);
    }

    private static BigDecimal normalizeTreasuryAmount(BigDecimal amount) {
        if(amount==null)return null;
        try {
            BigDecimal normalized=amount.setScale(2,RoundingMode.UNNECESSARY);
            return normalized.signum()>0&&normalized.compareTo(MAXIMUM_TREASURY_ACTION)<=0?normalized:null;
        } catch(ArithmeticException invalid) { return null; }
    }

    public synchronized boolean setTaxRate(Player actor, GroupRef group, int basisPoints) {
        requirePrimaryThread();
        if (actor == null || group == null
                || (group.type() != GroupType.TOWN && group.type() != GroupType.NATION)
                || basisPoints < 0 || basisPoints > MAXIMUM_TAX_BASIS_POINTS
                || !exists(group) || !isLeader(actor.getUniqueId(), group)) return false;
        YamlConfiguration yaml = copy();
        yaml.set("economy." + group.key() + ".tax-basis-points", basisPoints);
        return save(yaml, actor, "community.settlement.tax.configure", group.key());
    }

    public synchronized int taxRateBasisPoints(GroupRef group) {
        if (group == null || (group.type() != GroupType.TOWN && group.type() != GroupType.NATION)) return 0;
        return Math.max(0, Math.min(MAXIMUM_TAX_BASIS_POINTS,
                load().getInt("economy." + group.key() + ".tax-basis-points", 0)));
    }

    public synchronized boolean setMonthlyUpkeep(Player actor, GroupRef group, BigDecimal amount) {
        requirePrimaryThread();
        if (actor == null || group == null
                || (group.type() != GroupType.TOWN && group.type() != GroupType.NATION)
                || !exists(group) || !isLeader(actor.getUniqueId(), group) || amount == null) return false;
        BigDecimal normalized;
        try { normalized = amount.setScale(2, RoundingMode.UNNECESSARY); }
        catch (ArithmeticException invalid) { return false; }
        if (normalized.signum() < 0 || normalized.compareTo(MAXIMUM_UPKEEP) > 0) return false;
        YamlConfiguration yaml = copy();
        yaml.set("economy." + group.key() + ".monthly-upkeep", normalized.toPlainString());
        return save(yaml, actor, "community.settlement.upkeep.configure", group.key());
    }

    public synchronized BigDecimal monthlyUpkeep(GroupRef group) {
        if (group == null || (group.type() != GroupType.TOWN && group.type() != GroupType.NATION))
            return BigDecimal.ZERO.setScale(2);
        try {
            BigDecimal amount = new BigDecimal(load().getString("economy." + group.key() + ".monthly-upkeep", "0.00"));
            return amount.signum() < 0 || amount.compareTo(MAXIMUM_UPKEEP) > 0
                    ? BigDecimal.ZERO.setScale(2) : amount.setScale(2, RoundingMode.UNNECESSARY);
        } catch (RuntimeException invalid) {
            return BigDecimal.ZERO.setScale(2);
        }
    }

    public synchronized BigDecimal treasuryBalance(GroupRef group) {
        return group == null || (group.type() != GroupType.TOWN && group.type() != GroupType.NATION)
                ? null : economy.balance(treasuryAccountId(group));
    }

    public synchronized boolean upkeepDelinquent(GroupRef group) {
        return group != null && load().getBoolean("economy." + group.key() + ".delinquent", false);
    }

    public synchronized TaxCollection collectTaxes(Player actor, GroupRef group) {
        requirePrimaryThread();
        if (actor == null || group == null
                || (group.type() != GroupType.TOWN && group.type() != GroupType.NATION)
                || !exists(group) || !isLeader(actor.getUniqueId(), group)) {
            return new TaxCollection(0, 0, 0, 1, currentPeriod());
        }
        return collectTaxesInternal(group, currentPeriod());
    }

    public synchronized boolean payMonthlyUpkeep(Player actor, GroupRef group) {
        requirePrimaryThread();
        if (actor == null || group == null
                || (group.type() != GroupType.TOWN && group.type() != GroupType.NATION)
                || !exists(group) || !isLeader(actor.getUniqueId(), group)) return false;
        return payUpkeepInternal(group, currentPeriod());
    }

    /** Called by the Community module scheduler; deterministic transaction IDs make monthly retries safe. */
    public synchronized void settleMonthlyPolicies() {
        requirePrimaryThread();
        if (!economy.supportsDurableTransferReceipts()) return;
        String period = currentPeriod();
        for (UUID townId : settlements.allTownIds()) {
            GroupRef town = new GroupRef(GroupType.TOWN, townId);
            collectTaxesInternal(town, period);
            payUpkeepInternal(town, period);
        }
        for (UUID nationId : settlements.allNationIds()) {
            GroupRef nation = new GroupRef(GroupType.NATION, nationId);
            collectTaxesInternal(nation, period);
            payUpkeepInternal(nation, period);
        }
    }

    public static UUID treasuryAccountId(GroupRef group) {
        return UUID.nameUUIDFromBytes(("platinum:settlement-treasury:" + group.key())
                .getBytes(StandardCharsets.UTF_8));
    }

    private TaxCollection collectTaxesInternal(GroupRef group, String period) {
        int rate = taxRateBasisPoints(group);
        List<UUID> members = members(group);
        if (rate <= 0 || members.isEmpty() || !economy.supportsDurableTransferReceipts())
            return new TaxCollection(0, 0, 0, 0, period);
        int attempted = 0, paid = 0, unpaid = 0, errors = 0;
        UUID treasury = treasuryAccountId(group);
        for (UUID member : members) {
            BigDecimal balance;
            try { balance = economy.balance(member); }
            catch (RuntimeException unavailable) { errors++; continue; }
            if (balance == null || balance.signum() <= 0) continue;
            BigDecimal tax = CommunitySettlementEconomyRules.taxDue(balance, rate);
            if (tax.signum() <= 0) continue;
            attempted++;
            TransactionId id = TransactionId.deterministic("settlement-tax",
                    group.key() + ":" + period + ":" + member);
            TreasuryIntentResult intent=prepareTreasuryIntent(group,id,member,"TAX",tax,member,treasury);
            if(intent==TreasuryIntentResult.ALREADY_COMMITTED){paid++;continue;}
            if(intent!=TreasuryIntentResult.READY){errors++;continue;}
            String status;
            try {
                EconomyTransferResult result = economy.transfer(member, treasury, tax,
                        BigDecimal.ZERO, null, id, "Monthly settlement tax " + group.key() + " " + period);
                TreasuryTransactionRules.Outcome outcome=TreasuryTransactionRules.classify(result);
                if(result!=null && result.status()==EconomyTransferResult.Status.DUPLICATE_TRANSACTION)
                    outcome=exactTransferReceipt(member,treasury,tax,id)
                            ?TreasuryTransactionRules.Outcome.COMMITTED
                            :TreasuryTransactionRules.Outcome.REVIEW_REQUIRED;
                status=outcome.name();
                if(outcome==TreasuryTransactionRules.Outcome.COMMITTED)paid++;
                else if(outcome==TreasuryTransactionRules.Outcome.FAILED
                        &&result!=null&&result.status()==EconomyTransferResult.Status.INSUFFICIENT_FUNDS)unpaid++;
                else errors++;
            } catch (RuntimeException failure) {
                status="REVIEW_REQUIRED";
                errors++;
                plugin.getLogger().warning("Settlement tax transfer outcome is ambiguous for "
                        + id + ": " + failure.getMessage());
            }
            finishTreasuryIntent(group,id,status);
        }
        return new TaxCollection(attempted, paid, unpaid, errors, period);
    }

    private boolean payUpkeepInternal(GroupRef group, String period) {
        BigDecimal amount = monthlyUpkeep(group);
        if (amount.signum() <= 0) {
            if (upkeepDelinquent(group)) {
                YamlConfiguration cleared = copy();
                cleared.set("economy." + group.key() + ".delinquent", false);
                save(cleared, null, "community.settlement.upkeep.status", group.key());
            }
            return true;
        }
        if (!economy.supportsDurableTransferReceipts()) return false;
        TransactionId id = TransactionId.deterministic("settlement-upkeep", group.key() + ":" + period);
        UUID sender=treasuryAccountId(group);
        TreasuryIntentResult intent=prepareTreasuryIntent(group,id,null,"UPKEEP",amount,sender,UPKEEP_SINK);
        if(intent==TreasuryIntentResult.ALREADY_COMMITTED) {
            YamlConfiguration recovered=copy();
            recovered.set("economy."+group.key()+".delinquent",false);
            recovered.set("economy."+group.key()+".last-upkeep-period",period);
            if(!save(recovered,null,"community.settlement.upkeep.recovered",group.key()))
                plugin.getLogger().warning("Could not persist recovered upkeep status for "+group.key());
            return true;
        }
        if(intent!=TreasuryIntentResult.READY)return false;
        boolean paid;
        String transferStatus;
        try {
            EconomyTransferResult result = economy.transfer(sender, UPKEEP_SINK,
                    amount, BigDecimal.ZERO, null, id, "Monthly settlement upkeep " + group.key() + " " + period);
            TreasuryTransactionRules.Outcome outcome=TreasuryTransactionRules.classify(result);
            if(result.status()==EconomyTransferResult.Status.DUPLICATE_TRANSACTION)
                outcome=exactTransferReceipt(sender,UPKEEP_SINK,amount,id)
                        ?TreasuryTransactionRules.Outcome.COMMITTED
                        :TreasuryTransactionRules.Outcome.REVIEW_REQUIRED;
            transferStatus=outcome.name();
            paid=outcome==TreasuryTransactionRules.Outcome.COMMITTED;
        } catch (RuntimeException failure) {
            plugin.getLogger().warning("Settlement upkeep transfer outcome is ambiguous for "
                    + id + ": " + failure.getMessage());
            transferStatus="REVIEW_REQUIRED";
            paid=false;
        }
        finishTreasuryIntent(group,id,transferStatus);
        YamlConfiguration yaml = copy();
        String statusPath = "economy." + group.key() + ".delinquent";
        String periodPath = "economy." + group.key() + ".last-upkeep-period";
        if (yaml.getBoolean(statusPath, false) != !paid || !period.equals(yaml.getString(periodPath, ""))) {
            yaml.set(statusPath, !paid);
            yaml.set(periodPath, period);
            if (!save(yaml, null, "community.settlement.upkeep.status", group.key()))
                plugin.getLogger().warning("Could not persist settlement upkeep status for " + group.key());
        }
        return paid;
    }

    private List<UUID> members(GroupRef group) {
        return switch (group.type()) {
            case GUILD -> community.guildMembersById(group.id());
            case FACTION -> factions.members(group.id());
            case TOWN -> settlements.townMembersById(group.id());
            case NATION -> {
                List<UUID> result = new ArrayList<>();
                for (UUID townId : settlements.nationTownIdsById(group.id()))
                    result.addAll(settlements.townMembersById(townId));
                yield List.copyOf(new java.util.LinkedHashSet<>(result));
            }
        };
    }

    private boolean exists(GroupRef group) {
        return switch (group.type()) {
            case GUILD -> community.guildNameById(group.id()) != null && community.guildOwnerId(group.id()) != null;
            case FACTION -> factions.infoById(group.id()) != null;
            case TOWN -> settlements.townNameById(group.id()) != null
                    && settlements.townMayorById(group.id()) != null;
            case NATION -> settlements.nationInfoById(group.id()) != null;
        };
    }

    private boolean isLeader(UUID playerId, GroupRef group) {
        if (playerId == null || group == null) return false;
        return switch (group.type()) {
            case GUILD -> playerId.equals(community.guildOwnerId(group.id()));
            case FACTION -> playerId.equals(factions.ownerId(group.id()));
            case TOWN -> playerId.equals(settlements.townMayorById(group.id()));
            case NATION -> {
                var nation = settlements.nationInfoById(group.id());
                yield nation != null && playerId.equals(nation.owner());
            }
        };
    }

    private static boolean validPair(GroupRef first, GroupRef second) {
        return first != null && second != null && !first.equals(second);
    }

    private static String pairKey(GroupRef first, GroupRef second) {
        List<String> keys = new ArrayList<>(List.of(first.key(), second.key()));
        keys.sort(Comparator.naturalOrder());
        return keys.get(0) + "__" + keys.get(1);
    }

    private YamlConfiguration copy() {
        YamlConfiguration source = load(), copy = new YamlConfiguration();
        try { copy.loadFromString(source.saveToString()); }
        catch (InvalidConfigurationException impossible) {
            throw new IllegalStateException("Diplomacy data could not be copied safely.", impossible);
        }
        return copy;
    }

    private YamlConfiguration load() {
        Path path = file.toPath().toAbsolutePath().normalize();
        if (!safePath(path)) throw new IllegalStateException("Diplomacy data path is unsafe.");
        YamlConfiguration yaml = new YamlConfiguration();
        if (!Files.exists(path, LinkOption.NOFOLLOW_LINKS)) {
            yaml.set("schema-version", SCHEMA_VERSION);
            return yaml;
        }
        try {
            if (!Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS)
                    || Files.size(path) > MAXIMUM_FILE_BYTES) throw new IOException("Diplomacy file is not a bounded regular file.");
            yaml.load(file);
            if (yaml.getInt("schema-version", -1) != SCHEMA_VERSION)
                throw new IOException("Unsupported diplomacy schema.");
            return yaml;
        } catch (IOException | InvalidConfigurationException failure) {
            throw new IllegalStateException("Diplomacy data is invalid; no changes were made.", failure);
        }
    }

    private boolean save(YamlConfiguration yaml, Player actor, String action, String target) {
        yaml.set("schema-version", SCHEMA_VERSION);
        try { AtomicConfigStore.save(file, yaml); }
        catch (IOException | RuntimeException failure) {
            plugin.getLogger().severe("Diplomacy data could not be saved: " + failure.getMessage());
            return false;
        }
        if (actor != null) {
            try {
                if (plugin.getAuditModule() != null && plugin.getAuditModule().audit() != null)
                    plugin.getAuditModule().audit().record(actor.getName(), actor.getUniqueId(),
                            action, target, "SUCCESS", "Diplomacy or settlement policy committed.");
            } catch (RuntimeException failure) {
                plugin.getLogger().warning("Diplomacy audit failed after commit: " + failure.getMessage());
            }
        }
        return true;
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

    private static String currentPeriod() {
        return YearMonth.now(ZoneOffset.UTC).toString();
    }

    private static void requirePrimaryThread() {
        if (!Bukkit.isPrimaryThread())
            throw new IllegalStateException("Diplomacy and settlement economy must run on the server thread.");
    }
}
