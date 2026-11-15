package com.platinum.core.adventure;

import com.platinum.core.content.ContentId;
import com.platinum.core.content.ContentInstance;
import com.platinum.core.profile.PlayerProfile;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Durable companion identity stored in the player's existing content-instance
 * collection. Entity UUIDs are references, not a promise that an entity is
 * currently loaded; callers must resolve them without forcing chunk loads.
 */
public final class CompanionRoster {
    public static final String CONTENT_PREFIX = "companion/";
    public static final String ENTITY_UUID = "entity-uuid";
    public static final String ENTITY_TYPE = "entity-type";
    public static final String CATALOGUE_ID = "catalogue-id";
    public static final String ACQUISITION_SOURCE = "acquisition-source";
    public static final String STATE = "state";
    public static final String STANCE = "stance";
    public static final String RECOVERY_AT = "recovery-at";
    public static final String HOME_WORLD = "home-world";
    public static final String HOME_X = "home-x";
    public static final String HOME_Y = "home-y";
    public static final String HOME_Z = "home-z";
    public static final String RECOVERY_EQUIPMENT = CompanionRecoverySnapshot.EQUIPMENT_KEY;
    public static final String RECOVERY_INVENTORY = CompanionRecoverySnapshot.INVENTORY_KEY;
    public static final String RECOVERY_HEALTH = CompanionRecoverySnapshot.HEALTH_KEY;

    public enum State { ACTIVE, STABLED, RECOVERING, DECEASED }

    private CompanionRoster() { }

    /**
     * Registers a vanilla-tamed companion after the owner has been verified by
     * the AdventureModule. Recruitment is a distinct, server-side source and
     * preserves the existing entity rather than replacing it with a new spawn.
     */
    public static ContentInstance registerRecruitment(PlayerProfile profile, UUID entityId,
                                                       CompanionCatalogueEntry entry,
                                                       int configuredLimit) {
        Objects.requireNonNull(entry, "entry");
        if (!entry.acquisitionSources().contains(CompanionAcquisitionSource.RECRUITMENT)) {
            throw new IllegalStateException("This companion family cannot be recruited.");
        }
        if (findByCatalogueId(profile, entry.catalogueId()).isPresent()) {
            throw new IllegalStateException("This companion family is already registered.");
        }
        ContentInstance registered = register(profile, entityId, entry.entityType(), configuredLimit);
        Map<String, String> metadata = new LinkedHashMap<>(registered.metadata());
        metadata.put(CATALOGUE_ID, entry.catalogueId());
        metadata.put(ACQUISITION_SOURCE, CompanionAcquisitionSource.RECRUITMENT.name()
                .toLowerCase(java.util.Locale.ROOT));
        ContentInstance recruited = new ContentInstance(registered.instanceId(), registered.contentId(),
                registered.level(), registered.experience(), registered.customName(),
                registered.attributes(), metadata);
        profile.updateContentInstance(recruited);
        return recruited;
    }

    public static ContentInstance register(PlayerProfile profile, UUID entityId,
                                           String entityType, int configuredLimit) {
        Objects.requireNonNull(profile, "profile");
        Objects.requireNonNull(entityId, "entityId");
        Objects.requireNonNull(entityType, "entityType");
        if (!entityType.matches("[A-Z0-9_]+")) {
            throw new IllegalArgumentException("Invalid companion entity type.");
        }
        if (findByEntityId(profile, entityId).isPresent()) {
            throw new IllegalStateException("This entity is already registered to the profile.");
        }
        int active = activeCount(profile);
        int limit = CompanionRosterRules.clampLimit(configuredLimit);
        if (!CompanionRosterRules.mayRegister(profile.playerId(), entityId, null, active, limit)) {
            throw new IllegalStateException("The companion roster is full or the entity identity is invalid.");
        }

        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put(ENTITY_UUID, entityId.toString());
        metadata.put(ENTITY_TYPE, entityType.toLowerCase(java.util.Locale.ROOT));
        metadata.put(STATE, State.ACTIVE.name().toLowerCase(java.util.Locale.ROOT));
        ContentInstance instance = new ContentInstance(UUID.randomUUID(),
                ContentId.parse("platinum:" + CONTENT_PREFIX + entityType.toLowerCase(java.util.Locale.ROOT)),
                1, 0L, "", Map.of(), metadata);
        profile.addContentInstance(instance);
        return instance;
    }


    /**
     * Creates a durable owned/stabled companion from an approved non-capture
     * acquisition route. Marketplace purchases must use a future transactional
     * purchase coordinator and are intentionally rejected here.
     */
    static ContentInstance registerOwned(PlayerProfile profile,
                                                CompanionCatalogueEntry entry,
                                                CompanionAcquisitionSource source) {
        Objects.requireNonNull(profile, "profile");
        Objects.requireNonNull(entry, "entry");
        Objects.requireNonNull(source, "source");
        if (source == CompanionAcquisitionSource.MARKETPLACE) {
            throw new IllegalStateException("Marketplace acquisition requires the transactional purchase coordinator.");
        }
        int owned = (int) profile.contentInstances().values().stream()
                .filter(CompanionRoster::isCompanion).count();
        boolean alreadyOwned = findByCatalogueId(profile, entry.catalogueId()).isPresent();
        CompanionAcquisitionRules.Decision decision = CompanionAcquisitionRules.evaluate(
                entry, source, owned, alreadyOwned, CompanionRosterRules.MAX_OWNED, 0L, false);
        if (decision != CompanionAcquisitionRules.Decision.ALLOW) {
            throw new IllegalStateException("Companion acquisition rejected: " + decision.name());
        }

        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put(ENTITY_TYPE, entry.entityType().toLowerCase(java.util.Locale.ROOT));
        metadata.put(STATE, State.STABLED.name().toLowerCase(java.util.Locale.ROOT));
        metadata.put(CATALOGUE_ID, entry.catalogueId());
        metadata.put(ACQUISITION_SOURCE, source.name().toLowerCase(java.util.Locale.ROOT));
        ContentInstance instance = new ContentInstance(UUID.randomUUID(),
                ContentId.parse("platinum:" + CONTENT_PREFIX + entry.entityType().toLowerCase(java.util.Locale.ROOT)),
                1, 0L, "", Map.of(), metadata);
        profile.addContentInstance(instance);
        return instance;
    }

    /** Creates an owned/stabled companion from a journalled in-game purchase. */
    static ContentInstance registerMarketplaceOwned(PlayerProfile profile,
                                                     CompanionCatalogueEntry entry,
                                                     UUID purchaseId) {
        Objects.requireNonNull(profile, "profile");
        Objects.requireNonNull(entry, "entry");
        Objects.requireNonNull(purchaseId, "purchaseId");
        if (!entry.marketplaceEnabled()
                || !entry.acquisitionSources().contains(CompanionAcquisitionSource.MARKETPLACE)) {
            throw new IllegalStateException("This companion is not available through the marketplace.");
        }
        int owned = (int) profile.contentInstances().values().stream()
                .filter(CompanionRoster::isCompanion).count();
        boolean alreadyOwned = findByCatalogueId(profile, entry.catalogueId()).isPresent();
        CompanionAcquisitionRules.Decision decision = CompanionAcquisitionRules.evaluate(
                entry, CompanionAcquisitionSource.MARKETPLACE, owned, alreadyOwned,
                CompanionRosterRules.MAX_OWNED, entry.marketplacePrice(), true);
        if (decision != CompanionAcquisitionRules.Decision.ALLOW) {
            throw new IllegalStateException("Companion marketplace purchase rejected: " + decision.name());
        }
        if (profile.contentInstances().values().stream()
                .filter(CompanionRoster::isCompanion)
                .anyMatch(instance -> purchaseId.toString().equals(instance.metadata().get("purchase-id")))) {
            throw new IllegalStateException("This purchase has already granted a companion.");
        }
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put(ENTITY_TYPE, entry.entityType().toLowerCase(java.util.Locale.ROOT));
        metadata.put(STATE, State.STABLED.name().toLowerCase(java.util.Locale.ROOT));
        metadata.put(CATALOGUE_ID, entry.catalogueId());
        metadata.put(ACQUISITION_SOURCE, CompanionAcquisitionSource.MARKETPLACE.name().toLowerCase(java.util.Locale.ROOT));
        metadata.put("purchase-id", purchaseId.toString());
        metadata.put("purchase-price", Long.toString(entry.marketplacePrice()));
        ContentInstance instance = new ContentInstance(UUID.randomUUID(),
                ContentId.parse("platinum:" + CONTENT_PREFIX + entry.entityType().toLowerCase(java.util.Locale.ROOT)),
                1, 0L, "", Map.of(), metadata);
        profile.addContentInstance(instance);
        return instance;
    }

    public static Optional<ContentInstance> findByCatalogueId(PlayerProfile profile, String catalogueId) {
        Objects.requireNonNull(profile, "profile");
        Objects.requireNonNull(catalogueId, "catalogueId");
        return profile.contentInstances().values().stream()
                .filter(CompanionRoster::isCompanion)
                .filter(instance -> catalogueId.equals(instance.metadata().get(CATALOGUE_ID)))
                .findFirst();
    }

    public static Optional<ContentInstance> findByEntityId(PlayerProfile profile, UUID entityId) {
        Objects.requireNonNull(profile, "profile");
        Objects.requireNonNull(entityId, "entityId");
        return profile.contentInstances().values().stream()
                .filter(CompanionRoster::isCompanion)
                .filter(instance -> entityId.toString().equals(instance.metadata().get(ENTITY_UUID)))
                .findFirst();
    }

    public static Optional<ContentInstance> findByInstanceId(PlayerProfile profile, UUID instanceId) {
        Objects.requireNonNull(profile, "profile");
        return profile.contentInstance(instanceId).filter(CompanionRoster::isCompanion);
    }

    public static ContentInstance markStabled(PlayerProfile profile, UUID instanceId,
                                                CompanionRecoverySnapshot snapshot) {
        Objects.requireNonNull(profile, "profile");
        Objects.requireNonNull(instanceId, "instanceId");
        Objects.requireNonNull(snapshot, "snapshot");
        ContentInstance existing = findByInstanceId(profile, instanceId)
                .orElseThrow(() -> new IllegalArgumentException("Unknown companion instance."));
        if (!State.ACTIVE.name().equalsIgnoreCase(
                existing.metadata().getOrDefault(STATE, State.ACTIVE.name()))) {
            throw new IllegalStateException("Only active companions can be stabled.");
        }
        Map<String, String> metadata = new LinkedHashMap<>(existing.metadata());
        metadata.put(STATE, State.STABLED.name().toLowerCase(java.util.Locale.ROOT));
        metadata.remove(RECOVERY_AT);
        metadata.remove(HOME_WORLD);
        metadata.remove(HOME_X);
        metadata.remove(HOME_Y);
        metadata.remove(HOME_Z);
        metadata.putAll(snapshot.toMetadata());
        ContentInstance updated = new ContentInstance(existing.instanceId(), existing.contentId(),
                existing.level(), existing.experience(), existing.customName(),
                existing.attributes(), metadata);
        profile.updateContentInstance(updated);
        return updated;
    }

    public static ContentInstance setState(PlayerProfile profile, UUID instanceId, State state) {
        Objects.requireNonNull(profile, "profile");
        Objects.requireNonNull(state, "state");
        ContentInstance existing = findByInstanceId(profile, instanceId)
                .orElseThrow(() -> new IllegalArgumentException("Unknown companion instance."));
        Map<String, String> metadata = new LinkedHashMap<>(existing.metadata());
        metadata.put(STATE, state.name().toLowerCase(java.util.Locale.ROOT));
        ContentInstance updated = new ContentInstance(existing.instanceId(), existing.contentId(),
                existing.level(), existing.experience(), existing.customName(),
                existing.attributes(), metadata);
        profile.updateContentInstance(updated);
        return updated;
    }


    public static CompanionStance stance(ContentInstance instance) {
        Objects.requireNonNull(instance, "instance");
        try {
            return CompanionStance.valueOf(instance.metadata()
                    .getOrDefault(STANCE, CompanionStance.FOLLOW.name()).toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException invalid) {
            return CompanionStance.STAY; // Unknown persisted values fail closed.
        }
    }

    public static ContentInstance setStance(PlayerProfile profile, UUID instanceId, CompanionStance stance) {
        Objects.requireNonNull(profile, "profile");
        Objects.requireNonNull(stance, "stance");
        ContentInstance existing = findByInstanceId(profile, instanceId)
                .orElseThrow(() -> new IllegalArgumentException("Unknown companion instance."));
        if (!State.ACTIVE.name().equalsIgnoreCase(existing.metadata().getOrDefault(STATE, ""))) {
            throw new IllegalStateException("Only active companions can change stance.");
        }
        Map<String, String> metadata = new LinkedHashMap<>(existing.metadata());
        metadata.put(STANCE, stance.name().toLowerCase(java.util.Locale.ROOT));
        ContentInstance updated = new ContentInstance(existing.instanceId(), existing.contentId(),
                existing.level(), existing.experience(), existing.customName(), existing.attributes(), metadata);
        profile.updateContentInstance(updated);
        return updated;
    }

    public static ContentInstance rename(PlayerProfile profile, UUID instanceId, String customName) {
        Objects.requireNonNull(profile, "profile");
        Objects.requireNonNull(customName, "customName");
        String cleanName = customName.trim();
        if (cleanName.isBlank() || cleanName.length() > 32
                || cleanName.chars().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException("Companion names must contain 1–32 printable characters.");
        }
        ContentInstance existing = findByInstanceId(profile, instanceId)
                .orElseThrow(() -> new IllegalArgumentException("Unknown companion instance."));
        ContentInstance updated = new ContentInstance(existing.instanceId(), existing.contentId(),
                existing.level(), existing.experience(), cleanName, existing.attributes(), existing.metadata());
        profile.updateContentInstance(updated);
        return updated;
    }

    public record ProgressionResult(ContentInstance instance, boolean levelledUp) { }

    public static ProgressionResult awardExperience(PlayerProfile profile, UUID instanceId,
                                                      long amount, int maximumLevel,
                                                      long experiencePerLevel) {
        Objects.requireNonNull(profile, "profile");
        if (amount < 1L || maximumLevel < 1 || maximumLevel > 100
                || experiencePerLevel < 1L || experiencePerLevel > 100_000L) {
            throw new IllegalArgumentException("Invalid companion progression settings or award.");
        }
        ContentInstance existing = findByInstanceId(profile, instanceId)
                .orElseThrow(() -> new IllegalArgumentException("Unknown companion instance."));
        if (!State.ACTIVE.name().equalsIgnoreCase(
                existing.metadata().getOrDefault(STATE, State.ACTIVE.name()))) {
            throw new IllegalStateException("Only active companions can gain experience.");
        }
        long experienceCap = (long) (maximumLevel - 1) * experiencePerLevel;
        long remainingExperience = Math.max(0L, experienceCap - existing.experience());
        long nextExperience = existing.experience() + Math.min(amount, remainingExperience);
        int nextLevel = (int) Math.min(maximumLevel, 1L + nextExperience / experiencePerLevel);
        ContentInstance updated = new ContentInstance(existing.instanceId(), existing.contentId(),
                nextLevel, nextExperience, existing.customName(), existing.attributes(), existing.metadata());
        profile.updateContentInstance(updated);
        return new ProgressionResult(updated, nextLevel > existing.level());
    }

    /**
     * Marks a defeated companion for delayed recovery at its last known
     * world location. The stable instance UUID and all progression remain.
     */
    public static ContentInstance markRecoverable(PlayerProfile profile, UUID instanceId,
                                                   long recoveryAtMillis, String worldKey,
                                                   int x, int y, int z) {
        return markRecoverable(profile, instanceId, recoveryAtMillis, worldKey, x, y, z, null);
    }

    public static ContentInstance markRecoverable(PlayerProfile profile, UUID instanceId,
                                                   long recoveryAtMillis, String worldKey,
                                                   int x, int y, int z,
                                                   CompanionRecoverySnapshot snapshot) {
        Objects.requireNonNull(profile, "profile");
        Objects.requireNonNull(instanceId, "instanceId");
        if (recoveryAtMillis < 1L) throw new IllegalArgumentException("Recovery timestamp must be positive.");
        Objects.requireNonNull(worldKey, "worldKey");
        if (!worldKey.matches("[a-z0-9._-]+:[a-z0-9/._-]+")) {
            throw new IllegalArgumentException("Recovery world key is invalid.");
        }
        ContentInstance existing = findByInstanceId(profile, instanceId)
                .orElseThrow(() -> new IllegalArgumentException("Unknown companion instance."));
        Map<String, String> metadata = new LinkedHashMap<>(existing.metadata());
        metadata.put(STATE, State.RECOVERING.name().toLowerCase(java.util.Locale.ROOT));
        metadata.put(RECOVERY_AT, Long.toString(recoveryAtMillis));
        metadata.put(HOME_WORLD, worldKey);
        metadata.put(HOME_X, Integer.toString(x));
        metadata.put(HOME_Y, Integer.toString(y));
        metadata.put(HOME_Z, Integer.toString(z));
        if (snapshot != null) metadata.putAll(snapshot.toMetadata());
        ContentInstance updated = new ContentInstance(existing.instanceId(), existing.contentId(),
                existing.level(), existing.experience(), existing.customName(),
                existing.attributes(), metadata);
        profile.updateContentInstance(updated);
        return updated;
    }

    public static long recoveryAt(ContentInstance instance) {
        Objects.requireNonNull(instance, "instance");
        try {
            long value = Long.parseLong(instance.metadata().getOrDefault(RECOVERY_AT, ""));
            return Math.max(0L, value);
        } catch (NumberFormatException invalid) {
            return 0L;
        }
    }

    public static ContentInstance reattach(PlayerProfile profile, UUID instanceId, UUID newEntityId) {
        Objects.requireNonNull(profile, "profile");
        Objects.requireNonNull(newEntityId, "newEntityId");
        ContentInstance existing = findByInstanceId(profile, instanceId)
                .orElseThrow(() -> new IllegalArgumentException("Unknown companion instance."));
        Map<String, String> metadata = new LinkedHashMap<>(existing.metadata());
        metadata.put(ENTITY_UUID, newEntityId.toString());
        metadata.put(STATE, State.ACTIVE.name().toLowerCase(java.util.Locale.ROOT));
        metadata.remove(RECOVERY_AT);
        metadata.remove(RECOVERY_EQUIPMENT);
        metadata.remove(RECOVERY_INVENTORY);
        metadata.remove(RECOVERY_HEALTH);
        metadata.remove(HOME_WORLD);
        metadata.remove(HOME_X);
        metadata.remove(HOME_Y);
        metadata.remove(HOME_Z);
        ContentInstance updated = new ContentInstance(existing.instanceId(), existing.contentId(),
                existing.level(), existing.experience(), existing.customName(),
                existing.attributes(), metadata);
        profile.updateContentInstance(updated);
        return updated;
    }

    public static Optional<ContentInstance> remove(PlayerProfile profile, UUID instanceId) {
        Objects.requireNonNull(profile, "profile");
        if (findByInstanceId(profile, instanceId).isEmpty()) return Optional.empty();
        return profile.removeContentInstance(instanceId);
    }


    public static java.util.List<CompanionRosterSummary> list(PlayerProfile profile) {
        Objects.requireNonNull(profile, "profile");
        return profile.contentInstances().values().stream()
                .filter(CompanionRoster::isCompanion)
                .map(CompanionRoster::toSummary)
                .sorted(java.util.Comparator.comparing(CompanionRosterSummary::catalogueId)
                        .thenComparing(summary -> summary.instanceId().toString()))
                .toList();
    }

    public static Optional<CompanionRosterSummary> summary(PlayerProfile profile, UUID instanceId) {
        return findByInstanceId(profile, instanceId).map(CompanionRoster::toSummary);
    }

    private static CompanionRosterSummary toSummary(ContentInstance instance) {
        String rawState = instance.metadata().getOrDefault(STATE, State.ACTIVE.name());
        State state;
        try {
            state = State.valueOf(rawState.toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException invalid) {
            state = State.DECEASED; // Unknown persisted states are never presented as active.
        }
        return new CompanionRosterSummary(instance.instanceId(),
                instance.metadata().getOrDefault(CATALOGUE_ID, "legacy"),
                instance.metadata().getOrDefault(ENTITY_TYPE, "unknown"),
                state, stance(instance), instance.level(), instance.experience(), instance.customName(),
                instance.metadata().getOrDefault(ACQUISITION_SOURCE, "legacy"));
    }

    public static int activeCount(PlayerProfile profile) {
        Objects.requireNonNull(profile, "profile");
        return (int) profile.contentInstances().values().stream()
                .filter(CompanionRoster::isCompanion)
                .filter(instance -> State.ACTIVE.name().equalsIgnoreCase(
                        instance.metadata().getOrDefault(STATE, State.ACTIVE.name())))
                .count();
    }

    public static boolean isCompanion(ContentInstance instance) {
        return instance != null && instance.contentId().namespace().equals("platinum")
                && instance.contentId().value().startsWith(CONTENT_PREFIX);
    }
}
