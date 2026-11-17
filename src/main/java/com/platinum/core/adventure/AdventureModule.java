package com.platinum.core.adventure;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.kyori.adventure.text.format.NamedTextColor;

import com.platinum.Platinum;
import com.platinum.core.audit.PostCommitAudit;
import com.platinum.core.module.ModuleContext;
import com.platinum.core.module.PlatinumModule;
import com.platinum.core.profile.PlayerProfile;
import com.platinum.core.profile.PlayerProfileService;
import com.platinum.core.spawn.SpawnVillageSafetyRules;
import com.platinum.core.vehicle.MountTraversalRules;
import io.papermc.paper.registry.RegistryKey;
import io.papermc.paper.registry.RegistryAccess;
import org.bukkit.Location;
import org.bukkit.attribute.Attribute;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.AbstractHorse;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Player;
import org.bukkit.entity.Sittable;
import org.bukkit.entity.Tameable;
import org.bukkit.block.Block;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDismountEvent;
import org.bukkit.event.entity.EntityMountEvent;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.event.entity.EntityTameEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.inventory.EquipmentSlot;

import java.io.IOException;
import java.util.Locale;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Native adventure progression: bestiary discoveries, biome exploration,
 * player-owned tameable companions and a bounded rotating wildlife activity.
 * All durable player progress uses the shared profile store.
 */
public final class AdventureModule implements PlatinumModule, Listener {
    private static final Set<String> ACTIVITY_TARGETS = Set.of("ZOMBIE", "SKELETON", "SPIDER", "CREEPER", "DROWNED");
    private Platinum plugin;
    private ModuleContext moduleContext;
    private NamespacedKey petKey;
    private NamespacedKey petOwnerKey;
    private NamespacedKey petInstanceKey;
    private NamespacedKey petRecoveryHealthKey;
    private String activeActivityTarget;
    private long activeActivityToken;
    private long activeActivityEndsAt;
    private long nextActivityAt;
    private CompanionCatalogueMenu companionCatalogueMenu;
    private CompanionAcquisitionService companionAcquisitionService;
    private CompanionAcquisitionEvidenceAuthority companionEvidenceAuthority;
    private CompanionMarketplaceService companionMarketplaceService;
    private CompanionRescueEncounterService companionRescueEncounters;

    @Override public String id() { return "adventure"; }
    @Override public String displayName() { return "Adventure, Bestiary and Companions"; }
    @Override public java.util.List<String> dependencies() { return java.util.List.of("profiles"); }

    @Override
    public java.util.List<com.platinum.core.module.FeatureRegistry.Definition> features() {
        return java.util.List.of(
                new com.platinum.core.module.FeatureRegistry.Definition(
                        "adventure.core", "core.adventure.enabled", java.util.List.of(), false),
                new com.platinum.core.module.FeatureRegistry.Definition(
                        "adventure.bestiary", "core.adventure.bestiary.enabled", java.util.List.of("adventure.core"), false),
                new com.platinum.core.module.FeatureRegistry.Definition(
                        "adventure.pets", "core.adventure.pets.enabled", java.util.List.of("adventure.core"), false),
                new com.platinum.core.module.FeatureRegistry.Definition(
                        "adventure.pets.marketplace", "core.adventure.pets.marketplace.enabled",
                        java.util.List.of("adventure.pets"), false),
                new com.platinum.core.module.FeatureRegistry.Definition(
                        "adventure.pets.progression", "core.adventure.pets.progression.enabled",
                        java.util.List.of("adventure.pets"), false),
                new com.platinum.core.module.FeatureRegistry.Definition(
                        "adventure.pets.stable", "core.adventure.pets.stable.enabled",
                        java.util.List.of("adventure.pets"), false),
                new com.platinum.core.module.FeatureRegistry.Definition(
                        "adventure.exploration", "core.adventure.exploration.enabled",
                        java.util.List.of("adventure.core"), false),
                new com.platinum.core.module.FeatureRegistry.Definition(
                        "adventure.activities", "core.adventure.activities.enabled",
                        java.util.List.of("adventure.core"), false)
        );
    }

    @Override
    public void enable(ModuleContext context) {
        moduleContext = context;
        plugin = (Platinum) context.plugin();
        if (context.storageScope().isTest()) {
            context.markBlocked("Adventure remains disabled in Test Mode until profile, inventory, entity and reward state are fully isolated.");
            return;
        }
        petKey = com.platinum.core.persistence.PersistentDataKeys.key("platinum_companion");
        petOwnerKey = com.platinum.core.persistence.PersistentDataKeys.key("platinum_companion_owner");
        petInstanceKey = com.platinum.core.persistence.PersistentDataKeys.key("platinum_companion_instance");
        petRecoveryHealthKey = com.platinum.core.persistence.PersistentDataKeys.key("platinum_companion_recovery_health");

        boolean petsEnabled = context.isFeatureEnabled("adventure.pets");
        boolean marketplaceEnabled = context.isFeatureEnabled("adventure.pets.marketplace");
        boolean activitiesEnabled = context.isFeatureEnabled("adventure.activities");
        boolean anyGameplayEnabled = context.isFeatureEnabled("adventure.bestiary")
                || petsEnabled || context.isFeatureEnabled("adventure.exploration") || activitiesEnabled;
        if (!anyGameplayEnabled) return;

        context.registerListener(this);
        if (petsEnabled) {
            companionCatalogueMenu = new CompanionCatalogueMenu(plugin);
            companionEvidenceAuthority = new CompanionAcquisitionEvidenceAuthority(this::save);
            companionRescueEncounters = new CompanionRescueEncounterService();
            companionAcquisitionService = new CompanionAcquisitionService(
                    new ProfileCompanionAcquisitionVerifier(companionEvidenceAuthority::verify), this::save);
            context.registerListener(companionCatalogueMenu);
        }
        if (marketplaceEnabled) {
            try {
                companionMarketplaceService = new CompanionMarketplaceService(
                        new CompanionPurchaseJournal(plugin, context.storageScope()), this::save,
                        (ownerId, action, target, result, details) -> {
                            if (plugin.getAuditModule() == null) return;
                            PostCommitAudit.record(
                                    () -> plugin.getAuditModule().audit().record(
                                            ownerId.toString(), ownerId, action, target, result, details),
                                    message -> plugin.getLogger().warning("[Companions] " + message));
                        });
            } catch (IOException failure) {
                companionMarketplaceService = null;
                plugin.getLogger().severe("Companion marketplace disabled: purchase journal could not be opened safely: "
                        + failure.getMessage());
            }
        }
        if (activitiesEnabled) {
            nextActivityAt = System.currentTimeMillis() + activityIntervalMillis();
            context.runTaskTimer(this::tickActivity, 1200L, 1200L);
        }
        if (petsEnabled) context.runTaskTimer(this::recoverDueCompanions, 100L, 100L);
    }

    @Override
    public void disable() {
        activeActivityTarget = null;
        activeActivityToken = 0L;
        activeActivityEndsAt = 0L;
        companionCatalogueMenu = null;
        moduleContext = null;
        companionAcquisitionService = null;
        companionEvidenceAuthority = null;
        companionMarketplaceService = null;
        if (companionRescueEncounters != null) companionRescueEncounters.clear();
        companionRescueEncounters = null;
    }

    // Wild creature taming remains vanilla behaviour and does not automatically
    // create a Platinum companion. CP-02 acquisition is through the explicit
    // recruitment, rescue, achievement, quest, exploration, event or marketplace
    // routes represented by CompanionCatalogue and CompanionAcquisitionSource.





    /** Returns the server-configured marketplace view of a catalogue entry. */
    public CompanionCatalogueEntry marketplaceEntry(String catalogueId) {
        CompanionCatalogueEntry base = CompanionCatalogue.find(catalogueId).orElse(null);
        if (base == null) return null;
        if (companionMarketplaceService == null || plugin.getEconomyModule() == null
                || !enabled("pets.marketplace.enabled")) {
            return base.withMarketplacePrice(-1L);
        }
        var configuredPrice = CompanionMarketplacePricingRules.resolve(plugin.getConfig().get(
                "core.adventure.pets.marketplace.prices." + base.catalogueId()));
        if (configuredPrice.isEmpty()) return base.withMarketplacePrice(-1L);
        return base.withMarketplacePrice(configuredPrice.getAsLong());
    }

    public CompanionMarketplaceService.Result purchaseCompanion(Player player, String catalogueId) {
        if (player == null || !enabled("pets.enabled") || companionMarketplaceService == null) {
            return CompanionMarketplaceService.Result.MARKETPLACE_DISABLED;
        }
        CompanionCatalogueEntry entry = marketplaceEntry(catalogueId);
        if (entry == null || !entry.marketplaceEnabled()) {
            return CompanionMarketplaceService.Result.MARKETPLACE_DISABLED;
        }
        try {
            if (plugin.getEconomyModule() == null) return CompanionMarketplaceService.Result.ECONOMY_UNAVAILABLE;
            return companionMarketplaceService.purchase(profile(player), entry,
                    plugin.getEconomyModule().service());
        } catch (RuntimeException failure) {
            plugin.getLogger().warning("Companion marketplace purchase requires reconciliation: "
                    + failure.getMessage());
            return CompanionMarketplaceService.Result.REVIEW_REQUIRED;
        }
    }

    /** True when the durable marketplace history journal is available for this server profile. */
    public boolean companionMarketplaceHistoryAvailable() {
        return companionMarketplaceService != null && enabled("pets.marketplace.enabled");
    }

    /** Returns only the requesting player's bounded purchase history. */
    public java.util.List<CompanionPurchaseRecord> companionPurchaseHistory(Player player) {
        if (player == null || companionMarketplaceService == null || !enabled("pets.enabled")) {
            return java.util.List.of();
        }
        try {
            return companionMarketplaceService.history(player.getUniqueId(), 21);
        } catch (RuntimeException unavailable) {
            plugin.getLogger().warning("Companion purchase history is unavailable: " + unavailable.getMessage());
            return java.util.List.of();
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onCompanionPurchaseRecovery(PlayerJoinEvent event) {
        if (companionMarketplaceService == null || !enabled("pets.enabled")) return;
        try {
            if (plugin.getEconomyModule() == null) return;
            int recovered = companionMarketplaceService.reconcile(
                    profile(event.getPlayer()), plugin.getEconomyModule().service());
            if (recovered > 0) {
                event.getPlayer().sendMessage(Component.text(
                        "Your companion marketplace purchase has been reconciled.", NamedTextColor.GREEN));
            }
        } catch (RuntimeException failure) {
            plugin.getLogger().warning("Companion marketplace recovery deferred for "
                    + event.getPlayer().getUniqueId() + ": " + failure.getMessage());
        }
    }

    /**
     * Records a trusted recruitment/rescue proof after a server-side handler has
     * validated the event. Never call this directly from player-supplied input.
     */
    public boolean recordTrustedCompanionEvidence(
            Player player, CompanionAcquisitionEvidence evidence) {
        if (player == null || evidence == null || companionEvidenceAuthority == null
                || !enabled("pets.enabled")) return false;
        try {
            return companionEvidenceAuthority.issue(profile(player), evidence);
        } catch (RuntimeException failure) {
            plugin.getLogger().warning("Could not record companion acquisition evidence: " + failure.getMessage());            return false;        }    }    public CompanionAcquisitionService.Result acquireCompanion(
            Player player, String catalogueId, CompanionAcquisitionEvidence evidence) {
        if (player == null || catalogueId == null || evidence == null
                || !enabled("pets.enabled") || companionAcquisitionService == null) {
            return CompanionAcquisitionService.Result.INVALID_EVIDENCE;
        }
        CompanionCatalogueEntry entry = CompanionCatalogue.find(catalogueId).orElse(null);
        if (entry == null) return CompanionAcquisitionService.Result.UNSUPPORTED_SOURCE;
        try {
            return companionAcquisitionService.grant(profile(player), entry, evidence);
        } catch (RuntimeException failure) {
            plugin.getLogger().warning("Companion acquisition failed safely: " + failure.getMessage());
            return CompanionAcquisitionService.Result.SAVE_FAILED;
        }
    }


    /**
     * Claims the first profile-verified achievement, quest or event companion route.
     * The player supplies only the catalogue choice; evidence is rebuilt from
     * durable Platinum-owned completion flags and revalidated by the grant service.
     */
    public CompanionAcquisitionService.Result claimAvailableCompanion(Player player, String catalogueId) {
        if (player == null || !player.isOnline() || !enabled("pets.enabled")
                || companionAcquisitionService == null || catalogueId == null) {
            return CompanionAcquisitionService.Result.INVALID_EVIDENCE;
        }
        CompanionCatalogueEntry entry = CompanionCatalogue.find(catalogueId).orElse(null);
        if (entry == null) return CompanionAcquisitionService.Result.UNSUPPORTED_SOURCE;
        PlayerProfile owner;
        try {
            owner = profile(player);
        } catch (RuntimeException failure) {
            return CompanionAcquisitionService.Result.SAVE_FAILED;
        }

        boolean previouslyClaimed = false;
        if (entry.acquisitionSources().contains(CompanionAcquisitionSource.ACHIEVEMENT)) {
            for (String id : java.util.List.of("first_quest", "first_friend", "party_founder",
                    "guild_founder", "property_owner", "decorator", "challenge_first")) {
                if (owner.longStatistic("achievements." + id) == 1L) {
                    var result = acquireCompanion(player, catalogueId,
                            new CompanionAcquisitionEvidence(CompanionAcquisitionSource.ACHIEVEMENT,
                                    id, id, System.currentTimeMillis()));
                    if (result == CompanionAcquisitionService.Result.ALREADY_GRANTED) {
                        previouslyClaimed = true;
                    } else if (result != CompanionAcquisitionService.Result.INVALID_EVIDENCE
                            && result != CompanionAcquisitionService.Result.UNSUPPORTED_SOURCE) return result;
                }
            }
        }
        if (entry.acquisitionSources().contains(CompanionAcquisitionSource.QUEST)) {
            for (String id : java.util.List.of("gather_wood", "monster_hunter", "angler", "mine_ore",
                    "craft_item", "explore_biome", "complete_dungeon",
                    "event_participant", "interact_npc", "survive_night", "archaeology",
                    "treasure_hunter", "deliver_item")) {
                if (owner.longStatistic("quests." + id + ".completed") == 1L) {
                    var result = acquireCompanion(player, catalogueId,
                            new CompanionAcquisitionEvidence(CompanionAcquisitionSource.QUEST,
                                    id, id, System.currentTimeMillis()));
                    if (result == CompanionAcquisitionService.Result.ALREADY_GRANTED) {
                        previouslyClaimed = true;
                    } else if (result != CompanionAcquisitionService.Result.INVALID_EVIDENCE
                            && result != CompanionAcquisitionService.Result.UNSUPPORTED_SOURCE) return result;
                }
            }
        }
        if (entry.acquisitionSources().contains(CompanionAcquisitionSource.EVENT)
                && (owner.longStatistic("quests.event_participant.completed") == 1L
                || owner.longStatistic("challenges.weekly_event.completed") == 1L)) {
            var result = acquireCompanion(player, catalogueId, new CompanionAcquisitionEvidence(
                    CompanionAcquisitionSource.EVENT, "event_participant", "event_participant",
                    System.currentTimeMillis()));
            if (result == CompanionAcquisitionService.Result.ALREADY_GRANTED) previouslyClaimed = true;
            else if (result != CompanionAcquisitionService.Result.INVALID_EVIDENCE
                    && result != CompanionAcquisitionService.Result.UNSUPPORTED_SOURCE) return result;
        }
        if (entry.acquisitionSources().contains(CompanionAcquisitionSource.EXPLORATION)) {
            for (org.bukkit.block.Biome biome : RegistryAccess.registryAccess().getRegistry(RegistryKey.BIOME)) {
                String reference = biome.getKey().getKey().toLowerCase(Locale.ROOT);
                if (owner.longStatistic("adventure.biomes." + reference) != 1L) continue;
                var result = acquireCompanion(player, catalogueId,
                        new CompanionAcquisitionEvidence(CompanionAcquisitionSource.EXPLORATION,
                                reference, reference, System.currentTimeMillis()));
                if (result == CompanionAcquisitionService.Result.ALREADY_GRANTED) {
                    previouslyClaimed = true;
                } else if (result != CompanionAcquisitionService.Result.INVALID_EVIDENCE
                        && result != CompanionAcquisitionService.Result.UNSUPPORTED_SOURCE) return result;
            }
        }
        return previouslyClaimed ? CompanionAcquisitionService.Result.ALREADY_GRANTED
                : CompanionAcquisitionService.Result.INVALID_EVIDENCE;
    }

    /**
     * Opens a short-lived rescue claim window after the caller has independently
     * verified a qualifying server-side quest or encounter. This method does not
     * spawn a physical rescue encounter. Never call it from player-supplied arguments.
     */
    public java.util.Optional<UUID> beginTrustedCompanionRescue(
            Player player, String encounterId, String catalogueId) {
        if (player == null || !player.isOnline() || !enabled("pets.enabled")
                || companionRescueEncounters == null) return java.util.Optional.empty();
        return companionRescueEncounters.begin(player.getUniqueId(), encounterId, catalogueId,
                System.currentTimeMillis(), 15L * 60L * 1_000L).map(
                CompanionRescueEncounterService.Encounter::token);
    }

    /** True only while this online owner's exact NPC/family rescue window is active. */
    public boolean hasTrustedCompanionRescue(Player player, String encounterId, String catalogueId) {
        return player != null && player.isOnline() && enabled("pets.enabled")
                && companionRescueEncounters != null
                && companionRescueEncounters.find(player.getUniqueId(), encounterId, catalogueId,
                System.currentTimeMillis()).isPresent();
    }

    /** Completes the matching owner-bound encounter without accepting a player-supplied token. */
    public CompanionAcquisitionService.Result completeTrustedCompanionRescue(
            Player player, String encounterId, String catalogueId) {
        if (player == null || !player.isOnline() || companionRescueEncounters == null) {
            return CompanionAcquisitionService.Result.INVALID_EVIDENCE;
        }
        UUID token = companionRescueEncounters.find(player.getUniqueId(), encounterId, catalogueId,
                System.currentTimeMillis()).map(CompanionRescueEncounterService.Encounter::token).orElse(null);
        return token == null ? CompanionAcquisitionService.Result.INVALID_EVIDENCE
                : completeTrustedCompanionRescue(player, token);
    }

    /**
     * Completes only the rescue token previously issued to this online player.
     * The same proof is reused after a profile-save failure, so retries cannot
     * create a second rescue identity or a second companion.
     */
    public CompanionAcquisitionService.Result completeTrustedCompanionRescue(
            Player player, UUID encounterToken) {
        if (player == null || encounterToken == null || !player.isOnline()
                || !enabled("pets.enabled") || companionRescueEncounters == null) {
            return CompanionAcquisitionService.Result.INVALID_EVIDENCE;
        }
        CompanionRescueEncounterService.Encounter encounter = companionRescueEncounters
                .find(player.getUniqueId(), encounterToken, System.currentTimeMillis()).orElse(null);
        if (encounter == null) return CompanionAcquisitionService.Result.INVALID_EVIDENCE;
        CompanionAcquisitionEvidence evidence;
        try {
            evidence = new CompanionAcquisitionEvidence(CompanionAcquisitionSource.RESCUE,
                    encounter.token().toString(),
                    "rescue:" + encounter.encounterId() + ":" + encounter.catalogueId(),
                    System.currentTimeMillis());
        } catch (IllegalArgumentException invalid) {
            return CompanionAcquisitionService.Result.INVALID_EVIDENCE;
        }
        if (!recordTrustedCompanionEvidence(player, evidence)) {
            return CompanionAcquisitionService.Result.SAVE_FAILED;
        }
        CompanionAcquisitionService.Result result = acquireCompanion(
                player, encounter.catalogueId(), evidence);
        if (result == CompanionAcquisitionService.Result.GRANTED
                || result == CompanionAcquisitionService.Result.ALREADY_GRANTED) {
            companionRescueEncounters.complete(player.getUniqueId(), encounterToken,
                    System.currentTimeMillis());
        }
        return result;
    }

    /**
     * Recruits the nearest supported vanilla-tamed animal already owned by the
     * requesting player. Ownership is checked against Bukkit's tame owner; no
     * player-supplied entity UUID or acquisition proof is accepted.
     */
    public boolean recruitNearestOwnedCompanion(Player player) {
        if (player == null || !player.isOnline() || !enabled("pets.enabled")) return false;
        PlayerProfile ownerProfile;
        try {
            ownerProfile = profile(player);
        } catch (RuntimeException unavailable) {
            player.sendMessage(Component.text("Your companion profile is not available right now.", NamedTextColor.RED));
            return false;
        }

        Tameable candidate = player.getNearbyEntities(6.0D, 4.0D, 6.0D).stream()
                .filter(Tameable.class::isInstance)
                .map(Tameable.class::cast)
                .filter(entity -> entity.isValid() && entity.isTamed() && entity.getOwner() != null
                        && player.getUniqueId().equals(entity.getOwner().getUniqueId()))
                .filter(entity -> !isRegisteredCompanion(entity))
                .filter(entity -> CompanionCatalogue.entries().stream().anyMatch(entry ->
                        entry.entityType().equalsIgnoreCase(entity.getType().name())
                                && entry.acquisitionSources().contains(CompanionAcquisitionSource.RECRUITMENT)))
                .min(java.util.Comparator.comparingDouble(entity ->
                        entity.getLocation().distanceSquared(player.getLocation())))
                .orElse(null);
        if (candidate == null) {
            player.sendMessage(Component.text(
                    "Bring a tamed wolf, cat, horse or parrot close to you, then use /platinum companions recruit.",
                    NamedTextColor.YELLOW));
            return false;
        }

        CompanionCatalogueEntry entry = CompanionCatalogue.entries().stream()
                .filter(value -> value.entityType().equalsIgnoreCase(candidate.getType().name()))
                .findFirst().orElse(null);
        if (entry == null) return false;
        if (CompanionRoster.findByEntityId(ownerProfile, candidate.getUniqueId()).isPresent()) {
            player.sendMessage(Component.text("That animal is already in your companion roster.", NamedTextColor.YELLOW));
            return false;
        }
        if (CompanionRoster.findByCatalogueId(ownerProfile, entry.catalogueId()).isPresent()) {
            player.sendMessage(Component.text("You already have a registered " + entry.displayName() + ".", NamedTextColor.YELLOW));
            return false;
        }
        long owned = ownerProfile.contentInstances().values().stream()
                .filter(CompanionRoster::isCompanion).count();
        if (owned >= CompanionRosterRules.MAX_OWNED) {
            player.sendMessage(Component.text("Your saved companion collection is full.", NamedTextColor.YELLOW));
            return false;
        }

        long previousActive = ownerProfile.longStatistic("adventure.pets.active");
        com.platinum.core.content.ContentInstance recruited;
        try {
            int activeLimit = CompanionRosterRules.clampLimit(
                    plugin.getConfig().getInt("core.adventure.pets.maximum-per-player", 1));
            recruited = CompanionRoster.registerRecruitment(
                    ownerProfile, candidate.getUniqueId(), entry, activeLimit);
            ownerProfile.setLongStatistic("adventure.pets.active", CompanionRoster.activeCount(ownerProfile));
            save(ownerProfile);
        } catch (RuntimeException failure) {
            if (ownerProfile != null) {
                // Registration mutates only the in-memory profile until save succeeds.
                CompanionRoster.findByEntityId(ownerProfile, candidate.getUniqueId())
                        .ifPresent(record -> CompanionRoster.remove(ownerProfile, record.instanceId()));
                ownerProfile.setLongStatistic("adventure.pets.active", previousActive);
            }
            player.sendMessage(Component.text("Your companion could not be registered safely. Nothing was changed.", NamedTextColor.RED));
            plugin.getLogger().warning("Companion recruitment save failed: " + failure.getMessage());
            return false;
        }

        var data = candidate.getPersistentDataContainer();
        data.set(petKey, PersistentDataType.BYTE, (byte) 1);
        data.set(petOwnerKey, PersistentDataType.STRING, player.getUniqueId().toString());
        data.set(petInstanceKey, PersistentDataType.STRING, recruited.instanceId().toString());
        var maxHealth = candidate.getAttribute(Attribute.MAX_HEALTH);
        double maximum = maxHealth == null ? 0.0D : maxHealth.getValue();
        double fraction = maximum > 0.0D ? candidate.getHealth() / maximum : 1.0D;
        data.set(petRecoveryHealthKey, PersistentDataType.DOUBLE,                Math.max(0.05D, Math.min(1.0D, fraction)));
        applyCompanionName(candidate, recruited);        player.sendMessage(Component.text(entry.displayName() + " has joined your Platinum companion roster.",
                NamedTextColor.GREEN));        return true;
    }
    /** True when the owner-scoped companion catalogue is registered and enabled. */
    public boolean companionCatalogueAvailable() {
        return companionCatalogueMenu != null && enabled("pets.enabled");
    }

    public void openCompanionCatalogue(Player player) {        if (player == null) return;
        if (!enabled("pets.enabled") || companionCatalogueMenu == null) {
            player.sendMessage(Component.text("The companion catalogue is currently disabled.", NamedTextColor.YELLOW));
            return;
        }
        companionCatalogueMenu.open(player);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onTameFinalized(EntityTameEvent event) {
        if (!(event.getEntity() instanceof Tameable tameable)) return;
        var data = tameable.getPersistentDataContainer();
        if (data.getOrDefault(petKey, PersistentDataType.BYTE, (byte) 0) != 1) return;

        // Check after every plugin has finished handling the tame event. A
        // MONITOR listener must not assume it was the final cancellation.
        moduleContext.runTaskLater(() -> {
            if (tameable.isTamed()) return;
            var currentData = tameable.getPersistentDataContainer();
            if (currentData.getOrDefault(petKey, PersistentDataType.BYTE, (byte) 0) != 1) return;
            String owner = currentData.get(petOwnerKey, PersistentDataType.STRING);
            String instance = currentData.get(petInstanceKey, PersistentDataType.STRING);
            PlayerProfile profile = null;
            long previousActive = 0L, previousTamed = 0L;
            com.platinum.core.content.ContentInstance removed = null;
            try {
                profile = profile(UUID.fromString(owner));
                previousActive = profile.longStatistic("adventure.pets.active");
                previousTamed = profile.longStatistic("adventure.pets.tamed");
                if (instance != null) {
                    try { removed = CompanionRoster.remove(profile, UUID.fromString(instance)).orElse(null); }
                    catch (IllegalArgumentException ignored) { }
                }
                profile.setLongStatistic("adventure.pets.active", CompanionRoster.activeCount(profile));
                profile.setLongStatistic("adventure.pets.tamed", Math.max(0L, previousTamed - 1L));
                save(profile);
            } catch (RuntimeException failure) {
                if (profile != null) {
                    if (removed != null && profile.contentInstance(removed.instanceId()).isEmpty()) {
                        profile.addContentInstance(removed);
                    }
                    profile.setLongStatistic("adventure.pets.active", previousActive);
                    profile.setLongStatistic("adventure.pets.tamed", previousTamed);
                }
                plugin.getLogger().warning("Cancelled companion taming rollback failed: " + failure.getMessage());
            }
            currentData.remove(petKey);
            currentData.remove(petOwnerKey);
            currentData.remove(petInstanceKey);
            currentData.remove(petRecoveryHealthKey);
        }, 0L);
    }

    @EventHandler
    public void onCompanionChunkLoad(ChunkLoadEvent event) {
        for (Entity entity : event.getChunk().getEntities()) {
            if (!(entity instanceof Tameable tameable) || !isRegisteredCompanion(tameable)) continue;
            var data = tameable.getPersistentDataContainer();
            String rawOwner = data.get(petOwnerKey, PersistentDataType.STRING);
            String rawInstance = data.get(petInstanceKey, PersistentDataType.STRING);
            if (rawOwner == null || rawInstance == null) continue;
            try {
                PlayerProfile ownerProfile = profile(UUID.fromString(rawOwner));
                UUID instanceId = UUID.fromString(rawInstance);
                com.platinum.core.content.ContentInstance record =
                        CompanionRoster.findByInstanceId(ownerProfile, instanceId).orElse(null);
                if (record == null) {
                    // The owner released this pet from Platinum; preserve vanilla taming.
                    data.remove(petKey);
                    data.remove(petOwnerKey);
                    data.remove(petInstanceKey);
                    data.remove(petRecoveryHealthKey);
                    continue;
                }
                String state = record.metadata().getOrDefault(CompanionRoster.STATE, "active");
                String storedEntity = record.metadata().get(CompanionRoster.ENTITY_UUID);
                UUID storedEntityId = storedEntity == null ? null : UUID.fromString(storedEntity);
                if (CompanionRoster.State.RECOVERING.name().equalsIgnoreCase(state)
                        && tameable.isValid() && !tameable.isDead()
                        && tameable.getUniqueId().equals(storedEntityId)) {
                    long previousActive = ownerProfile.longStatistic("adventure.pets.active");
                    CompanionRoster.reattach(ownerProfile, instanceId, tameable.getUniqueId());
                    ownerProfile.setLongStatistic("adventure.pets.active",
                            CompanionRoster.activeCount(ownerProfile));
                    try {
                        save(ownerProfile);
                        applyCompanionName(tameable, CompanionRoster.findByInstanceId(
                                ownerProfile, instanceId).orElseThrow());
                    } catch (RuntimeException saveFailure) {
                        ownerProfile.updateContentInstance(record);
                        ownerProfile.setLongStatistic("adventure.pets.active", previousActive);
                        plugin.getLogger().warning("A living companion's interrupted recovery could not be reconciled: "
                                + saveFailure.getMessage());
                    }
                } else if (CompanionRosterRules.shouldRemoveLoadedEntity(state, storedEntityId,
                        tameable.getUniqueId())) {
                    tameable.remove();
                } else {
                    applyCompanionName(tameable, record);
                }
            } catch (RuntimeException failure) {
                plugin.getLogger().warning("Could not reconcile a loaded companion entity safely: " + failure.getMessage());
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onCompanionDeath(EntityDeathEvent event) {
        if (!(event.getEntity() instanceof Tameable tameable)) return;
        var data = tameable.getPersistentDataContainer();
        if (data.getOrDefault(petKey, PersistentDataType.BYTE, (byte) 0) != 1) return;
        try {
            String ownerText = data.get(petOwnerKey, PersistentDataType.STRING);
            String instanceText = data.get(petInstanceKey, PersistentDataType.STRING);
            UUID ownerId = UUID.fromString(ownerText);
            UUID instanceId = UUID.fromString(instanceText);
            PlayerProfile ownerProfile = profile(ownerId);
            com.platinum.core.content.ContentInstance record =
                    CompanionRoster.findByInstanceId(ownerProfile, instanceId).orElse(null);
            if (record == null) return;
            if (!CompanionRoster.State.RECOVERING.name().equalsIgnoreCase(
                    record.metadata().getOrDefault(CompanionRoster.STATE, ""))) {
                double savedHealth = data.getOrDefault(petRecoveryHealthKey,
                        PersistentDataType.DOUBLE, 0.5D);
                if (!prepareCompanionRecovery(tameable, savedHealth)) {
                    plugin.getLogger().warning("Companion death had no safe durable recovery transition for "
                            + tameable.getUniqueId() + "; vanilla drops were preserved.");
                    return;
                }
                record = CompanionRoster.findByInstanceId(ownerProfile, instanceId).orElse(null);
                if (record == null) return;
            }
            CompanionRecoverySnapshot.fromMetadata(record.metadata())
                    .removeCapturedItemsFromDrops(event.getDrops());
            Player onlineOwner = plugin.getServer().getPlayer(ownerId);
            if (onlineOwner != null) onlineOwner.sendMessage(Component.text(
                    "Your companion has been defeated. Its saved record will recover after the configured delay when its home area is safely loaded.",
                    NamedTextColor.YELLOW));
        } catch (RuntimeException failure) {
            plugin.getLogger().warning("Companion death recovery could not be confirmed; vanilla drops were preserved: "
                    + failure.getMessage());
        }
    }

    /**
     * Persist the companion's recovery snapshot before a lethal hit is allowed
     * to finish. If persistence fails, cancel the hit rather than lose the
     * companion's identity, inventory or equipment.
     */
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onCompanionDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Tameable tameable)
                || !(event.getEntity() instanceof org.bukkit.entity.LivingEntity living)) return;
        if (dataMarker(tameable) != 1 || event.getFinalDamage() < living.getHealth()) return;
        if (!restoreCompanionMarker(tameable)) return;

        var maxHealth = living.getAttribute(Attribute.MAX_HEALTH);
        double maximum = maxHealth == null ? 0.0D : maxHealth.getValue();
        double fraction = Double.isFinite(maximum) && maximum > 0.0D
                ? Math.max(0.05D, Math.min(1.0D, living.getHealth() / maximum)) : 0.5D;
        tameable.getPersistentDataContainer().set(petRecoveryHealthKey, PersistentDataType.DOUBLE, fraction);

        String ownerText = tameable.getPersistentDataContainer().get(petOwnerKey, PersistentDataType.STRING);
        String instanceText = tameable.getPersistentDataContainer().get(petInstanceKey, PersistentDataType.STRING);
        UUID ownerId;
        UUID instanceId;
        try {
            ownerId = UUID.fromString(ownerText);
            instanceId = UUID.fromString(instanceText);
            if (!prepareCompanionRecovery(tameable, fraction)) {
                event.setCancelled(true);
                return;
            }
        } catch (RuntimeException failure) {
            event.setCancelled(true);
            plugin.getLogger().warning("Lethal companion damage was cancelled because recovery could not be saved: "
                    + failure.getMessage());
            Player owner = ownerText == null ? null : safeOnlinePlayer(ownerText);
            if (owner != null) owner.sendMessage(Component.text(
                    "Your companion was protected because its recovery record could not be saved. Please try again shortly.",
                    NamedTextColor.RED));
            return;
        }

        try {
            moduleContext.runTaskLater(() -> rollbackCompanionRecoveryIfAlive(
                    tameable, ownerId, instanceId), 1L);
        } catch (RuntimeException schedulingFailure) {
            rollbackCompanionRecoveryIfAlive(tameable, ownerId, instanceId);
            event.setCancelled(true);
            plugin.getLogger().warning("Lethal companion damage was cancelled because recovery rollback could not be scheduled: "
                    + schedulingFailure.getMessage());
        }
    }

    private int dataMarker(Tameable tameable) {
        return tameable.getPersistentDataContainer().getOrDefault(
                petKey, PersistentDataType.BYTE, (byte) 0);
    }

    private Player safeOnlinePlayer(String rawOwner) {
        try {
            return plugin.getServer().getPlayer(UUID.fromString(rawOwner));
        } catch (RuntimeException invalidOwner) {
            return null;
        }
    }

    private boolean prepareCompanionRecovery(Tameable tameable, double healthFraction) {
        var data = tameable.getPersistentDataContainer();
        UUID ownerId = UUID.fromString(data.get(petOwnerKey, PersistentDataType.STRING));
        UUID instanceId = UUID.fromString(data.get(petInstanceKey, PersistentDataType.STRING));
        PlayerProfile ownerProfile = profile(ownerId);
        com.platinum.core.content.ContentInstance previous =
                CompanionRoster.findByInstanceId(ownerProfile, instanceId).orElse(null);
        if (previous == null) return false;
        String state = previous.metadata().getOrDefault(CompanionRoster.STATE, "active");
        String storedEntity = previous.metadata().get(CompanionRoster.ENTITY_UUID);
        if (storedEntity != null && !storedEntity.equals(tameable.getUniqueId().toString())) return false;
        if (CompanionRoster.State.RECOVERING.name().equalsIgnoreCase(state)) return true;
        if (!CompanionRoster.State.ACTIVE.name().equalsIgnoreCase(state)) return false;

        long previousActive = ownerProfile.longStatistic("adventure.pets.active");
        long delaySeconds = clamp(
                plugin.getConfig().getLong("core.adventure.pets.recovery-delay-seconds", 60L),
                5L, 86_400L);
        long recoveryAt = Math.addExact(System.currentTimeMillis(),
                Math.multiplyExact(delaySeconds, 1_000L));
        Location lastHome = tameable.getLocation();
        if (lastHome.getWorld() == null) {
            throw new IllegalStateException("Companion recovery location has no loaded world.");
        }
        CompanionRecoverySnapshot snapshot = CompanionRecoverySnapshot.capture(tameable, healthFraction);
        data.set(petRecoveryHealthKey, PersistentDataType.DOUBLE, snapshot.healthFraction());
        CompanionRoster.markRecoverable(ownerProfile, instanceId, recoveryAt,
                lastHome.getWorld().getKey().toString(),
                lastHome.getBlockX(), lastHome.getBlockY(), lastHome.getBlockZ(), snapshot);
        ownerProfile.setLongStatistic("adventure.pets.active", CompanionRoster.activeCount(ownerProfile));
        try {
            save(ownerProfile);
        } catch (RuntimeException failure) {
            ownerProfile.updateContentInstance(previous);
            ownerProfile.setLongStatistic("adventure.pets.active", previousActive);
            throw failure;        }
        return true;
    }
    private void rollbackCompanionRecoveryIfAlive(Tameable tameable, UUID ownerId, UUID instanceId) {
        if (tameable == null || !tameable.isValid() || tameable.isDead()) return;        PlayerProfile ownerProfile = null;
        com.platinum.core.content.ContentInstance previous = null;
        long previousActive = 0L;        try {
            ownerProfile = profile(ownerId);
            previous = CompanionRoster.findByInstanceId(ownerProfile, instanceId).orElse(null);
            if (previous == null || !CompanionRoster.State.RECOVERING.name().equalsIgnoreCase(
                    previous.metadata().getOrDefault(CompanionRoster.STATE, ""))) return;
            if (!tameable.getUniqueId().toString().equals(
                    previous.metadata().get(CompanionRoster.ENTITY_UUID))) return;
            previousActive = ownerProfile.longStatistic("adventure.pets.active");
            CompanionRoster.reattach(ownerProfile, instanceId, tameable.getUniqueId());
            ownerProfile.setLongStatistic("adventure.pets.active", CompanionRoster.activeCount(ownerProfile));
            save(ownerProfile);
        } catch (RuntimeException failure) {
            if (ownerProfile != null && previous != null) {
                ownerProfile.updateContentInstance(previous);
                ownerProfile.setLongStatistic("adventure.pets.active", previousActive);
            }
            plugin.getLogger().warning("Cancelled companion death could not be reconciled back to ACTIVE: "
                    + failure.getMessage());
        }
    }

    /**
     * Recovers defeated companions only for online owners and only at their
     * saved home anchor when that world/chunk is already loaded and safe.
     * This loop never requests a chunk load.
     */
    private void recoverDueCompanions() {
        if (!enabled("pets.enabled")) return;
        long now = System.currentTimeMillis();
        for (Player owner : plugin.getServer().getOnlinePlayers()) {
            PlayerProfile profile;
            try {
                profile = profile(owner);
            } catch (RuntimeException unavailable) {
                continue;
            }
            java.util.List<com.platinum.core.content.ContentInstance> due = profile.contentInstances()
                    .values().stream()
                    .filter(CompanionRoster::isCompanion)
                    .filter(instance -> CompanionRoster.State.RECOVERING.name().equalsIgnoreCase(
                            instance.metadata().getOrDefault(CompanionRoster.STATE, "")))
                    .filter(instance -> CompanionRoster.recoveryAt(instance) > 0L
                            && CompanionRoster.recoveryAt(instance) <= now)
                    .toList();
            for (com.platinum.core.content.ContentInstance original : due) {
                recoverCompanionAtHome(owner, profile, original);
            }
        }
    }

    private void recoverCompanionAtHome(Player owner, PlayerProfile profile,
                                        com.platinum.core.content.ContentInstance original) {
        Tameable spawned = null;
        long previousActive = profile.longStatistic("adventure.pets.active");
        try {
            String storedEntity = original.metadata().get(CompanionRoster.ENTITY_UUID);
            if (storedEntity != null) {
                Entity existing = plugin.getServer().getEntity(UUID.fromString(storedEntity));
                if (existing instanceof Tameable living && living.isValid() && !living.isDead()
                        && living.isTamed() && living.getOwner() != null
                        && owner.getUniqueId().equals(living.getOwner().getUniqueId())
                        && dataMarker(living) == 1
                        && owner.getUniqueId().toString().equals(living.getPersistentDataContainer()
                                .get(petOwnerKey, PersistentDataType.STRING))
                        && original.instanceId().toString().equals(living.getPersistentDataContainer()
                                .get(petInstanceKey, PersistentDataType.STRING))) {
                    CompanionRoster.reattach(profile, original.instanceId(), living.getUniqueId());
                    profile.setLongStatistic("adventure.pets.active", CompanionRoster.activeCount(profile));
                    try {
                        save(profile);
                    } catch (RuntimeException saveFailure) {
                        profile.updateContentInstance(original);
                        profile.setLongStatistic("adventure.pets.active", previousActive);
                        throw saveFailure;
                    }
                    owner.sendMessage(Component.text(
                            "Your companion was already safe; its saved roster has been reconciled.",
                            NamedTextColor.GREEN));
                    return;
                }
            }
            String worldKey = original.metadata().get(CompanionRoster.HOME_WORLD);
            int x = Integer.parseInt(original.metadata().get(CompanionRoster.HOME_X));
            int y = Integer.parseInt(original.metadata().get(CompanionRoster.HOME_Y));
            int z = Integer.parseInt(original.metadata().get(CompanionRoster.HOME_Z));
            org.bukkit.World homeWorld = plugin.getServer().getWorlds().stream()
                    .filter(world -> world.getKey().toString().equals(worldKey))
                    .findFirst().orElse(null);
            if (homeWorld == null) return;
            Location home = new Location(homeWorld, x + 0.5D, y, z + 0.5D);
            Location destination = safeCompanionSpawnAt(owner, home);
            if (destination == null) return;

            EntityType type = EntityType.valueOf(
                    original.metadata().get(CompanionRoster.ENTITY_TYPE).toUpperCase(Locale.ROOT));
            Entity entity = destination.getWorld().spawnEntity(destination, type);
            if (!(entity instanceof Tameable tameable)) {
                entity.remove();
                plugin.getLogger().warning("A recovering companion has an unsupported entity type: " + type);
                return;
            }
            spawned = tameable;
            tameable.setOwner(owner);
            tameable.setTamed(true);
            var data = tameable.getPersistentDataContainer();
            data.set(petKey, PersistentDataType.BYTE, (byte) 1);
            data.set(petOwnerKey, PersistentDataType.STRING, owner.getUniqueId().toString());
            data.set(petInstanceKey, PersistentDataType.STRING, original.instanceId().toString());
            CompanionRecoverySnapshot recoverySnapshot =
                    CompanionRecoverySnapshot.fromMetadata(original.metadata());
            recoverySnapshot.restore(tameable);
            data.set(petRecoveryHealthKey, PersistentDataType.DOUBLE,
                    recoverySnapshot.healthFraction());
            applyCompanionName(tameable, original);

            CompanionRoster.reattach(profile, original.instanceId(), tameable.getUniqueId());
            profile.setLongStatistic("adventure.pets.active", CompanionRoster.activeCount(profile));
            try {
                save(profile);
            } catch (RuntimeException failure) {
                profile.updateContentInstance(original);
                profile.setLongStatistic("adventure.pets.active", previousActive);
                tameable.remove();
                throw failure;            }
            owner.sendMessage(Component.text("Your companion has recovered and returned home.", NamedTextColor.GREEN));
        } catch (RuntimeException failure) {
            if (spawned != null && spawned.isValid()) spawned.remove();
            plugin.getLogger().warning("Companion recovery was deferred safely: " + failure.getMessage());
        }
    }

    private Location safeCompanionSpawnAt(Player actor, Location home) {
        if (actor == null || home == null || home.getWorld() == null) return null;
        var world = home.getWorld();
        int baseX = home.getBlockX(), baseY = home.getBlockY(), baseZ = home.getBlockZ();
        for (int radius = 1; radius <= 3; radius++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) continue;
                    Location candidate = new Location(world, baseX + dx + 0.5D, baseY,
                            baseZ + dz + 0.5D);
                    if (!world.isChunkLoaded(candidate.getBlockX() >> 4, candidate.getBlockZ() >> 4)) continue;
                    if (actor.getWorld().equals(world) && actor.getLocation().distanceSquared(candidate) < 4.0D) continue;
                    if (safeCompanionLocation(candidate) && maySpawnOwnedEntity(actor, candidate)) return candidate;
                }
            }
        }
        return null;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onCompanionInteract(PlayerInteractEntityEvent event) {
        Player player = event.getPlayer();
        if (!player.isSneaking() || !(event.getRightClicked() instanceof Tameable tameable)) return;
        if (!restoreCompanionMarker(tameable)) return;
        var data = tameable.getPersistentDataContainer();
        if (data.getOrDefault(petKey, PersistentDataType.BYTE, (byte) 0) != 1) return;
        String owner = data.get(petOwnerKey, PersistentDataType.STRING);
        if (!player.getUniqueId().toString().equals(owner)) {
            player.sendMessage(Component.text("This companion belongs to another player.", NamedTextColor.RED));
            return;
        }
        event.setCancelled(true);
        org.bukkit.inventory.ItemStack mainHand = player.getInventory().getItemInMainHand();
        org.bukkit.inventory.ItemStack offHand = player.getInventory().getItemInOffHand();
        EquipmentSlot nameTagHand = null;
        org.bukkit.inventory.ItemStack nameTag = null;
        if (event.getHand() == EquipmentSlot.HAND && mainHand.getType() == Material.NAME_TAG) {
            nameTagHand = EquipmentSlot.HAND;
            nameTag = mainHand;
        } else if (event.getHand() == EquipmentSlot.OFF_HAND && offHand.getType() == Material.NAME_TAG) {
            nameTagHand = EquipmentSlot.OFF_HAND;
            nameTag = offHand;
        } else if (mainHand.getType() == Material.NAME_TAG) {
            nameTagHand = EquipmentSlot.HAND;
            nameTag = mainHand;
        } else if (offHand.getType() == Material.NAME_TAG) {
            nameTagHand = EquipmentSlot.OFF_HAND;
            nameTag = offHand;
        }
        if (enabled("pets.enabled") && nameTagHand != null) {
            renameCompanion(player, tameable, nameTagHand, nameTag);
            return;
        }
        boolean holdingLead = player.getInventory().getItemInMainHand().getType() == Material.LEAD
                || player.getInventory().getItemInOffHand().getType() == Material.LEAD;
        if (holdingLead && enabled("pets.enabled") && enabled("pets.stable.enabled")) {
            stableCompanion(player, tameable);
            return;
        }
        boolean holdingShears = player.getInventory().getItemInMainHand().getType() == Material.SHEARS
                || player.getInventory().getItemInOffHand().getType() == Material.SHEARS;
        if (holdingShears) {
            try {
                PlayerProfile profile = profile(player);
                long previous = profile.longStatistic("adventure.pets.active");
                String rawInstance = data.get(petInstanceKey, PersistentDataType.STRING);
                var removed = rawInstance == null ? java.util.Optional.<com.platinum.core.content.ContentInstance>empty()
                        : CompanionRoster.remove(profile, UUID.fromString(rawInstance));
                profile.setLongStatistic("adventure.pets.active", CompanionRoster.activeCount(profile));
                try {
                    save(player, profile);
                } catch (RuntimeException failure) {
                    profile.setLongStatistic("adventure.pets.active", previous);
                    removed.ifPresent(profile::addContentInstance);
                    throw failure;
                }
                data.remove(petKey);
                data.remove(petOwnerKey);
                data.remove(petInstanceKey);
                data.remove(petRecoveryHealthKey);
                player.sendMessage(Component.text("Companion released from your Platinum roster. Vanilla ownership remains unchanged.", NamedTextColor.YELLOW));
            } catch (RuntimeException failure) {
                player.sendMessage(Component.text("The companion could not be released because your profile could not be saved.", NamedTextColor.RED));
                plugin.getLogger().warning("Companion release failed: " + failure.getMessage());
            }
            return;
        }
        if (!enabled("pets.enabled")) {
            player.sendMessage(Component.text("Companion controls are disabled; hold shears to release this companion from the Platinum roster.", NamedTextColor.GRAY));
            return;
        }
        if (!(event.getRightClicked() instanceof Sittable sittable)) {
            player.sendMessage(Component.text("This companion does not support sit/follow commands.", NamedTextColor.GRAY));
            return;
        }
        sittable.setSitting(!sittable.isSitting());
        player.sendMessage(sittable.isSitting()
                ? Component.text("Your companion will stay here.", NamedTextColor.YELLOW)
                : Component.text("Your companion will follow you.", NamedTextColor.GREEN));
    }


    @EventHandler(ignoreCancelled = true)
    public void onOwnerDamaged(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player owner)
                || !(event.getDamager() instanceof Monster attacker)
                || !enabled("pets.enabled")) return;
        PlayerProfile ownerProfile;
        try {
            ownerProfile = profile(owner);        } catch (RuntimeException unavailable) {
            return;
        }
        for (Entity nearby : owner.getNearbyEntities(16.0D, 8.0D, 16.0D)) {            if (!(nearby instanceof Tameable tameable)
                    || !(nearby instanceof org.bukkit.entity.Mob mob)
                    || !isRegisteredCompanion(tameable)
                    || !owner.getUniqueId().toString().equals(                            tameable.getPersistentDataContainer().get(petOwnerKey, PersistentDataType.STRING))) continue;
            String rawInstance = tameable.getPersistentDataContainer()
                    .get(petInstanceKey, PersistentDataType.STRING);
            if (rawInstance == null) continue;            try {
                UUID instanceId = UUID.fromString(rawInstance);
                var record = CompanionRoster.findByInstanceId(ownerProfile, instanceId).orElse(null);
                if (record == null
                        || !CompanionRoster.State.ACTIVE.name().equalsIgnoreCase(
                                record.metadata().getOrDefault(CompanionRoster.STATE, ""))) continue;
                if (CompanionRoster.stance(record) == CompanionStance.DEFEND) {
                    mob.setTarget(attacker);
                }
            } catch (IllegalArgumentException ignored) {
                // Invalid legacy entity metadata is not allowed to influence targeting.
            }
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onMobDeath(EntityDeathEvent event) {
        if (!(event.getEntity() instanceof Monster monster) || monster.fromMobSpawner()
                || event.getEntity().getKiller() == null) return;
        Player killer = event.getEntity().getKiller();
        String species = monster.getType().name().toLowerCase(Locale.ROOT);
        if (enabled("bestiary.enabled")) {
            PlayerProfile bestiaryProfile = null;
            long previous = 0L, previousDiscoveries = 0L;
            try {
                bestiaryProfile = profile(killer);
                String key = "adventure.bestiary." + species;
                previous = bestiaryProfile.longStatistic(key);
                previousDiscoveries = bestiaryProfile.longStatistic("adventure.bestiary.discovered");
                bestiaryProfile.addLongStatistic(key, 1L);
                if (previous == 0L) bestiaryProfile.addLongStatistic("adventure.bestiary.discovered", 1L);
                save(killer, bestiaryProfile);
                if (previous == 0L) killer.sendMessage(Component.text("Bestiary discovery: " + species.replace('_', ' ') + "!", NamedTextColor.LIGHT_PURPLE));
            } catch (RuntimeException failure) {
                if (bestiaryProfile != null) {
                    bestiaryProfile.setLongStatistic("adventure.bestiary." + species, previous);
                    bestiaryProfile.setLongStatistic("adventure.bestiary.discovered", previousDiscoveries);
                }
                plugin.getLogger().warning("Bestiary progress could not be saved: " + failure.getMessage());
            }
        }
        awardNearbyCompanionExperience(killer);
        advanceActivity(killer, monster.getType().name());
    }

    private void awardNearbyCompanionExperience(Player owner) {
        if (!enabled("pets.enabled") || !enabled("pets.progression.enabled")) return;
        int range = clamp(plugin.getConfig().getInt("core.adventure.pets.progression.range-blocks", 12), 4, 32);
        long award = clamp(plugin.getConfig().getLong("core.adventure.pets.progression.xp-per-kill", 5L), 1L, 25L);
        int maximumLevel = clamp(plugin.getConfig().getInt("core.adventure.pets.progression.maximum-level", 20), 1, 100);
        long experiencePerLevel = clamp(plugin.getConfig().getLong(
                "core.adventure.pets.progression.experience-per-level", 100L), 10L, 10_000L);
        PlayerProfile profile = null;
        com.platinum.core.content.ContentInstance selected = null;
        double nearestDistance = (double) range * range;
        try {
            profile = profile(owner);
            for (var instance : profile.contentInstances().values()) {
                if (!CompanionRoster.isCompanion(instance)
                        || !CompanionRoster.State.ACTIVE.name().equalsIgnoreCase(
                        instance.metadata().getOrDefault(CompanionRoster.STATE, "active"))) continue;
                String rawEntityId = instance.metadata().get(CompanionRoster.ENTITY_UUID);
                if (rawEntityId == null) continue;
                UUID entityId;
                try { entityId = UUID.fromString(rawEntityId); }
                catch (IllegalArgumentException invalidId) { continue; }
                Entity entity = plugin.getServer().getEntity(entityId);
                if (!(entity instanceof Tameable tameable) || !entity.isValid() || entity.isDead()
                        || tameable.getOwner() == null
                        || !owner.getUniqueId().equals(tameable.getOwner().getUniqueId())
                        || !entity.getWorld().equals(owner.getWorld())) continue;
                double distance = entity.getLocation().distanceSquared(owner.getLocation());
                if (distance <= nearestDistance) {
                    nearestDistance = distance;
                    selected = instance;
                }
            }
            if (selected == null) return;
            var result = CompanionRoster.awardExperience(profile, selected.instanceId(),
                    award, maximumLevel, experiencePerLevel);
            if (result.instance().experience() == selected.experience()) return;
            try {
                save(owner, profile);
            } catch (RuntimeException saveFailure) {
                profile.updateContentInstance(selected);
                throw saveFailure;
            }
            if (result.levelledUp()) {
                String companionName = result.instance().customName().isBlank()
                        ? result.instance().metadata().getOrDefault(CompanionRoster.ENTITY_TYPE, "Companion")
                        : result.instance().customName();
                owner.sendMessage(Component.text(companionName + " reached companion level "
                        + result.instance().level() + "!", NamedTextColor.GOLD));
            }
        } catch (RuntimeException failure) {
            if (profile != null && selected != null) profile.updateContentInstance(selected);
            plugin.getLogger().warning("Nearby companion progression could not be saved: " + failure.getMessage());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBiomeEnter(PlayerMoveEvent event) {
        if (!enabled("exploration.enabled") || event.getTo() == null) return;
        if (event.getFrom().getWorld() != event.getTo().getWorld()
                || (event.getFrom().getBlockX() == event.getTo().getBlockX()
                && event.getFrom().getBlockY() == event.getTo().getBlockY()
                && event.getFrom().getBlockZ() == event.getTo().getBlockZ())) return;
        Player player = event.getPlayer();
        String biome = event.getTo().getBlock().getBiome().getKey().getKey().toUpperCase(Locale.ROOT).toLowerCase(Locale.ROOT);
        String key = "adventure.biomes." + biome;
        try {
            PlayerProfile profile = profile(player);
            if (profile.longStatistic(key) != 0L) return;
            long discovered = profile.longStatistic("adventure.biomes.discovered");
            if (discovered >= clamp(plugin.getConfig().getInt("core.adventure.exploration.maximum-biomes", 256), 1, 512)) return;
            profile.setLongStatistic(key, 1L);
            profile.setLongStatistic("adventure.biomes.discovered", discovered + 1L);
            try {
                save(player, profile);
            } catch (RuntimeException failure) {                profile.setLongStatistic(key, 0L);
                profile.setLongStatistic("adventure.biomes.discovered", discovered);
                throw failure;
            }
            player.sendMessage(Component.text("New biome discovered: " + biome.replace('_', ' ') + "!", NamedTextColor.AQUA));
        } catch (RuntimeException failure) {
            plugin.getLogger().warning("Biome discovery could not be saved: " + failure.getMessage());
        }
    }

    private void tickActivity() {
        if (!enabled("activities.enabled")) {
            activeActivityTarget = null;
            return;
        }
        long now = System.currentTimeMillis();
        if (activeActivityTarget != null && now >= activeActivityEndsAt) {
            broadcast(Component.text("Wildlife Survey has ended.", NamedTextColor.GRAY));
            activeActivityTarget = null;
            activeActivityToken = 0L;
        }
        if (activeActivityTarget == null && now >= nextActivityAt) startActivity(now);
    }

    private void startActivity(long now) {
        String[] targets = ACTIVITY_TARGETS.toArray(String[]::new);
        activeActivityTarget = targets[ThreadLocalRandom.current().nextInt(targets.length)];
        activeActivityToken = now;
        long durationMinutes = clamp(plugin.getConfig().getLong("core.adventure.activities.duration-minutes", 20L), 5L, 60L);
        activeActivityEndsAt = now + durationMinutes * 60_000L;
        nextActivityAt = activeActivityEndsAt + activityIntervalMillis();
        broadcast(Component.text("Wildlife Survey: hunt " + activeActivityTarget.toLowerCase(Locale.ROOT)
                + " for " + durationMinutes + " minutes. First to " + activityTarget() + " earns a bonus!", NamedTextColor.GOLD));
    }

    private void advanceActivity(Player player, String species) {
        if (!enabled("activities.enabled") || activeActivityTarget == null
                || !activeActivityTarget.equalsIgnoreCase(species)
                || System.currentTimeMillis() >= activeActivityEndsAt) return;
        try {
            PlayerProfile profile = profile(player);
            String prefix = "adventure.activity." + activeActivityToken + ".";
            if (profile.longStatistic(prefix + "completed") == 1L) return;
            long oldProgress = profile.longStatistic(prefix + "progress");
            long oldCompleted = profile.longStatistic(prefix + "completed");
            long oldTotal = profile.longStatistic("adventure.activities.completed");
            long target = activityTarget();
            long progress = Math.min(target, oldProgress + 1L);
            profile.setLongStatistic(prefix + "progress", progress);
            if (progress >= target) {
                profile.setLongStatistic(prefix + "completed", 1L);
                profile.setLongStatistic("adventure.activities.completed", oldTotal + 1L);
            }
            try {
                save(player, profile);
            } catch (RuntimeException failure) {
                profile.setLongStatistic(prefix + "progress", oldProgress);
                profile.setLongStatistic(prefix + "completed", oldCompleted);
                profile.setLongStatistic("adventure.activities.completed", oldTotal);
                throw failure;
            }
            if (progress >= target) {
                int reward = clamp(plugin.getConfig().getInt("core.adventure.activities.reward-xp", 50), 1, 500);
                player.giveExp(reward);
                player.sendMessage(Component.text("Wildlife Survey complete! +" + reward + " XP", NamedTextColor.GOLD));
            } else {
                player.sendMessage(Component.text("Wildlife Survey: " + progress + "/" + target, NamedTextColor.GRAY));
            }
        } catch (RuntimeException failure) {
            plugin.getLogger().warning("Wildlife Survey progress could not be saved: " + failure.getMessage());
        }
    }

    private long activityTarget() {
        return clamp(plugin.getConfig().getLong("core.adventure.activities.kills-to-complete", 10L), 1L, 100L);
    }

    private long activityIntervalMillis() {
        return clamp(plugin.getConfig().getLong("core.adventure.activities.interval-minutes", 60L), 10L, 1440L) * 60_000L;
    }

    private void broadcast(Component message) {
        for (Player player : plugin.getServer().getOnlinePlayers()) player.sendMessage(message);
    }

    public int bestiaryDiscoveries(Player player) {
        try { return (int) Math.min(Integer.MAX_VALUE, profile(player).longStatistic("adventure.bestiary.discovered")); }
        catch (RuntimeException failure) { return 0; }
    }

    public int biomeDiscoveries(Player player) {
        try { return (int) Math.min(Integer.MAX_VALUE, profile(player).longStatistic("adventure.biomes.discovered")); }
        catch (RuntimeException failure) { return 0; }
    }

    public java.util.List<String> bestiarySummary(Player player) {
        try {
            return profile(player).longStatistics().entrySet().stream()
                    .filter(entry -> entry.getKey().startsWith("adventure.bestiary.")
                            && !entry.getKey().equals("adventure.bestiary.discovered") && entry.getValue() > 0L)
                    .sorted(java.util.Map.Entry.comparingByKey())
                    .limit(36)
                    .map(entry -> entry.getKey().substring("adventure.bestiary.".length()).replace('_', ' ')
                            + " × " + entry.getValue())
                    .toList();
        } catch (RuntimeException failure) { return java.util.List.of("Bestiary data unavailable."); }
    }

    public java.util.List<String> explorationSummary(Player player) {
        try {
            return profile(player).longStatistics().entrySet().stream()
                    .filter(entry -> entry.getKey().startsWith("adventure.biomes.")
                            && !entry.getKey().equals("adventure.biomes.discovered") && entry.getValue() == 1L)
                    .sorted(java.util.Map.Entry.comparingByKey())
                    .limit(36)
                    .map(entry -> entry.getKey().substring("adventure.biomes.".length()).replace('_', ' '))
                    .toList();
        } catch (RuntimeException failure) { return java.util.List.of("Exploration data unavailable."); }
    }
    public int ownedPetCount(Player player) {
        try {
            PlayerProfile profile = profile(player);
            return (int) Math.min(Integer.MAX_VALUE,                    Math.max(profile.longStatistic("adventure.pets.active"), CompanionRoster.activeCount(profile)));
        } catch (RuntimeException failure) { return 0; }
    }

    public java.util.List<com.platinum.core.content.ContentInstance> companionRosterInstances(Player player) {        try {
            return profile(player).contentInstances().values().stream()
                    .filter(CompanionRoster::isCompanion)
                    .sorted(java.util.Comparator.comparing(instance -> instance.instanceId().toString()))
                    .toList();        } catch (RuntimeException failure) { return java.util.List.of(); }
    }

    private void renameCompanion(Player player, Tameable tameable, EquipmentSlot hand,
                                 org.bukkit.inventory.ItemStack nameTag) {
        if (!nameTag.hasItemMeta() || !nameTag.getItemMeta().hasDisplayName()) {
            player.sendMessage(Component.text("Rename a name tag in an anvil first, then sneak-interact with your companion.", NamedTextColor.YELLOW));
            return;
        }
        String name = PlainTextComponentSerializer.plainText()
                .serialize(nameTag.getItemMeta().displayName()).trim();
        if (name.isBlank() || name.length() > 32
                || name.chars().anyMatch(Character::isISOControl)) {
            player.sendMessage(Component.text("Companion names must contain 1–32 printable characters.", NamedTextColor.RED));
            return;
        }
        String rawInstance = tameable.getPersistentDataContainer().get(petInstanceKey, PersistentDataType.STRING);
        if (rawInstance == null) return;
        PlayerProfile profile = null;
        com.platinum.core.content.ContentInstance original = null;
        try {
            profile = profile(player);
            UUID instanceId = UUID.fromString(rawInstance);
            original = CompanionRoster.findByInstanceId(profile, instanceId).orElse(null);
            if (original == null) return;
            CompanionRoster.rename(profile, instanceId, name);
            try {
                save(profile);
            } catch (RuntimeException failure) {
                profile.updateContentInstance(original);
                throw failure;
            }
            tameable.customName(Component.text(name, NamedTextColor.GOLD));
            tameable.setCustomNameVisible(true);
            org.bukkit.inventory.ItemStack remaining = nameTag.clone();
            remaining.setAmount(remaining.getAmount() - 1);
            if (remaining.getAmount() <= 0) remaining = null;
            if (hand == EquipmentSlot.HAND) player.getInventory().setItemInMainHand(remaining);
            else player.getInventory().setItemInOffHand(remaining);
            player.updateInventory();
            player.sendMessage(Component.text("Companion renamed to " + name + ".", NamedTextColor.GREEN));
        } catch (RuntimeException failure) {
            if (profile != null && original != null) {
                profile.updateContentInstance(original);
                try { save(profile); }
                catch (RuntimeException rollbackFailure) { failure.addSuppressed(rollbackFailure); }
            }
            player.sendMessage(Component.text("The companion name could not be saved; the previous name was restored.", NamedTextColor.RED));
            plugin.getLogger().warning("Companion rename failed: " + failure.getMessage());
        }
    }

    private void stableCompanion(Player player, Tameable tameable) {
        String rawInstance = tameable.getPersistentDataContainer()
                .get(petInstanceKey, PersistentDataType.STRING);
        if (rawInstance == null) {
            player.sendMessage(Component.text("This older companion has no saved roster identity yet and cannot be stabled safely.", NamedTextColor.YELLOW));
            return;
        }
        PlayerProfile ownerProfile = null;
        com.platinum.core.content.ContentInstance previous = null;
        long previousActive = 0L;
        boolean profileMutated = false;
        try {
            ownerProfile = profile(player);
            previousActive = ownerProfile.longStatistic("adventure.pets.active");
            UUID instanceId = UUID.fromString(rawInstance);
            previous = CompanionRoster.findByInstanceId(ownerProfile, instanceId).orElse(null);
            if (previous == null || !player.getUniqueId().toString().equals(
                    tameable.getPersistentDataContainer().get(petOwnerKey, PersistentDataType.STRING))
                    || tameable.getOwner() == null
                    || !player.getUniqueId().equals(tameable.getOwner().getUniqueId())) {
                player.sendMessage(Component.text("This companion could not be matched to your saved roster.", NamedTextColor.RED));
                return;
            }
            var maximumHealth = tameable.getAttribute(Attribute.MAX_HEALTH);
            double maximum = maximumHealth == null ? 0.0D : maximumHealth.getValue();
            double healthFraction = Double.isFinite(maximum) && maximum > 0.0D
                    ? Math.max(0.05D, Math.min(1.0D, tameable.getHealth() / maximum)) : 0.5D;
            CompanionRecoverySnapshot snapshot = CompanionRecoverySnapshot.capture(tameable, healthFraction);
            CompanionRoster.markStabled(ownerProfile, instanceId, snapshot);
            ownerProfile.setLongStatistic("adventure.pets.active", CompanionRoster.activeCount(ownerProfile));
            profileMutated = true;
            try {
                save(ownerProfile);
            } catch (RuntimeException failure) {
                ownerProfile.updateContentInstance(previous);
                ownerProfile.setLongStatistic("adventure.pets.active", previousActive);
                profileMutated = false;
                throw failure;
            }
            tameable.remove();
            player.sendMessage(Component.text("Companion safely stabled with its equipment, inventory and health preserved. Open Adventure → Companions to retrieve it.", NamedTextColor.GREEN));
        } catch (RuntimeException failure) {
            if (profileMutated && ownerProfile != null && previous != null) {
                ownerProfile.updateContentInstance(previous);
                ownerProfile.setLongStatistic("adventure.pets.active", previousActive);
                try { save(ownerProfile); } catch (RuntimeException rollbackFailure) {
                    failure.addSuppressed(rollbackFailure);
                }
            }
            player.sendMessage(Component.text("The companion could not be stabled because its roster snapshot could not be saved.", NamedTextColor.RED));
            plugin.getLogger().warning("Companion stable operation failed: " + failure.getMessage());
        }
    }

    public java.util.List<CompanionRosterSummary> companionRoster(Player player) {
        if (player == null || !enabled("pets.enabled")) return java.util.List.of();
        try {
            return CompanionRoster.list(profile(player));
        } catch (RuntimeException failure) {
            plugin.getLogger().warning("Could not read companion roster: " + failure.getMessage());
            return java.util.List.of();
        }
    }

    public java.util.Optional<CompanionRosterSummary> inspectCompanion(Player player, UUID instanceId) {
        if (player == null || instanceId == null || !enabled("pets.enabled")) return java.util.Optional.empty();
        try {
            return CompanionRoster.summary(profile(player), instanceId);
        } catch (RuntimeException failure) {
            plugin.getLogger().warning("Could not inspect companion: " + failure.getMessage());
            return java.util.Optional.empty();
        }
    }

    public boolean summonCompanion(Player player, UUID instanceId) {
        return retrieveCompanion(player, instanceId);
    }

    public boolean stableCompanion(Player player, UUID instanceId) {
        if (player == null || instanceId == null || !enabled("pets.enabled")
                || !enabled("pets.stable.enabled")) return false;
        try {
            PlayerProfile ownerProfile = profile(player);
            com.platinum.core.content.ContentInstance instance =
                    CompanionRoster.findByInstanceId(ownerProfile, instanceId).orElse(null);
            if (instance == null || !CompanionManagementRules.mayStable(
                    CompanionRoster.State.valueOf(instance.metadata().getOrDefault(                            CompanionRoster.STATE, "active").toUpperCase(Locale.ROOT)))) return false;
            String rawEntity = instance.metadata().get(CompanionRoster.ENTITY_UUID);
            if (rawEntity == null) return false;
            Entity entity = plugin.getServer().getEntity(UUID.fromString(rawEntity));
            if (!(entity instanceof Tameable tameable) || !tameable.isValid()
                    || !restoreCompanionMarker(tameable)
                    || tameable.getOwner() == null
                    || !player.getUniqueId().equals(tameable.getOwner().getUniqueId())) return false;
            stableCompanion(player, tameable);
            return CompanionRoster.summary(profile(player), instanceId)
                    .map(summary -> summary.state() == CompanionRoster.State.STABLED)
                    .orElse(false);
        } catch (RuntimeException failure) {
            plugin.getLogger().warning("Companion stable request failed safely: " + failure.getMessage());
            return false;
        }
    }



    /**
     * Sends one active owner-bound companion after the hostile mob currently
     * targeted by its owner. The ray is line-of-sight bounded and respects
     * spawn-village safe areas and property claims.
     */
    public boolean commandCompanionAttack(Player owner, UUID instanceId) {
        if (owner == null || instanceId == null || !enabled("pets.enabled")) return false;
        try {
            PlayerProfile ownerProfile = profile(owner);
            var record = CompanionRoster.findByInstanceId(ownerProfile, instanceId).orElse(null);
            if (record == null || !CompanionRoster.State.ACTIVE.name().equalsIgnoreCase(
                    record.metadata().getOrDefault(CompanionRoster.STATE, ""))) return false;
            String rawEntity = record.metadata().get(CompanionRoster.ENTITY_UUID);
            if (rawEntity == null) return false;
            Entity companionEntity = plugin.getServer().getEntity(UUID.fromString(rawEntity));
            if (!(companionEntity instanceof Tameable tameable)
                    || !(companionEntity instanceof org.bukkit.entity.Mob companionMob)
                    || !tameable.isValid() || tameable.isDead()
                    || !restoreCompanionMarker(tameable)
                    || !owner.getUniqueId().toString().equals(
                            tameable.getPersistentDataContainer().get(petOwnerKey, PersistentDataType.STRING))
                    || !instanceId.toString().equals(
                            tameable.getPersistentDataContainer().get(petInstanceKey, PersistentDataType.STRING))
                    || !owner.getWorld().equals(tameable.getWorld())
                    || tameable.getLocation().distanceSquared(owner.getLocation()) > 24.0D * 24.0D) {
                return false;
            }

            Location eye = owner.getEyeLocation();
            var hit = owner.getWorld().rayTraceEntities(eye, eye.getDirection(), 16.0D, 0.35D,
                    candidate -> candidate instanceof Monster monster && monster.isValid()
                            && !monster.isDead() && candidate.getWorld().equals(owner.getWorld()));
            if (hit == null || !(hit.getHitEntity() instanceof Monster target)) return false;
            boolean protectedArea = !mayCompanionAttackTarget(owner, target);
            if (!CompanionAttackRules.mayCommandTarget(true, target.isValid() && !target.isDead(),
                    owner.hasLineOfSight(target), protectedArea,
                    owner.getLocation().distance(target.getLocation()))) return false;
            companionMob.setTarget(target);
            return true;
        } catch (RuntimeException failure) {
            plugin.getLogger().warning("Companion attack command was blocked safely: " + failure.getMessage());
            return false;
        }
    }

    private boolean mayCompanionAttackTarget(Player owner, Monster target) {
        if (owner == null || target == null || !target.isValid() || target.isDead()
                || !owner.getWorld().equals(target.getWorld())) return false;
        if (plugin.getConfig().getBoolean("core.modules.spawn-village.enabled", true)
                && plugin.getConfig().getBoolean("core.spawn-village.enabled", true)) {
            try {
                var bounds = plugin.getSpawnVillageModule().service().bounds();
                if (bounds != null && bounds.contains(target.getLocation())) return false;
            } catch (RuntimeException unavailable) {
                return false;
            }
        }
        if (plugin.getConfig().getBoolean("core.properties.enabled", true)) {
            try {
                if (plugin.getPropertyModule() == null
                        || !plugin.getPropertyModule().service()
                        .mayCompanionDamage(owner.getUniqueId(), target.getLocation())) return false;
            } catch (RuntimeException unavailable) {
                return false;
            }
        }
        return true;
    }

    public boolean setCompanionStance(Player player, UUID instanceId, CompanionStance stance) {
        if (player == null || instanceId == null || stance == null || !enabled("pets.enabled")) return false;
        PlayerProfile ownerProfile = null;
        com.platinum.core.content.ContentInstance previous = null;
        try {
            ownerProfile = profile(player);
            previous = CompanionRoster.findByInstanceId(ownerProfile, instanceId).orElse(null);
            if (previous == null || !CompanionRoster.State.ACTIVE.name().equalsIgnoreCase(
                    previous.metadata().getOrDefault(CompanionRoster.STATE, ""))) return false;
            String rawEntity = previous.metadata().get(CompanionRoster.ENTITY_UUID);
            if (rawEntity == null) return false;
            Entity entity = plugin.getServer().getEntity(UUID.fromString(rawEntity));
            if (!(entity instanceof Tameable tameable) || !tameable.isValid()
                    || !restoreCompanionMarker(tameable)
                    || !player.getUniqueId().toString().equals(
                            tameable.getPersistentDataContainer().get(petOwnerKey, PersistentDataType.STRING))) return false;
            CompanionRoster.setStance(ownerProfile, instanceId, stance);
            try {                save(ownerProfile);
            } catch (RuntimeException failure) {
                ownerProfile.updateContentInstance(previous);
                throw failure;
            }
            if (tameable instanceof Sittable sittable) {                sittable.setSitting(stance == CompanionStance.STAY);
            }
            if (stance != CompanionStance.DEFEND && tameable instanceof org.bukkit.entity.Mob mob) {
                mob.setTarget(null);
            }
            return true;
        } catch (RuntimeException failure) {            if (ownerProfile != null && previous != null) {
                ownerProfile.updateContentInstance(previous);
                try { save(ownerProfile); } catch (RuntimeException rollbackFailure) {
                    failure.addSuppressed(rollbackFailure);
                }
            }            plugin.getLogger().warning("Companion stance update failed safely: " + failure.getMessage());
            return false;
        }
    }

    public boolean renameCompanion(Player player, UUID instanceId, String newName) {
        if (player == null || instanceId == null || !enabled("pets.enabled")) return false;
        PlayerProfile ownerProfile = null;
        com.platinum.core.content.ContentInstance previous = null;
        try {
            ownerProfile = profile(player);
            previous = CompanionRoster.findByInstanceId(ownerProfile, instanceId).orElse(null);
            if (previous == null) return false;
            CompanionRoster.State state = CompanionRoster.State.valueOf(
                    previous.metadata().getOrDefault(CompanionRoster.STATE, "active").toUpperCase(Locale.ROOT));
            if (!CompanionManagementRules.mayRename(state)) return false;
            CompanionRoster.rename(ownerProfile, instanceId, newName);
            try {
                save(ownerProfile);
            } catch (RuntimeException failure) {
                ownerProfile.updateContentInstance(previous);
                throw failure;
            }
            String rawEntity = previous.metadata().get(CompanionRoster.ENTITY_UUID);
            if (rawEntity != null) {
                Entity entity = plugin.getServer().getEntity(UUID.fromString(rawEntity));
                if (entity instanceof Tameable tameable && tameable.isValid()
                        && restoreCompanionMarker(tameable)) {
                    applyCompanionName(tameable, CompanionRoster.findByInstanceId(
                            ownerProfile, instanceId).orElseThrow());
                }
            }
            return true;
        } catch (RuntimeException failure) {
            if (ownerProfile != null && previous != null) {
                ownerProfile.updateContentInstance(previous);
                try { save(ownerProfile); } catch (RuntimeException rollbackFailure) {
                    failure.addSuppressed(rollbackFailure);
                }
            }
            plugin.getLogger().warning("Companion rename request failed safely: " + failure.getMessage());
            return false;
        }
    }

    public boolean releaseCompanion(Player player, UUID instanceId) {
        if (player == null || instanceId == null || !enabled("pets.enabled")) return false;
        PlayerProfile ownerProfile = null;
        com.platinum.core.content.ContentInstance previous = null;
        long previousActive = 0L;
        try {
            ownerProfile = profile(player);
            previous = CompanionRoster.findByInstanceId(ownerProfile, instanceId).orElse(null);
            if (previous == null) return false;
            CompanionRoster.State state = CompanionRoster.State.valueOf(
                    previous.metadata().getOrDefault(CompanionRoster.STATE, "active").toUpperCase(Locale.ROOT));
            if (!CompanionManagementRules.mayRelease(state)) return false;
            previousActive = ownerProfile.longStatistic("adventure.pets.active");
            CompanionRoster.remove(ownerProfile, instanceId);
            ownerProfile.setLongStatistic("adventure.pets.active", CompanionRoster.activeCount(ownerProfile));
            try {
                save(ownerProfile);
            } catch (RuntimeException failure) {
                ownerProfile.addContentInstance(previous);
                ownerProfile.setLongStatistic("adventure.pets.active", previousActive);
                throw failure;
            }
            String rawEntity = previous.metadata().get(CompanionRoster.ENTITY_UUID);
            if (rawEntity != null) {
                try {
                    Entity entity = plugin.getServer().getEntity(UUID.fromString(rawEntity));
                    if (entity instanceof Tameable tameable) clearCompanionMarkers(
                            tameable.getPersistentDataContainer());
                } catch (IllegalArgumentException ignored) { }
            }
            return true;
        } catch (RuntimeException failure) {
            plugin.getLogger().warning("Companion release request failed safely: " + failure.getMessage());
            return false;
        }
    }

    public boolean retrieveCompanion(Player player, UUID instanceId) {
        if (player == null || instanceId == null || !enabled("pets.enabled")
                || !enabled("pets.stable.enabled")) return false;
        PlayerProfile profile = null;
        com.platinum.core.content.ContentInstance original = null;
        Tameable spawned = null;
        long previousActive = 0L;
        boolean profileMutated = false;
        try {
            profile = profile(player);
            previousActive = profile.longStatistic("adventure.pets.active");
            original = CompanionRoster.findByInstanceId(profile, instanceId).orElse(null);
            if (original == null || !CompanionRoster.State.STABLED.name().equalsIgnoreCase(
                    original.metadata().getOrDefault(CompanionRoster.STATE, ""))) {
                player.sendMessage(Component.text("That companion is not currently stabled.", NamedTextColor.YELLOW));
                return false;
            }
            int limit = CompanionRosterRules.clampLimit(
                    plugin.getConfig().getInt("core.adventure.pets.maximum-per-player", 3));
            int active = Math.max(CompanionRoster.activeCount(profile),
                    (int) Math.min(Integer.MAX_VALUE, profile.longStatistic("adventure.pets.active")));
            if (active >= limit) {
                player.sendMessage(Component.text("Your active companion limit is " + limit + ". Stable another companion first.", NamedTextColor.RED));
                return false;
            }
            String typeName = original.metadata().get(CompanionRoster.ENTITY_TYPE);
            EntityType type;
            try { type = EntityType.valueOf(typeName.toUpperCase(Locale.ROOT)); }
            catch (RuntimeException invalidType) {
                player.sendMessage(Component.text("This companion type cannot be retrieved safely.", NamedTextColor.RED));
                return false;
            }
            Location destination = safeCompanionSpawn(player);
            boolean destinationLoaded = destination != null && destination.getWorld().isChunkLoaded(
                    destination.getBlockX() >> 4, destination.getBlockZ() >> 4);
            boolean destinationSafe = destination != null && safeCompanionLocation(destination);
            if (!MountTraversalRules.maySummon(enabled("pets.stable.enabled"),
                    player.isInsideVehicle(), destinationLoaded, destinationSafe)) {
                player.sendMessage(Component.text("There is no safe, loaded space nearby to retrieve your companion, or you are already mounted.", NamedTextColor.RED));
                return false;
            }
            CompanionRecoverySnapshot snapshot = null;
            if (original.metadata().containsKey(CompanionRoster.RECOVERY_EQUIPMENT)
                    || original.metadata().containsKey(CompanionRoster.RECOVERY_INVENTORY)
                    || original.metadata().containsKey(CompanionRoster.RECOVERY_HEALTH)) {
                snapshot = CompanionRecoverySnapshot.fromMetadata(original.metadata());
            }
            Entity entity = destination.getWorld().spawnEntity(destination, type);
            if (!(entity instanceof Tameable tameable)) {
                entity.remove();
                player.sendMessage(Component.text("This companion type is no longer supported.", NamedTextColor.RED));
                return false;
            }
            spawned = tameable;
            tameable.setOwner(player);
            tameable.setTamed(true);
            var data = tameable.getPersistentDataContainer();
            data.set(petKey, PersistentDataType.BYTE, (byte) 1);
            data.set(petOwnerKey, PersistentDataType.STRING, player.getUniqueId().toString());
            data.set(petInstanceKey, PersistentDataType.STRING, instanceId.toString());
            if (snapshot != null) {
                snapshot.restore(tameable);
                data.set(petRecoveryHealthKey, PersistentDataType.DOUBLE, snapshot.healthFraction());
            } else {
                var maximumHealth = tameable.getAttribute(Attribute.MAX_HEALTH);
                double maximum = maximumHealth == null ? 0.0D : maximumHealth.getValue();
                double fraction = Double.isFinite(maximum) && maximum > 0.0D
                        ? Math.max(0.05D, Math.min(1.0D, tameable.getHealth() / maximum)) : 1.0D;
                data.set(petRecoveryHealthKey, PersistentDataType.DOUBLE, fraction);
            }
            applyCompanionName(tameable, original);
            CompanionRoster.reattach(profile, instanceId, tameable.getUniqueId());
            profile.setLongStatistic("adventure.pets.active", CompanionRoster.activeCount(profile));
            profileMutated = true;
            try {
                save(profile);
            } catch (RuntimeException failure) {
                profile.updateContentInstance(original);
                profile.setLongStatistic("adventure.pets.active", previousActive);
                profileMutated = false;
                tameable.remove();
                throw failure;
            }
            player.sendMessage(Component.text("Your companion has been retrieved safely with its saved equipment and health.", NamedTextColor.GREEN));
            return true;
        } catch (RuntimeException failure) {
            if (spawned != null && spawned.isValid()) spawned.remove();
            if (profileMutated && profile != null && original != null) {
                profile.updateContentInstance(original);
                profile.setLongStatistic("adventure.pets.active", previousActive);
                try { save(profile); } catch (RuntimeException rollbackFailure) {
                    failure.addSuppressed(rollbackFailure);
                }
            }
            player.sendMessage(Component.text("Your companion could not be retrieved. Its stable record and stored items have been kept.", NamedTextColor.RED));
            plugin.getLogger().warning("Companion retrieval failed safely: " + failure.getMessage());
            return false;
        }
    }

    public boolean mountCompanion(Player player, UUID instanceId) {
        if (!enabled("pets.enabled") || player == null || player.isInsideVehicle()) return false;
        try {
            PlayerProfile profile = profile(player);
            com.platinum.core.content.ContentInstance instance =
                    CompanionRoster.findByInstanceId(profile, instanceId).orElse(null);
            if (instance == null || !CompanionRoster.State.ACTIVE.name().equalsIgnoreCase(
                    instance.metadata().getOrDefault(CompanionRoster.STATE, "active"))) return false;
            String rawEntity = instance.metadata().get(CompanionRoster.ENTITY_UUID);
            if (rawEntity == null) return false;
            Entity entity = plugin.getServer().getEntity(UUID.fromString(rawEntity));
            if (!(entity instanceof AbstractHorse horse) || !horse.isValid()
                    || !horse.isTamed() || !restoreCompanionMarker(horse)) return false;
            String rawOwner = horse.getPersistentDataContainer().get(petOwnerKey, PersistentDataType.STRING);
            UUID owner = rawOwner == null ? null : UUID.fromString(rawOwner);
            if (!MountTraversalRules.mayRide(owner, player.getUniqueId(), enabled("pets.enabled"))) {
                player.sendMessage(Component.text("Only the registered owner can ride this companion.", NamedTextColor.RED));
                return false;
            }
            if (!horse.addPassenger(player)) {
                player.sendMessage(Component.text("Your companion could not be mounted safely.", NamedTextColor.RED));
                return false;
            }
            return true;
        } catch (RuntimeException failure) {
            plugin.getLogger().warning("Companion mount request failed safely: " + failure.getMessage());
            return false;
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onCompanionMount(EntityMountEvent event) {
        if (!(event.getEntity() instanceof Player rider)
                || !(event.getMount() instanceof Tameable tameable)
                || !restoreCompanionMarker(tameable)) return;
        String rawOwner = tameable.getPersistentDataContainer().get(petOwnerKey, PersistentDataType.STRING);
        UUID owner;
        try { owner = rawOwner == null ? null : UUID.fromString(rawOwner); }
        catch (IllegalArgumentException invalidOwner) { owner = null; }
        if (!MountTraversalRules.mayRide(owner, rider.getUniqueId(), enabled("pets.enabled"))) {
            event.setCancelled(true);
            rider.sendMessage(Component.text("This registered mount belongs to another player.", NamedTextColor.RED));
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onCompanionDismount(EntityDismountEvent event) {
        if (!(event.getEntity() instanceof Player rider)
                || !(event.getDismounted() instanceof Tameable tameable)
                || !isRegisteredCompanion(tameable)) return;
        Location current = rider.getLocation();        boolean currentLoaded = current.getWorld() != null && current.getWorld().isChunkLoaded(
                current.getBlockX() >> 4, current.getBlockZ() >> 4);
        if (MountTraversalRules.mayDismount(currentLoaded, safeCompanionLocation(current))) return;
        // Do not teleport a rider to force a dismount: nearby protected-region
        // boundaries and other plugins' teleport policies are authoritative.
        // The rider can move the mount onto safe ground and dismount normally.
        event.setCancelled(true);        rider.sendMessage(Component.text("Move your mount onto safe, loaded ground before dismounting.", NamedTextColor.YELLOW));
    }

    private boolean restoreCompanionMarker(Tameable tameable) {
        if (tameable == null || !tameable.isTamed() || tameable.getOwner() == null) return false;
        var data = tameable.getPersistentDataContainer();
        UUID ownerId = tameable.getOwner().getUniqueId();
        boolean marked = data.getOrDefault(petKey, PersistentDataType.BYTE, (byte) 0) == 1;
        try {
            String storedOwner = data.get(petOwnerKey, PersistentDataType.STRING);
            if (marked && storedOwner != null && !ownerId.toString().equals(storedOwner)) {
                clearCompanionMarkers(data);
                return false;
            }
            PlayerProfile ownerProfile = profile(ownerId);
            String rawInstance = data.get(petInstanceKey, PersistentDataType.STRING);
            com.platinum.core.content.ContentInstance record = null;
            if (rawInstance != null) {
                try {
                    record = CompanionRoster.findByInstanceId(ownerProfile, UUID.fromString(rawInstance)).orElse(null);
                } catch (IllegalArgumentException invalidId) {
                    clearCompanionMarkers(data);
                    return false;
                }
            }
            if (record == null) {
                record = CompanionRoster.findByEntityId(ownerProfile, tameable.getUniqueId()).orElse(null);
            }
            if (record == null && marked && (rawInstance == null || rawInstance.isBlank())) {
                // Migrate old Platinum-marked pets that predate durable instance IDs.
                int limit = CompanionRosterRules.clampLimit(
                        plugin.getConfig().getInt("core.adventure.pets.maximum-per-player", 3));                long previousActive = ownerProfile.longStatistic("adventure.pets.active");
                record = CompanionRoster.register(ownerProfile, tameable.getUniqueId(),
                        tameable.getType().name(), limit);
                ownerProfile.setLongStatistic("adventure.pets.active",
                        Math.max(previousActive, CompanionRoster.activeCount(ownerProfile)));
                try {
                    save(ownerProfile);                } catch (RuntimeException saveFailure) {
                    CompanionRoster.remove(ownerProfile, record.instanceId());
                    ownerProfile.setLongStatistic("adventure.pets.active", previousActive);
                    throw saveFailure;
                }
            }
            if (record == null || !CompanionRoster.State.ACTIVE.name().equalsIgnoreCase(
                    record.metadata().getOrDefault(CompanionRoster.STATE, "active"))
                    || !tameable.getUniqueId().toString().equals(
                    record.metadata().get(CompanionRoster.ENTITY_UUID))) {
                if (marked) clearCompanionMarkers(data);
                return false;
            }
            data.set(petKey, PersistentDataType.BYTE, (byte) 1);
            data.set(petOwnerKey, PersistentDataType.STRING, ownerId.toString());
            data.set(petInstanceKey, PersistentDataType.STRING, record.instanceId().toString());
            if (!data.has(petRecoveryHealthKey, PersistentDataType.DOUBLE)) {
                var maxHealth = tameable.getAttribute(Attribute.MAX_HEALTH);
                double maximum = maxHealth == null ? 0.0D : maxHealth.getValue();
                double fraction = maximum > 0.0D ? tameable.getHealth() / maximum : 1.0D;
                data.set(petRecoveryHealthKey, PersistentDataType.DOUBLE,
                        Math.max(0.05D, Math.min(1.0D, fraction)));
            }
            applyCompanionName(tameable, record);
            return true;
        } catch (RuntimeException failure) {
            plugin.getLogger().warning("Could not restore or migrate companion entity markers from its saved roster: " + failure.getMessage());
            return false;
        }
    }

    private void applyCompanionName(Tameable tameable,
                                    com.platinum.core.content.ContentInstance record) {
        if (record.customName().isBlank()) return;
        tameable.customName(Component.text(record.customName(), NamedTextColor.GOLD));
        tameable.setCustomNameVisible(true);
    }

    private void clearCompanionMarkers(org.bukkit.persistence.PersistentDataContainer data) {
        data.remove(petKey);
        data.remove(petOwnerKey);
        data.remove(petInstanceKey);
        data.remove(petRecoveryHealthKey);
    }

    private boolean isRegisteredCompanion(Tameable tameable) {
        return tameable.getPersistentDataContainer().getOrDefault(
                petKey, PersistentDataType.BYTE, (byte) 0) == 1;
    }

    private Location safeCompanionSpawn(Player player) {
        Location origin = player.getLocation();
        var world = origin.getWorld();
        if (world == null) return null;
        for (int radius = 1; radius <= 3; radius++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) continue;
                    int x = origin.getBlockX() + dx;
                    int y = origin.getBlockY();
                    int z = origin.getBlockZ() + dz;
                    Location candidate = new Location(world, x + 0.5D, y, z + 0.5D,
                            origin.getYaw(), origin.getPitch());
                    if (safeCompanionLocation(candidate) && maySpawnOwnedEntity(player, candidate)) return candidate;
                }
            }
        }
        return null;
    }

    private boolean maySpawnOwnedEntity(Player actor, Location location) {
        if (!plugin.getConfig().getBoolean("core.properties.enabled", true)) return true;
        try {
            return plugin.getPropertyModule().service()
                    .maySpawnOwnedEntity(actor.getUniqueId(), location);
        } catch (RuntimeException unavailable) {
            plugin.getLogger().warning("Companion retrieval blocked because property protection is unavailable: "
                    + unavailable.getMessage());
            return false;
        }
    }

    private boolean safeCompanionLocation(Location location) {
        if (location == null || location.getWorld() == null) return false;
        var world = location.getWorld();
        int x = location.getBlockX(), y = location.getBlockY(), z = location.getBlockZ();
        if (!world.isChunkLoaded(x >> 4, z >> 4) || !world.getWorldBorder().isInside(location)) return false;
        Block feet = world.getBlockAt(x, y, z);
        Block head = world.getBlockAt(x, y + 1, z);
        Block floor = world.getBlockAt(x, y - 1, z);
        return feet.isPassable() && head.isPassable() && !feet.isLiquid() && !head.isLiquid()
                && !floor.isPassable() && !floor.isLiquid()
                && !SpawnVillageSafetyRules.isHazardous(feet.getType())
                && !SpawnVillageSafetyRules.isHazardous(head.getType())
                && !SpawnVillageSafetyRules.isHazardous(floor.getType());
    }

    public String activeActivity() {
        return activeActivityTarget == null || System.currentTimeMillis() >= activeActivityEndsAt
                ? "No active activity"
                : "Wildlife Survey: " + activeActivityTarget.toLowerCase(Locale.ROOT);
    }

    /** Player-facing status for the current rotating wildlife survey. */
    public List<String> activitySummary(Player player) {
        if (!enabled("activities.enabled")) return List.of("Wildlife activities are disabled.");
        long now = System.currentTimeMillis();
        if (activeActivityTarget == null || now >= activeActivityEndsAt) {
            long waitSeconds = Math.max(0L, (nextActivityAt - now) / 1_000L);
            return List.of("No wildlife survey is active right now.",
                    "Next survey in approximately " + (waitSeconds / 60L) + " minutes.");
        }
        long progress = 0L;
        boolean completed = false;
        if (player != null) {
            try {
                String prefix = "adventure.activity." + activeActivityToken + ".";
                PlayerProfile profile = profile(player);
                progress = Math.max(0L, profile.longStatistic(prefix + "progress"));
                completed = profile.longStatistic(prefix + "completed") == 1L;
            } catch (RuntimeException unavailable) {
                return List.of("Wildlife Survey: " + activeActivityTarget.toLowerCase(Locale.ROOT),                        "Your saved progress is temporarily unavailable.",
                        "Please try again shortly.");
            }
        }
        long target = activityTarget();
        long remainingSeconds = Math.max(0L, (activeActivityEndsAt - now) / 1_000L);
        return List.of("Wildlife Survey: " + activeActivityTarget.toLowerCase(Locale.ROOT),
                "Your progress: " + Math.min(progress, target) + "/" + target,
                completed ? "Status: completed" : "Status: in progress",
                "Time remaining: " + (remainingSeconds / 60L) + "m " + (remainingSeconds % 60L) + "s",
                "Defeat the target creature to advance your survey.");
    }

    private boolean enabled(String feature) {
        if (moduleContext == null) return false;
        return switch (feature) {
            case "bestiary.enabled" -> moduleContext.isFeatureEnabled("adventure.bestiary");
            case "pets.enabled" -> moduleContext.isFeatureEnabled("adventure.pets");
            case "pets.marketplace.enabled" -> moduleContext.isFeatureEnabled("adventure.pets.marketplace");
            case "pets.progression.enabled" -> moduleContext.isFeatureEnabled("adventure.pets.progression");
            case "pets.stable.enabled" -> moduleContext.isFeatureEnabled("adventure.pets.stable");
            case "exploration.enabled" -> moduleContext.isFeatureEnabled("adventure.exploration");
            case "activities.enabled" -> moduleContext.isFeatureEnabled("adventure.activities");
            default -> false;
        };
    }

    private PlayerProfile profile(Player player) { return profile(player.getUniqueId()); }

    private PlayerProfile profile(UUID playerId) {
        try { return plugin.getPlayerProfileModule().profiles().getOrLoad(playerId); }
        catch (IOException failure) {
            throw new PlayerProfileService.ProfileStorageException("Could not load adventure profile.", failure);
        }
    }

    private void save(Player player, PlayerProfile profile) { save(profile); }

    private void save(PlayerProfile profile) {
        try { plugin.getPlayerProfileModule().profiles().save(profile.playerId()); }
        catch (IOException failure) { throw new PlayerProfileService.ProfileStorageException("Could not save adventure profile.", failure); }
    }

    private static int clamp(int value, int min, int max) { return Math.max(min, Math.min(max, value)); }
    private static long clamp(long value, long min, long max) { return Math.max(min, Math.min(max, value)); }
}