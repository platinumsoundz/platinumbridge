package com.platinum.core.profile;

import com.platinum.core.content.ContentId;
import com.platinum.core.identity.IdentityKey;
import com.platinum.core.content.ContentInstance;
import com.platinum.core.sleeve.SleeveIds;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.Optional;

/**
 * Platinum-owned player progression data.
 *
 * Balances, permissions and third-party skill levels deliberately do not live
 * here until their authoritative owner has been selected.
 */
public final class PlayerProfile {

    public static final int CURRENT_SCHEMA_VERSION = 10;

    private final UUID playerId;
    private long createdAtMillis;
    private long firstJoinedAtMillis;
    private long lastJoinedAtMillis;
    private long lastSeenAtMillis;
    private int onboardingVersion = 1;
    private final Map<String, Long> completedOnboardingSteps = new LinkedHashMap<>();
    private ProfileVisibility profileVisibility = ProfileVisibility.PRIVATE;
    private boolean showOnlineStatus;
    private boolean showProgression;
    private InterfaceProfile interfaceProfile = InterfaceProfile.CLASSIC;
    private long experience;
    private int level;
    private final Set<String> unlockedAbilities;
    private final Set<String> lockedAbilities;
    private final Map<String, Double> statistics;
    private final Map<String, Long> longStatistics = new LinkedHashMap<>();
    private final Set<ContentId> ownedSleeves;
    private final Set<ContentId> ownedContent;
    private final Map<UUID, ContentInstance> contentInstances = new LinkedHashMap<>();
    private ContentId equippedSleeve;

    public PlayerProfile(UUID playerId) {
        this(playerId, 0L, 1, new LinkedHashSet<>(), new LinkedHashMap<>(), new LinkedHashSet<>(), new LinkedHashSet<>(), null);
    }

    public PlayerProfile(UUID playerId, long experience, int level,
                         Set<String> unlockedAbilities, Map<String, Double> statistics) {
        this(playerId, experience, level, unlockedAbilities, statistics, new LinkedHashSet<>(), new LinkedHashSet<>(), null);
    }

    public PlayerProfile(UUID playerId, long experience, int level,
                         Set<String> unlockedAbilities, Map<String, Double> statistics,
                         Set<ContentId> ownedSleeves, ContentId equippedSleeve) {
        this(playerId, experience, level, unlockedAbilities, statistics,
                ownedSleeves, new LinkedHashSet<>(), equippedSleeve);
    }

    public PlayerProfile(UUID playerId, long experience, int level,
                         Set<String> unlockedAbilities, Map<String, Double> statistics,
                         Set<ContentId> ownedSleeves, Set<String> lockedAbilities,
                         ContentId equippedSleeve) {
        this.playerId = Objects.requireNonNull(playerId, "playerId");
        this.experience = Math.max(0L, experience);
        this.level = Math.max(1, level);
        this.unlockedAbilities = new LinkedHashSet<>(unlockedAbilities);
        this.lockedAbilities = new LinkedHashSet<>();
        Objects.requireNonNull(lockedAbilities, "lockedAbilities")
                .forEach(id -> this.lockedAbilities.add(normalizeId(id)));
        this.lockedAbilities.forEach(this.unlockedAbilities::remove);
        this.statistics = new LinkedHashMap<>(statistics);
        this.ownedSleeves = new LinkedHashSet<>();
        this.ownedContent = new LinkedHashSet<>();
        Objects.requireNonNull(ownedSleeves, "ownedSleeves").forEach(this::unlockSleeve);
        if (equippedSleeve != null) {
            equipSleeve(equippedSleeve);
        }
    }

    public UUID playerId() {
        return playerId;
    }

    /** Stable typed identity for this player's single current Platinum profile/character. */
    public IdentityKey identityKey() {
        return IdentityKey.player(playerId);
    }

    /** Millisecond timestamps are zero until a real player session establishes them. */
    public long createdAtMillis() { return createdAtMillis; }
    public long firstJoinedAtMillis() { return firstJoinedAtMillis; }
    public long lastJoinedAtMillis() { return lastJoinedAtMillis; }
    public long lastSeenAtMillis() { return lastSeenAtMillis; }

    /** Records a successful player session; profile construction never fabricates first join. */
    public void recordJoin(long timestampMillis) {
        requireTimestamp(timestampMillis);
        if (createdAtMillis == 0L) createdAtMillis = timestampMillis;
        if (firstJoinedAtMillis == 0L) firstJoinedAtMillis = timestampMillis;
        lastJoinedAtMillis = timestampMillis;
    }

    /** Records the latest confirmed session end. */
    public void recordLeave(long timestampMillis) {
        requireTimestamp(timestampMillis);
        if (lastJoinedAtMillis == 0L) recordJoin(timestampMillis);
        lastSeenAtMillis = timestampMillis;
    }

    void restoreLifecycleTimestamps(long createdAt, long firstJoinedAt, long lastJoinedAt, long lastSeenAt) {
        requireTimestamp(createdAt);
        requireTimestamp(firstJoinedAt);
        requireTimestamp(lastJoinedAt);
        requireTimestamp(lastSeenAt);
        if ((firstJoinedAt > 0L && createdAt > 0L && firstJoinedAt < createdAt)
                || (lastJoinedAt > 0L && firstJoinedAt > 0L && lastJoinedAt < firstJoinedAt)
                || (lastSeenAt > 0L && firstJoinedAt > 0L && lastSeenAt < firstJoinedAt)) {
            throw new IllegalArgumentException("Profile lifecycle timestamps are not chronological.");
        }
        createdAtMillis = createdAt;
        firstJoinedAtMillis = firstJoinedAt;
        lastJoinedAtMillis = lastJoinedAt;
        lastSeenAtMillis = lastSeenAt;
    }

    private static void requireTimestamp(long value) {
        if (value < 0L) throw new IllegalArgumentException("Profile timestamps cannot be negative.");
    }

    /** Privacy defaults are deliberately conservative for newly created profiles. */
    public ProfileVisibility profileVisibility() { return profileVisibility; }
    public void setProfileVisibility(ProfileVisibility visibility) {
        profileVisibility = Objects.requireNonNull(visibility, "visibility");
    }
    public boolean showOnlineStatus() { return showOnlineStatus; }
    public void setShowOnlineStatus(boolean visible) { showOnlineStatus = visible; }
    public boolean showProgression() { return showProgression; }
    public void setShowProgression(boolean visible) { showProgression = visible; }

    void restorePreferences(ProfileVisibility visibility, boolean onlineStatus, boolean progression) {
        profileVisibility = Objects.requireNonNull(visibility, "visibility");
        showOnlineStatus = onlineStatus;
        showProgression = progression;
    }

    /** Interface profile supplies defaults only; explicit per-channel choices remain authoritative. */
    public InterfaceProfile interfaceProfile() { return interfaceProfile; }

    public void setInterfaceProfile(InterfaceProfile profile) {
        interfaceProfile = Objects.requireNonNull(profile, "profile");
    }

    /** New profiles start on onboarding contract version 1; legacy saves load as version 0. */
    public int onboardingVersion() { return onboardingVersion; }

    public void setOnboardingVersion(int version) {
        if (version < 0) throw new IllegalArgumentException("Onboarding version cannot be negative.");
        onboardingVersion = version;
    }

    /** Returns true only on the first completion; repeated calls never rewrite its timestamp. */
    public boolean completeOnboardingStep(String stepId, long completedAtMillis) {
        requireTimestamp(completedAtMillis);
        String id = normalizeId(stepId);
        if (id.length() > 64) throw new IllegalArgumentException("Onboarding step ID exceeds 64 characters.");
        if (completedOnboardingSteps.containsKey(id)) return false;
        if (completedOnboardingSteps.size() >= 64) {
            throw new IllegalStateException("Onboarding step limit reached.");
        }
        completedOnboardingSteps.put(id, completedAtMillis);
        return true;
    }

    public boolean isOnboardingStepComplete(String stepId) {
        return completedOnboardingSteps.containsKey(normalizeId(stepId));
    }

    public Map<String, Long> completedOnboardingSteps() {
        return Collections.unmodifiableMap(completedOnboardingSteps);
    }

    void restoreOnboardingState(int version, Map<String, Long> completedSteps) {
        if (version < 0) throw new IllegalArgumentException("Onboarding version cannot be negative.");
        if (completedSteps.size() > 64) throw new IllegalArgumentException("Too many onboarding steps.");
        Map<String, Long> restored = new LinkedHashMap<>();
        completedSteps.forEach((rawId, timestamp) -> {
            String id = normalizeId(rawId);
            if (id.length() > 64 || timestamp == null || timestamp < 0L) {
                throw new IllegalArgumentException("Invalid persisted onboarding step.");
            }
            restored.put(id, timestamp);
        });
        onboardingVersion = version;
        completedOnboardingSteps.clear();
        completedOnboardingSteps.putAll(restored);
    }

    public long experience() {
        return experience;
    }

    public void setExperience(long experience) {
        this.experience = Math.max(0L, experience);
    }

    public int level() {
        return level;
    }

    public void setLevel(int level) {
        this.level = Math.max(1, level);
    }

    public boolean hasAbility(String abilityId) {
        return unlockedAbilities.contains(normalizeId(abilityId));
    }

    public void unlockAbility(String abilityId) {
        String id = normalizeId(abilityId);
        lockedAbilities.remove(id);
        unlockedAbilities.add(id);
    }

    /** Explicitly locks an ability, including one otherwise granted by progression. */
    public void lockAbility(String abilityId) {
        String id = normalizeId(abilityId);
        unlockedAbilities.remove(id);
        lockedAbilities.add(id);
    }

    /** Removes a grant without recording an explicit player/staff lock. */
    public void removeAbilityUnlock(String abilityId) {
        unlockedAbilities.remove(normalizeId(abilityId));
    }

    public boolean isAbilityLocked(String abilityId) {
        return lockedAbilities.contains(normalizeId(abilityId));
    }

    public Set<String> lockedAbilities() {
        return Collections.unmodifiableSet(lockedAbilities);
    }

    public Set<String> unlockedAbilities() {
        return Collections.unmodifiableSet(unlockedAbilities);
    }

    public double statistic(String key) {
        return statistics.getOrDefault(normalizeId(key), 0.0D);
    }

    public void setStatistic(String key, double value) {
        if (!Double.isFinite(value)) {
            throw new IllegalArgumentException("Statistic values must be finite.");
        }
        statistics.put(normalizeId(key), value);
    }

    public void addStatistic(String key, double amount) {
        if (!Double.isFinite(amount)) {
            throw new IllegalArgumentException("Statistic increments must be finite.");
        }
        setStatistic(key, statistic(key) + amount);
    }


    /** Exact integer counters for XP, timestamps and values that must not pass through floating point. */
    public long longStatistic(String key) {
        return longStatistics.getOrDefault(normalizeId(key), 0L);
    }
    public void setLongStatistic(String key, long value) {
        if (value < 0L) throw new IllegalArgumentException("Long statistic values cannot be negative.");
        longStatistics.put(normalizeId(key), value);
    }
    public void addLongStatistic(String key, long amount) {
        if (amount < 0L) throw new IllegalArgumentException("Long statistic increments cannot be negative.");
        setLongStatistic(key, Math.addExact(longStatistic(key), amount));
    }
    public Map<String, Long> longStatistics() {
        return Collections.unmodifiableMap(longStatistics);
    }
    public Map<String, Double> statistics() {
        return Collections.unmodifiableMap(statistics);
    }


    /** Records ownership of any canonical content, including future creatures, vehicles and equipment. */
    public boolean ownsContent(ContentId contentId) {
        return ownedContent.contains(Objects.requireNonNull(contentId, "contentId"));
    }

    public void ownContent(ContentId contentId) {
        ContentId id = Objects.requireNonNull(contentId, "contentId");
        ownedContent.add(id);
        if (SleeveIds.isCanonicalSleeve(id)) ownedSleeves.add(id);
    }

    public void releaseContent(ContentId contentId) {
        ContentId id = Objects.requireNonNull(contentId, "contentId");
        if (contentInstances.values().stream().anyMatch(instance -> instance.contentId().equals(id))) {
            throw new IllegalStateException("Cannot release content while owned instances still exist: " + id);
        }
        ownedContent.remove(id);
        if (SleeveIds.isCanonicalSleeve(id)) {
            ownedSleeves.remove(id);
            if (id.equals(equippedSleeve)) equippedSleeve = null;
        }
    }

    public Set<ContentId> ownedContent() {
        return Collections.unmodifiableSet(ownedContent);
    }

    public void addContentInstance(ContentInstance instance) {
        ContentInstance value = Objects.requireNonNull(instance, "instance");
        if (contentInstances.containsKey(value.instanceId())) {
            throw new IllegalArgumentException("Content instance ID already exists: " + value.instanceId());
        }
        if (contentInstances.size() >= 1_000) {
            throw new IllegalStateException("Player content instance limit reached.");
        }
        ownContent(value.contentId());
        contentInstances.put(value.instanceId(), value);
    }

    public void updateContentInstance(ContentInstance instance) {
        ContentInstance value = Objects.requireNonNull(instance, "instance");
        ContentInstance existing = contentInstances.get(value.instanceId());
        if (existing == null) {
            throw new IllegalArgumentException("Unknown content instance ID: " + value.instanceId());
        }
        if (!existing.contentId().equals(value.contentId())) {
            throw new IllegalArgumentException("A content instance cannot change its canonical definition ID.");
        }
        if (!ownsContent(value.contentId())) {
            throw new IllegalStateException("Player does not own the content definition: " + value.contentId());
        }
        contentInstances.put(value.instanceId(), value);
    }

    public Optional<ContentInstance> contentInstance(UUID instanceId) {
        return Optional.ofNullable(contentInstances.get(Objects.requireNonNull(instanceId, "instanceId")));
    }

    public Optional<ContentInstance> removeContentInstance(UUID instanceId) {
        return Optional.ofNullable(contentInstances.remove(Objects.requireNonNull(instanceId, "instanceId")));
    }

    public Map<UUID, ContentInstance> contentInstances() {
        return Collections.unmodifiableMap(contentInstances);
    }

    public boolean hasSleeve(ContentId sleeveId) {
        return ownedSleeves.contains(requireSleeveId(sleeveId));
    }

    public void unlockSleeve(ContentId sleeveId) {
        ContentId id = requireSleeveId(sleeveId);
        ownedSleeves.add(id);
        ownedContent.add(id);
    }

    public void lockSleeve(ContentId sleeveId) {
        ContentId id = requireSleeveId(sleeveId);
        if (contentInstances.values().stream().anyMatch(instance -> instance.contentId().equals(id))) {
            throw new IllegalStateException("Cannot lock a Sleeve while owned instances still exist: " + id);
        }
        ownedSleeves.remove(id);
        ownedContent.remove(id);
        if (id.equals(equippedSleeve)) {
            equippedSleeve = null;
        }
    }

    public Set<ContentId> ownedSleeves() {
        return Collections.unmodifiableSet(ownedSleeves);
    }

    public Optional<ContentId> equippedSleeve() {
        return Optional.ofNullable(equippedSleeve);
    }

    public void equipSleeve(ContentId sleeveId) {
        ContentId id = requireSleeveId(sleeveId);
        if (!ownedSleeves.contains(id)) {
            throw new IllegalStateException("Player does not own Sleeve " + id);
        }
        equippedSleeve = id;
    }

    public Optional<ContentId> unequipSleeve() {
        ContentId previous = equippedSleeve;
        equippedSleeve = null;
        return Optional.ofNullable(previous);
    }

    private static ContentId requireSleeveId(ContentId sleeveId) {
        Objects.requireNonNull(sleeveId, "sleeveId");
        if (!SleeveIds.isCanonicalSleeve(sleeveId)) {
            throw new IllegalArgumentException("Not a canonical Sleeve ID: " + sleeveId);
        }
        return sleeveId;
    }

    private static String normalizeId(String value) {
        String normalized = Objects.requireNonNull(value, "id").trim().toLowerCase(Locale.ROOT);
        if (!normalized.matches("[a-z0-9][a-z0-9._-]*")) {
            throw new IllegalArgumentException("Invalid profile key: " + value);
        }
        return normalized;
    }
}
