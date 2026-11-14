package com.platinum.api;

import org.bukkit.command.CommandSender;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Stable, read-only integration surface for third-party PlatinumBridge plugins.
 *
 * <p>The API version is independent from the PlatinumBridge plugin version.
 * Returned records are immutable snapshots; internal services, mutable profile
 * objects and persistence stores are never exposed.</p>
 *
 * <p>Compatibility policy: incompatible contract changes require a major API
 * version increase. Additive, backward-compatible surface additions increase
 * the minor version. Consumers should tolerate absent/disabled modules and
 * features, unknown IDs and empty optional snapshots. Implementations must not
 * expose mutable internal state through this interface.</p>
 */
public interface PlatinumApi {

    ApiVersion VERSION = new ApiVersion(1, 1);

    ApiVersion version();

    /** Installed PlatinumBridge implementation version. */
    String implementationVersion();

    /** Immutable status snapshots for registered modules. */
    List<ModuleStatus> modules();

    Optional<ModuleStatus> module(String moduleId);

    /** Immutable status snapshots for independently configurable features. */
    List<FeatureStatus> features();

    Optional<FeatureStatus> feature(String featureId);

    boolean isFeatureEnabled(String featureId);

    /** Checks a named Platinum capability using the actor's current Bukkit permissions. */
    boolean hasCapability(CommandSender actor, String capabilityId);

    /**
     * Returns a read-only progression snapshot for the requester themselves,
     * or for another player only when the requester has
     * {@code admin.progression.inspect}. The profile must already be loaded;
     * this method never triggers profile I/O.
     *
     * <p>Call on the server thread. Missing, unloaded or inaccessible profiles
     * return {@link Optional#empty()}.</p>
     */
    Optional<ProgressionSnapshot> progression(CommandSender requester, UUID playerId);

    record ApiVersion(int major, int minor) {
        public ApiVersion {
            if (major < 1 || minor < 0) {
                throw new IllegalArgumentException("Invalid API version.");
            }
        }
    }

    record ModuleStatus(String id, String displayName, String state) { }

    record FeatureStatus(String id, String ownerModuleId, String state,
                         String reason, List<String> dependencies) {
        public FeatureStatus {
            dependencies = List.copyOf(dependencies == null ? List.of() : dependencies);
            reason = reason == null ? "" : reason;
        }
    }

    record ProgressionSnapshot(int level, long totalExperience, long currentLevelThreshold,
                               long nextLevelThreshold, long experienceIntoLevel,
                               long experienceRemaining, double percentComplete,
                               boolean maximumLevelReached) { }
}
