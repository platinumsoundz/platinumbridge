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
    public static final String STATE = "state";

    public enum State { ACTIVE, STABLED, DECEASED }

    private CompanionRoster() { }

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
        long nextExperience = Math.min(experienceCap,
                existing.experience() > experienceCap - Math.min(amount, experienceCap)
                        ? experienceCap : existing.experience() + amount);
        int nextLevel = (int) Math.min(maximumLevel, 1L + nextExperience / experiencePerLevel);
        ContentInstance updated = new ContentInstance(existing.instanceId(), existing.contentId(),
                nextLevel, nextExperience, existing.customName(), existing.attributes(), existing.metadata());
        profile.updateContentInstance(updated);
        return new ProgressionResult(updated, nextLevel > existing.level());
    }

    public static ContentInstance reattach(PlayerProfile profile, UUID instanceId, UUID newEntityId) {
        Objects.requireNonNull(profile, "profile");
        Objects.requireNonNull(newEntityId, "newEntityId");
        ContentInstance existing = findByInstanceId(profile, instanceId)
                .orElseThrow(() -> new IllegalArgumentException("Unknown companion instance."));
        Map<String, String> metadata = new LinkedHashMap<>(existing.metadata());
        metadata.put(ENTITY_UUID, newEntityId.toString());
        metadata.put(STATE, State.ACTIVE.name().toLowerCase(java.util.Locale.ROOT));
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
